package com.wayhome.repository;

import com.wayhome.model.PasswordResetToken;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.Optional;

public interface PasswordResetTokenRepository extends JpaRepository<PasswordResetToken, Long> {

    /** Find token record by its SHA-256 hash. */
    Optional<PasswordResetToken> findByTokenHash(String tokenHash);

    /**
     * Atomically marks an unused, non-expired reset token as used.
     * Prevents race conditions and replay attacks across concurrent requests.
     *
     * @return number of affected rows (1 if consumed successfully, 0 if already used or expired)
     */
    @Modifying
    @Transactional
    @Query("UPDATE PasswordResetToken t SET t.used = true WHERE t.tokenHash = :tokenHash AND t.used = false AND t.expiresAt > :now")
    int markAsUsedIfValid(@Param("tokenHash") String tokenHash, @Param("now") Instant now);

    /** Invalidate all active tokens for a given email address. */
    @Modifying
    @Transactional
    @Query("UPDATE PasswordResetToken t SET t.used = true WHERE t.email = :email AND t.used = false")
    int invalidateAll(@Param("email") String email);

    /** Purge expired tokens. */
    @Modifying
    @Transactional
    @Query("DELETE FROM PasswordResetToken t WHERE t.expiresAt < :cutoff")
    int deleteExpiredBefore(@Param("cutoff") Instant cutoff);
}

