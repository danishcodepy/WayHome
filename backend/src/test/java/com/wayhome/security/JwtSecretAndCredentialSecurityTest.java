package com.wayhome.security;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import static org.junit.jupiter.api.Assertions.*;

class JwtSecretAndCredentialSecurityTest {

    @Test
    @DisplayName("Fix 2: JwtUtil rejects secret shorter than 32 characters")
    void jwtUtil_rejectsShortSecret() {
        JwtUtil jwtUtil = new JwtUtil();
        ReflectionTestUtils.setField(jwtUtil, "secret", "too-short-secret");
        ReflectionTestUtils.setField(jwtUtil, "expirationMs", 3600000L);

        IllegalStateException ex = assertThrows(IllegalStateException.class, jwtUtil::validateSecret);
        assertTrue(ex.getMessage().contains("at least 32 characters"));
    }

    @Test
    @DisplayName("Fix 2: JwtUtil rejects committed placeholder secrets")
    void jwtUtil_rejectsCommittedPlaceholders() {
        JwtUtil jwtUtil = new JwtUtil();
        ReflectionTestUtils.setField(jwtUtil, "secret", "WayHome_LOCAL_ONLY_CHANGE_THIS_SECRET_BEFORE_DEPLOYMENT_1234567890");
        ReflectionTestUtils.setField(jwtUtil, "expirationMs", 3600000L);

        IllegalStateException ex = assertThrows(IllegalStateException.class, jwtUtil::validateSecret);
        assertTrue(ex.getMessage().contains("Insecure fallback or placeholder"));
    }

    @Test
    @DisplayName("Fix 2: JwtUtil accepts cryptographically secure secret and creates valid JWT")
    void jwtUtil_acceptsValidSecretAndGeneratesToken() {
        JwtUtil jwtUtil = new JwtUtil();
        String secureSecret = "0123456789abcdef0123456789abcdef0123456789abcdef0123456789abcdef";
        ReflectionTestUtils.setField(jwtUtil, "secret", secureSecret);
        ReflectionTestUtils.setField(jwtUtil, "expirationMs", 3600000L);

        assertDoesNotThrow(jwtUtil::validateSecret);

        String token = jwtUtil.generateToken("user@wayhome.test", "ADMIN");
        assertNotNull(token);
        assertTrue(jwtUtil.validateToken(token));
        assertEquals("user@wayhome.test", jwtUtil.extractEmail(token));
        assertEquals("ADMIN", jwtUtil.extractRole(token));
    }

    @Test
    @DisplayName("Fix 2: SecurityEnvironmentValidator rejects missing required environment variables")
    void validator_failsWhenRequiredEnvVarsMissing() {
        SecurityEnvironmentValidator validator = new SecurityEnvironmentValidator();
        // Leaving all fields blank/null

        IllegalStateException ex = assertThrows(IllegalStateException.class, validator::validateRequiredProperties);
        assertTrue(ex.getMessage().contains("Missing required security environment variable"));
        assertTrue(ex.getMessage().contains("DB_URL"));
        assertTrue(ex.getMessage().contains("JWT_SECRET"));
        assertTrue(ex.getMessage().contains("BREVO_API_KEY"));
    }

    @Test
    @DisplayName("Fix 2: SecurityEnvironmentValidator passes when all production secrets are provided")
    void validator_passesWhenAllSecretsConfigured() {
        SecurityEnvironmentValidator validator = new SecurityEnvironmentValidator();
        ReflectionTestUtils.setField(validator, "dbUrl", "jdbc:mysql://prod-db:3306/wayhome");
        ReflectionTestUtils.setField(validator, "dbUsername", "wayhome_admin");
        ReflectionTestUtils.setField(validator, "dbPassword", "StrongProdPassword#2026");
        ReflectionTestUtils.setField(validator, "jwtSecret", "SuperSecureProductionSecretKeyWithMoreThan64CharactersForHmacSha256");
        ReflectionTestUtils.setField(validator, "brevoApiKey", "xkeysib-prod-api-key-test");
        ReflectionTestUtils.setField(validator, "brevoSenderEmail", "noreply@wayhome.com");

        assertDoesNotThrow(validator::validateRequiredProperties);
    }
}

