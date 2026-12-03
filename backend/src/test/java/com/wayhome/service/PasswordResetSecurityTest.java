package com.wayhome.service;

import com.wayhome.model.OtpVerification;
import com.wayhome.model.PasswordResetToken;
import com.wayhome.model.Role;
import com.wayhome.model.User;
import com.wayhome.repository.OtpRepository;
import com.wayhome.repository.PasswordResetTokenRepository;
import com.wayhome.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.time.Instant;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class PasswordResetSecurityTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private OtpRepository otpRepository;

    @Mock
    private PasswordResetTokenRepository passwordResetTokenRepository;

    @Mock
    private EmailService emailService;

    private PasswordEncoder passwordEncoder;
    private PasswordResetService passwordResetService;

    private final String registeredEmail = "student@wayhome.test";
    private final String unregisteredEmail = "unknown@wayhome.test";

    @BeforeEach
    void setUp() {
        passwordEncoder = new BCryptPasswordEncoder();
        passwordResetService = new PasswordResetService(
                userRepository,
                otpRepository,
                passwordResetTokenRepository,
                passwordEncoder,
                emailService
        );
    }

    @Test
    @DisplayName("Fix 1: API response must NEVER expose devCode or verification codes")
    void request_neverExposesDevCodeOrOtp() {
        User user = User.builder().email(registeredEmail).name("Test User").role(Role.STUDENT).build();
        when(userRepository.findByEmail(registeredEmail)).thenReturn(Optional.of(user));
        when(otpRepository.findTopByEmailAndPurposeAndCreatedAtAfterOrderByCreatedAtDesc(eq(registeredEmail), anyString(), any()))
                .thenReturn(Optional.empty());

        Map<String, String> response = passwordResetService.request(registeredEmail);

        assertNotNull(response);
        assertFalse(response.containsKey("devCode"), "Response must NOT contain devCode");
        assertFalse(response.containsKey("code"), "Response must NOT contain code");
        assertFalse(response.containsKey("otp"), "Response must NOT contain otp");
        assertEquals("If an account exists with this email address, a verification code has been sent.", response.get("message"));

        verify(emailService, times(1)).sendPasswordResetOtp(eq(registeredEmail), anyString());
    }

    @Test
    @DisplayName("Fix 1: Generic response returned for unregistered email (prevents enumeration)")
    void request_preventsAccountEnumeration() {
        when(userRepository.findByEmail(unregisteredEmail)).thenReturn(Optional.empty());

        Map<String, String> response = passwordResetService.request(unregisteredEmail);

        assertEquals("If an account exists with this email address, a verification code has been sent.", response.get("message"));
        verify(emailService, never()).sendPasswordResetOtp(anyString(), anyString());
        verify(otpRepository, never()).save(any());
    }

    @Test
    @DisplayName("Fix 1: OTP stored in database MUST be BCrypt-hashed (never plaintext)")
    void request_storesOnlyBcryptHashedOtp() {
        User user = User.builder().email(registeredEmail).name("Test User").role(Role.STUDENT).build();
        when(userRepository.findByEmail(registeredEmail)).thenReturn(Optional.of(user));
        when(otpRepository.findTopByEmailAndPurposeAndCreatedAtAfterOrderByCreatedAtDesc(eq(registeredEmail), anyString(), any()))
                .thenReturn(Optional.empty());

        ArgumentCaptor<OtpVerification> captor = ArgumentCaptor.forClass(OtpVerification.class);

        passwordResetService.request(registeredEmail);

        verify(otpRepository).save(captor.capture());
        OtpVerification saved = captor.getValue();

        assertNotNull(saved);
        assertNotNull(saved.getOtpHash());
        assertTrue(saved.getOtpHash().startsWith("$2a$") || saved.getOtpHash().startsWith("$2b$") || saved.getOtpHash().startsWith("$2y$"),
                "OTP hash must be a BCrypt hash");
        assertEquals("PASSWORD_RESET", saved.getPurpose());
        assertFalse(saved.isUsed());
        assertEquals(0, saved.getAttempts());
        assertTrue(saved.getExpiresAt().isAfter(Instant.now()), "Expiry must be in the future (5 minutes)");
    }

    @Test
    @DisplayName("Fix 1: Enforces 60-second cooldown on rapid resend")
    void request_enforcesCooldown() {
        User user = User.builder().email(registeredEmail).name("Test User").role(Role.STUDENT).build();
        when(userRepository.findByEmail(registeredEmail)).thenReturn(Optional.of(user));

        OtpVerification recentOtp = OtpVerification.builder()
                .id(11L)
                .email(registeredEmail)
                .createdAt(Instant.now().minusSeconds(15))
                .build();
        when(otpRepository.findTopByEmailAndPurposeAndCreatedAtAfterOrderByCreatedAtDesc(eq(registeredEmail), anyString(), any()))
                .thenReturn(Optional.of(recentOtp));

        Map<String, String> response = passwordResetService.request(registeredEmail);

        assertEquals("If an account exists with this email address, a verification code has been sent.",
                response.get("message"));
        verify(emailService, never()).sendPasswordResetOtp(anyString(), anyString());
    }

    @Test
    @DisplayName("Password reset request stays generic when email delivery fails")
    void request_keepsGenericResponseWhenEmailDeliveryFails() {
        User user = User.builder().email(registeredEmail).name("Test User").role(Role.STUDENT).build();
        when(userRepository.findByEmail(registeredEmail)).thenReturn(Optional.of(user));
        when(otpRepository.findTopByEmailAndPurposeAndCreatedAtAfterOrderByCreatedAtDesc(
                eq(registeredEmail), anyString(), any())).thenReturn(Optional.empty());
        doThrow(new EmailDeliveryException("delivery unavailable"))
                .when(emailService).sendPasswordResetOtp(eq(registeredEmail), anyString());

        Map<String, String> response = passwordResetService.request(registeredEmail);

        assertEquals("If an account exists with this email address, a verification code has been sent.",
                response.get("message"));
        verify(otpRepository, times(2)).invalidateAll(registeredEmail, "PASSWORD_RESET");
    }

    @Test
    @DisplayName("Fix 1: Invalid OTP increments attempt count and rejects")
    void verify_invalidOtpIncrementsAttempt() {
        String plainOtp = "654321";
        String hashedOtp = passwordEncoder.encode(plainOtp);

        OtpVerification record = OtpVerification.builder()
                .id(12L)
                .email(registeredEmail)
                .otpHash(hashedOtp)
                .createdAt(Instant.now())
                .expiresAt(Instant.now().plusSeconds(300))
                .attempts(0)
                .used(false)
                .purpose("PASSWORD_RESET")
                .build();

        when(otpRepository.findTopByEmailAndPurposeOrderByCreatedAtDesc(registeredEmail, "PASSWORD_RESET"))
                .thenReturn(Optional.of(record));
        when(otpRepository.incrementAttemptsIfAllowed(eq(12L), eq(5), any(Instant.class))).thenReturn(1);
        when(otpRepository.findById(12L)).thenReturn(Optional.of(OtpVerification.builder().attempts(1).build()));

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class, () ->
                passwordResetService.verify(registeredEmail, "000000")
        );

        assertTrue(ex.getMessage().contains("Invalid verification code"));
        verify(otpRepository).incrementAttemptsIfAllowed(eq(12L), eq(5), any(Instant.class));
    }

    @Test
    @DisplayName("Fix 1: Exceeding 5 failed attempts locks OTP")
    void verify_exceedingMaxAttemptsFails() {
        OtpVerification record = OtpVerification.builder()
                .id(13L)
                .email(registeredEmail)
                .otpHash(passwordEncoder.encode("123456"))
                .createdAt(Instant.now())
                .expiresAt(Instant.now().plusSeconds(300))
                .attempts(5)
                .used(false)
                .purpose("PASSWORD_RESET")
                .build();

        when(otpRepository.findTopByEmailAndPurposeOrderByCreatedAtDesc(registeredEmail, "PASSWORD_RESET"))
                .thenReturn(Optional.of(record));

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class, () ->
                passwordResetService.verify(registeredEmail, "123456")
        );

        assertTrue(ex.getMessage().contains("Too many failed attempts"));
    }

    @Test
    @DisplayName("Fix 1: Expired OTP is rejected")
    void verify_expiredOtpFails() {
        OtpVerification record = OtpVerification.builder()
                .id(14L)
                .email(registeredEmail)
                .otpHash(passwordEncoder.encode("123456"))
                .createdAt(Instant.now().minusSeconds(600))
                .expiresAt(Instant.now().minusSeconds(300)) // expired
                .attempts(0)
                .used(false)
                .purpose("PASSWORD_RESET")
                .build();

        when(otpRepository.findTopByEmailAndPurposeOrderByCreatedAtDesc(registeredEmail, "PASSWORD_RESET"))
                .thenReturn(Optional.of(record));

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class, () ->
                passwordResetService.verify(registeredEmail, "123456")
        );

        assertTrue(ex.getMessage().contains("expired"));
    }

    @Test
    @DisplayName("Fix 1: Successful verification marks OTP used and stores only token SHA-256 hash")
    void verify_successfulVerificationIssuesTokenAndStoresHash() {
        String plainOtp = "123456";
        OtpVerification record = OtpVerification.builder()
                .id(15L)
                .email(registeredEmail)
                .otpHash(passwordEncoder.encode(plainOtp))
                .createdAt(Instant.now())
                .expiresAt(Instant.now().plusSeconds(300))
                .attempts(0)
                .used(false)
                .purpose("PASSWORD_RESET")
                .build();

        when(otpRepository.findTopByEmailAndPurposeOrderByCreatedAtDesc(registeredEmail, "PASSWORD_RESET"))
                .thenReturn(Optional.of(record));
        when(otpRepository.consumeIfAllowed(eq(15L), eq(5), any(Instant.class))).thenReturn(1);

        ArgumentCaptor<PasswordResetToken> tokenCaptor = ArgumentCaptor.forClass(PasswordResetToken.class);

        String rawToken = passwordResetService.verify(registeredEmail, plainOtp);

        assertNotNull(rawToken);
        verify(otpRepository).consumeIfAllowed(eq(15L), eq(5), any(Instant.class));
        verify(passwordResetTokenRepository).save(tokenCaptor.capture());

        PasswordResetToken savedToken = tokenCaptor.getValue();
        assertNotNull(savedToken);
        assertNotEquals(rawToken, savedToken.getTokenHash(), "Database must NOT store plaintext token");
        assertEquals(64, savedToken.getTokenHash().length(), "Stored hash must be 64-char hex SHA-256");
        assertFalse(savedToken.isUsed());
    }

    @Test
    @DisplayName("Fix 1: Reset token is single-use and cannot be reused")
    void reset_singleUseTokenRejection() {
        String rawToken = "some-random-valid-raw-token-value-12345";
        Instant now = Instant.now();

        // Simulate markAsUsedIfValid returning 0 (already used or expired)
        when(passwordResetTokenRepository.markAsUsedIfValid(anyString(), any(Instant.class)))
                .thenReturn(0);

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class, () ->
                passwordResetService.reset(rawToken, "NewSecurePassword#123")
        );

        assertTrue(ex.getMessage().contains("Invalid or expired reset token"));
        verify(userRepository, never()).save(any());
    }

    @Test
    @DisplayName("Fix 1: Successful reset updates password with BCrypt and invalidates tokens")
    void reset_successfulPasswordUpdate() {
        String rawToken = "secure-single-use-token-abc";
        User user = User.builder().id(7L).email(registeredEmail)
                .password(passwordEncoder.encode("OldPassword123")).build();

        when(passwordResetTokenRepository.markAsUsedIfValid(anyString(), any(Instant.class)))
                .thenReturn(1);
        PasswordResetToken tokenRecord = PasswordResetToken.builder()
                .email(registeredEmail)
                .used(true)
                .build();
        when(passwordResetTokenRepository.findByTokenHash(anyString()))
                .thenReturn(Optional.of(tokenRecord));
        when(userRepository.findByEmail(registeredEmail))
                .thenReturn(Optional.of(user));
        when(userRepository.updatePasswordAndIncrementTokenVersion(eq(7L), anyString())).thenReturn(1);

        passwordResetService.reset(rawToken, "BrandNewSecurePassword123!");

        ArgumentCaptor<String> passwordCaptor = ArgumentCaptor.forClass(String.class);
        verify(userRepository).updatePasswordAndIncrementTokenVersion(eq(7L), passwordCaptor.capture());
        assertTrue(passwordEncoder.matches("BrandNewSecurePassword123!", passwordCaptor.getValue()),
                "User password must be encoded with BCrypt");
        verify(passwordResetTokenRepository).invalidateAll(registeredEmail);
    }
}

