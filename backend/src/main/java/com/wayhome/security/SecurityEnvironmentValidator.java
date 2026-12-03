package com.wayhome.security;

import jakarta.annotation.PostConstruct;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

/**
 * Validates at application startup that all critical security credentials and
 * configuration variables are present, non-blank, and production-safe.
 *
 * <p>Guarantees safe failure on missing secrets without leaking credential values.
 */
@Component
public class SecurityEnvironmentValidator {

    private static final Logger log = LoggerFactory.getLogger(SecurityEnvironmentValidator.class);

    @Value("${spring.datasource.url:}")
    private String dbUrl;

    @Value("${spring.datasource.username:}")
    private String dbUsername;

    @Value("${spring.datasource.password:}")
    private String dbPassword;

    @Value("${jwt.secret:}")
    private String jwtSecret;

    @Value("${brevo.api.key:}")
    private String brevoApiKey;

    @Value("${brevo.sender.email:}")
    private String brevoSenderEmail;

    @PostConstruct
    public void validateRequiredProperties() {
        List<String> missing = new ArrayList<>();

        if (isBlank(dbUrl)) missing.add("DB_URL (spring.datasource.url)");
        if (isBlank(dbUsername)) missing.add("DB_USERNAME (spring.datasource.username)");
        if (isBlank(dbPassword)) missing.add("DB_PASSWORD (spring.datasource.password)");
        if (isBlank(jwtSecret)) missing.add("JWT_SECRET (jwt.secret)");
        if (isBlank(brevoApiKey)) missing.add("BREVO_API_KEY (brevo.api.key)");
        if (isBlank(brevoSenderEmail)) missing.add("BREVO_SENDER_EMAIL (brevo.sender.email)");

        if (!missing.isEmpty()) {
            String errorMsg = "Application startup aborted: Missing required security environment variable(s): "
                    + String.join(", ", missing)
                    + ". Configure these in your environment or Render service settings before launching.";
            log.error(errorMsg);
            throw new IllegalStateException(errorMsg);
        }

        // Validate safe values
        if (jwtSecret.trim().length() < 32) {
            throw new IllegalStateException("JWT_SECRET must be at least 32 characters long. Generate with: openssl rand -hex 64");
        }
        if (jwtSecret.contains("WayHome_LOCAL_ONLY") || jwtSecret.contains("CHANGE_ME")) {
            throw new IllegalStateException("Insecure placeholder JWT_SECRET detected. Supply a production secret.");
        }

        log.info("Security environment verification passed: all required credentials are configured.");
    }

    private static boolean isBlank(String value) {
        return value == null || value.trim().isEmpty();
    }
}

