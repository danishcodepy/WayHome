package com.wayhome.security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.security.web.util.matcher.IpAddressMatcher;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Process-local rate limiting. Forwarded client addresses are used only when
 * the immediate peer matches an explicitly configured trusted proxy range.
 */
@Component
public class RateLimitingFilter extends OncePerRequestFilter {

    private static final int MAX_PASSWORD_RESET_REQUESTS_PER_MINUTE = 10;
    private static final int MAX_AUTH_REQUESTS_PER_MINUTE = 25;
    private static final int MAX_GENERAL_REQUESTS_PER_MINUTE = 150;
    private static final int MAX_TRACKED_COUNTERS = 4096;
    private static final long WINDOW_NANOS = 60_000_000_000L;

    private static final class RequestCounter {
        private long windowStartNanos;
        private int count;

        private RequestCounter(long nowNanos) {
            this.windowStartNanos = nowNanos;
            this.count = 1;
        }
    }

    private final Map<String, RequestCounter> requestCounts = new HashMap<>();
    private final List<IpAddressMatcher> trustedProxyRanges;
    private long nextCleanupNanos;

    public RateLimitingFilter(
            @Value("${app.rate-limit.trusted-proxies:}") String trustedProxyCidrs) {
        this.trustedProxyRanges = Arrays.stream(trustedProxyCidrs.split(","))
                .map(String::trim)
                .filter(range -> !range.isEmpty())
                .map(IpAddressMatcher::new)
                .toList();
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                    HttpServletResponse response,
                                    FilterChain filterChain) throws ServletException, IOException {
        if ("OPTIONS".equalsIgnoreCase(request.getMethod())) {
            filterChain.doFilter(request, response);
            return;
        }

        String path = request.getRequestURI();
        boolean isPasswordResetEndpoint = path.startsWith("/api/auth/forgot-password")
                || path.startsWith("/api/auth/verify-reset")
                || path.startsWith("/api/auth/reset-password");
        boolean isAuthEndpoint = path.startsWith("/api/auth/");

        int limit;
        String category;
        if (isPasswordResetEndpoint) {
            limit = MAX_PASSWORD_RESET_REQUESTS_PER_MINUTE;
            category = "PWD_RESET";
        } else if (isAuthEndpoint) {
            limit = MAX_AUTH_REQUESTS_PER_MINUTE;
            category = "AUTH";
        } else {
            limit = MAX_GENERAL_REQUESTS_PER_MINUTE;
            category = "GEN";
        }

        String key = getClientIp(request) + ":" + category;
        if (!isAllowed(key, limit, System.nanoTime())) {
            response.setStatus(HttpStatus.TOO_MANY_REQUESTS.value());
            response.setContentType("application/json");
            response.getWriter().write("{\"error\": \"Too many requests. Please try again later.\", \"status\": 429}");
            return;
        }

        filterChain.doFilter(request, response);
    }

    synchronized boolean isAllowed(String key, int limit, long nowNanos) {
        if (nextCleanupNanos == 0 || nowNanos - nextCleanupNanos >= 0) {
            requestCounts.entrySet().removeIf(
                    entry -> nowNanos - entry.getValue().windowStartNanos >= WINDOW_NANOS);
            nextCleanupNanos = nowNanos + WINDOW_NANOS;
        }

        RequestCounter counter = requestCounts.get(key);
        if (counter == null) {
            if (requestCounts.size() >= MAX_TRACKED_COUNTERS) {
                return false;
            }
            requestCounts.put(key, new RequestCounter(nowNanos));
            return true;
        }

        if (nowNanos - counter.windowStartNanos >= WINDOW_NANOS) {
            counter.windowStartNanos = nowNanos;
            counter.count = 1;
        } else {
            counter.count++;
        }
        return counter.count <= limit;
    }

    String getClientIp(HttpServletRequest request) {
        String remoteAddress = request.getRemoteAddr();
        if (!isTrustedProxy(remoteAddress)) {
            return remoteAddress == null ? "unknown" : remoteAddress;
        }

        String forwardedFor = request.getHeader("X-Forwarded-For");
        if (forwardedFor == null || forwardedFor.isBlank()) {
            return remoteAddress;
        }

        String[] forwardedAddresses = forwardedFor.split(",");
        for (int i = forwardedAddresses.length - 1; i >= 0; i--) {
            String address = forwardedAddresses[i].trim();
            if (address.isEmpty()) {
                return remoteAddress;
            }
            if (!isTrustedProxy(address)) {
                return address;
            }
        }
        return remoteAddress;
    }

    private boolean isTrustedProxy(String address) {
        if (address == null || address.isBlank()) {
            return false;
        }
        return trustedProxyRanges.stream().anyMatch(range -> range.matches(address));
    }

    synchronized int trackedCounterCount() {
        return requestCounts.size();
    }
}
