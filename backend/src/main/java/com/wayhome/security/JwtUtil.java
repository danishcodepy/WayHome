package com.wayhome.security;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import jakarta.annotation.PostConstruct;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.Date;
import java.util.Map;

/** Creates and validates JWT access tokens (jjwt 0.12 API). */
@Component
public class JwtUtil {

    @Value("${jwt.secret}")
    private String secret;

    @Value("${jwt.expiration}")
    private long expirationMs;

    /** Fail fast if the JWT secret is missing, insecure, or too short. */
    @PostConstruct
    public void validateSecret() {
        if (secret == null || secret.trim().length() < 32) {
            throw new IllegalStateException(
                "jwt.secret must be configured and at least 32 characters long. " +
                "Generate a cryptographically strong secret with: openssl rand -hex 64"
            );
        }
        String trimmed = secret.trim();
        if (trimmed.contains("WayHome_LOCAL_ONLY") || trimmed.contains("CHANGE_ME") || trimmed.contains("1234567890")) {
            throw new IllegalStateException(
                "Insecure fallback or placeholder JWT secret detected. Please provide a production-grade secret."
            );
        }
    }

    private SecretKey key() {
        return Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
    }

    /** Builds a signed token carrying the user email (subject) and role claim. */
    public String generateToken(String email, String role) {
        return generateToken(email, role, 0);
    }

    /** Builds a signed token with the user's current session generation. */
    public String generateToken(String email, String role, long tokenVersion) {
        return Jwts.builder()
                .subject(email)
                .claims(Map.of("role", role, "tokenVersion", tokenVersion))
                .issuedAt(new Date())
                .expiration(new Date(System.currentTimeMillis() + expirationMs))
                .signWith(key())
                .compact();
    }

    private Claims parseClaims(String token) {
        return Jwts.parser()
                .verifyWith(key())
                .build()
                .parseSignedClaims(token)
                .getPayload();
    }

    public String extractEmail(String token) {
        return parseClaims(token).getSubject();
    }

    public String extractRole(String token) {
        Object role = parseClaims(token).get("role");
        return role == null ? null : role.toString();
    }

    public long extractTokenVersion(String token) {
        Object version = parseClaims(token).get("tokenVersion");
        return version instanceof Number number ? number.longValue() : 0;
    }

    /** Validates signature + expiry; returns false on any parse failure. */
    public boolean validateToken(String token) {
        try {
            Claims claims = parseClaims(token);
            return claims.getExpiration().after(new Date());
        } catch (Exception e) {
            return false;
        }
    }
}
