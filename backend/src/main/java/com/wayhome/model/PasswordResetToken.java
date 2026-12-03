package com.wayhome.model;

import jakarta.persistence.*;
import lombok.*;

import java.time.Instant;

/**
 * Stores single-use password reset tokens issued upon successful OTP verification.
 * The token itself is NEVER stored in plain text — only its SHA-256 hash is persisted.
 */
@Entity
@Table(name = "password_reset_token", indexes = {
        @Index(name = "idx_reset_token_hash", columnList = "token_hash", unique = true),
        @Index(name = "idx_reset_token_email", columnList = "email")
})
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PasswordResetToken {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** Normalised (lower-cased, trimmed) email address. */
    @Column(nullable = false, length = 320)
    private String email;

    /** SHA-256 hash of the reset token — never the raw token string. */
    @Column(name = "token_hash", nullable = false, unique = true, length = 64)
    private String tokenHash;

    /** When this reset token was issued. */
    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    /** Absolute expiry moment (createdAt + 5 minutes). */
    @Column(name = "expires_at", nullable = false)
    private Instant expiresAt;

    /** True once the token has been consumed to reset the password. */
    @Builder.Default
    @Column(nullable = false)
    private boolean used = false;
}

