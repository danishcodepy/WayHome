package com.wayhome.service;

import com.wayhome.model.OtpVerification;
import com.wayhome.model.PasswordResetToken;
import com.wayhome.model.User;
import com.wayhome.repository.OtpRepository;
import com.wayhome.repository.PasswordResetTokenRepository;
import com.wayhome.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Instant;
import java.util.Base64;
import java.util.HexFormat;
import java.util.Map;
import java.util.Optional;

/**
 * Production-ready password reset service implementing strict security guarantees:
 * <ul>
 *   <li>6-digit OTP generated via cryptographically strong {@link SecureRandom}.</li>
 *   <li>Only BCrypt hash of OTP stored in MySQL (plain text never stored or logged).</li>
 *   <li>OTP expires in 5 minutes with maximum 5 failed attempts.</li>
 *   <li>60-second resend cooldown enforced server-side.</li>
 *   <li>Generic responses for registered and unregistered accounts (prevents enumeration).</li>
 *   <li>Issues short-lived (5 min), single-use reset token upon successful OTP verification.</li>
 *   <li>Reset token stored as SHA-256 hash in MySQL (never plaintext).</li>
 *   <li>Atomic state update prevents concurrent token reuse / race conditions.</li>
 *   <li>Passwords hashed with BCrypt.</li>
 * </ul>
 */
@Service
@RequiredArgsConstructor
public class PasswordResetService {

    private static final Logger log = LoggerFactory.getLogger(PasswordResetService.class);

    private static final long OTP_EXPIRY_SECONDS   = 5 * 60;  // 5 minutes
    private static final long RESEND_COOLDOWN_SEC  = 60;       // 1 minute
    private static final long TOKEN_EXPIRY_SECONDS = 5 * 60;  // 5 minutes
    private static final int  MAX_ATTEMPTS         = 5;
    private static final String PURPOSE_PASSWORD_RESET = "PASSWORD_RESET";

    private final UserRepository userRepository;
    private final OtpRepository otpRepository;
    private final PasswordResetTokenRepository passwordResetTokenRepository;
    private final PasswordEncoder passwordEncoder;
    private final EmailService emailService;

    private final SecureRandom secureRandom = new SecureRandom();

    /**
     * Initiates a password reset request.
     * Returns a generic message regardless of whether the email exists to prevent enumeration.
     */
    @Transactional
    public Map<String, String> request(String rawEmail) {
        String email = normalise(rawEmail);
        String genericSuccessMessage = "If an account exists with this email address, a verification code has been sent.";

        if (email.isBlank()) {
            return Map.of("message", genericSuccessMessage);
        }

        User user = userRepository.findByEmail(email).orElse(null);
        if (user == null || "Blocked".equalsIgnoreCase(user.getStatus())) {
            // Do not reveal whether account exists or is blocked
            return Map.of("message", genericSuccessMessage);
        }

        // 1. Enforce 60-second resend cooldown
        Instant cooldownCutoff = Instant.now().minusSeconds(RESEND_COOLDOWN_SEC);
        Optional<OtpVerification> recentOtp = otpRepository.findTopByEmailAndPurposeAndCreatedAtAfterOrderByCreatedAtDesc(
                email, PURPOSE_PASSWORD_RESET, cooldownCutoff
        );
        if (recentOtp.isPresent()) {
            OtpVerification recent = recentOtp.get();
            long waitSec = RESEND_COOLDOWN_SEC
                    - (Instant.now().getEpochSecond() - recent.getCreatedAt().getEpochSecond());
            if (waitSec > 0) {
                return Map.of("message", genericSuccessMessage);
            }
        }

        // 2. Invalidate any previously active reset OTPs and tokens for this email
        otpRepository.invalidateAll(email, PURPOSE_PASSWORD_RESET);
        passwordResetTokenRepository.invalidateAll(email);

        // 3. Generate cryptographically secure 6-digit OTP
        String otp = String.format("%06d", secureRandom.nextInt(1_000_000));

        // 4. Store only BCrypt hash in MySQL — never plaintext
        String otpHash = passwordEncoder.encode(otp);

        Instant now = Instant.now();
        Instant expiresAt = now.plusSeconds(OTP_EXPIRY_SECONDS);

        OtpVerification record = OtpVerification.builder()
                .email(email)
                .otpHash(otpHash)
                .createdAt(now)
                .expiresAt(expiresAt)
                .attempts(0)
                .used(false)
                .purpose(PURPOSE_PASSWORD_RESET)
                .build();

        otpRepository.save(record);

        // 5. Send OTP via Brevo transactional email (transaction rolls back on failure)
        try {
            emailService.sendPasswordResetOtp(email, otp);
            log.info("Password reset OTP sent to {}", maskEmail(email));
        } catch (EmailDeliveryException exception) {
            otpRepository.invalidateAll(email, PURPOSE_PASSWORD_RESET);
            log.error("Password reset email delivery failed for {}: {}",
                    maskEmail(email), exception.getMessage());
        }

        // Generic response — NEVER leak devCode or the OTP
        return Map.of("message", genericSuccessMessage);
    }

    /**
     * Verifies the submitted OTP for password reset.
     * On success, marks OTP as used and issues a secure, short-lived reset token (storing only its SHA-256 hash).
     */
    @Transactional(noRollbackFor = IllegalArgumentException.class)
    public String verify(String rawEmail, String code) {
        String email = normalise(rawEmail);

        if (code == null || code.isBlank()) {
            throw new IllegalArgumentException("Verification code is required.");
        }

        OtpVerification record = otpRepository
                .findTopByEmailAndPurposeOrderByCreatedAtDesc(email, PURPOSE_PASSWORD_RESET)
                .orElseThrow(() -> new IllegalArgumentException("Invalid or expired verification code."));

        if (record.isUsed()) {
            throw new IllegalArgumentException("This verification code has already been used. Please request a new code.");
        }

        Instant now = Instant.now();
        if (!now.isBefore(record.getExpiresAt())) {
            throw new IllegalArgumentException("Verification code has expired. Please request a new code.");
        }

        if (record.getAttempts() >= MAX_ATTEMPTS) {
            throw new IllegalArgumentException("Too many failed attempts. Please request a new verification code.");
        }

        if (!passwordEncoder.matches(code.trim(), record.getOtpHash())) {
            int updated = otpRepository.incrementAttemptsIfAllowed(record.getId(), MAX_ATTEMPTS, now);
            if (updated == 0) {
                throw new IllegalArgumentException("Invalid or expired verification code.");
            }
            int attempts = otpRepository.findById(record.getId()).orElseThrow().getAttempts();
            int remaining = MAX_ATTEMPTS - attempts;
            if (remaining <= 0) {
                throw new IllegalArgumentException("Too many failed attempts. Please request a new verification code.");
            }
            throw new IllegalArgumentException("Invalid verification code. " + remaining + " attempt(s) remaining.");
        }

        if (otpRepository.consumeIfAllowed(record.getId(), MAX_ATTEMPTS, now) == 0) {
            throw new IllegalArgumentException("Invalid or expired verification code.");
        }

        // Invalidate older unused reset tokens for this email
        passwordResetTokenRepository.invalidateAll(email);

        // Generate secure 32-byte cryptographically random token
        String rawToken = generateSecureToken();
        String tokenHash = hashToken(rawToken);

        Instant expiresAt = now.plusSeconds(TOKEN_EXPIRY_SECONDS);

        PasswordResetToken resetTokenEntity = PasswordResetToken.builder()
                .email(email)
                .tokenHash(tokenHash)
                .createdAt(now)
                .expiresAt(expiresAt)
                .used(false)
                .build();

        passwordResetTokenRepository.save(resetTokenEntity);

        log.info("Password reset token issued for {}", maskEmail(email));

        return rawToken;
    }

    /**
     * Resets the user's password using the single-use reset token.
     * Employs atomic state transition to prevent race conditions during concurrent requests.
     */
    @Transactional
    public void reset(String rawToken, String password) {
        if (rawToken == null || rawToken.isBlank()) {
            throw new IllegalArgumentException("Reset token is required.");
        }
        if (password == null || password.length() < 8) {
            throw new IllegalArgumentException("Password must contain at least 8 characters");
        }

        String tokenHash = hashToken(rawToken.trim());
        Instant now = Instant.now();

        // Atomic check-and-set query prevents replay and concurrent reuse
        int updated = passwordResetTokenRepository.markAsUsedIfValid(tokenHash, now);
        if (updated == 0) {
            throw new IllegalArgumentException("Invalid or expired reset token");
        }

        PasswordResetToken resetTokenEntity = passwordResetTokenRepository.findByTokenHash(tokenHash)
                .orElseThrow(() -> new IllegalArgumentException("Invalid or expired reset token"));

        User user = userRepository.findByEmail(resetTokenEntity.getEmail())
                .orElseThrow(() -> new IllegalArgumentException("Account not found"));

        int updatedUser = userRepository.updatePasswordAndIncrementTokenVersion(
                user.getId(), passwordEncoder.encode(password));
        if (updatedUser == 0) {
            throw new IllegalArgumentException("Account not found");
        }

        // Invalidate all tokens for this user
        passwordResetTokenRepository.invalidateAll(user.getEmail());

        log.info("Password successfully reset for {}", maskEmail(user.getEmail()));
    }

    // ── Security Helpers ─────────────────────────────────────────────────────

    private String generateSecureToken() {
        byte[] bytes = new byte[32];
        secureRandom.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    private String hashToken(String rawToken) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest(rawToken.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(hash);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 algorithm not available", e);
        }
    }

    private static String normalise(String email) {
        if (email == null) return "";
        return email.trim().toLowerCase();
    }

    private static String maskEmail(String email) {
        if (email == null || !email.contains("@")) return "***";
        int at = email.indexOf('@');
        String local = email.substring(0, at);
        String domain = email.substring(at);
        if (local.length() <= 2) return "***" + domain;
        return local.substring(0, 2) + "**" + domain;
    }
}
