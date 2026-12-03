package com.wayhome.security;

import jakarta.servlet.FilterChain;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RateLimitingFilterTest {

    @Test
    void ignoresUntrustedForwardedHeadersForClientIdentity() throws Exception {
        RateLimitingFilter filter = new RateLimitingFilter("");

        for (int i = 1; i <= 25; i++) {
            assertEquals(200, invoke(filter, "10.1.2.3", "198.51.100." + i, "/api/auth/login"));
        }
        assertEquals(429, invoke(filter, "10.1.2.3", "203.0.113.200", "/api/auth/login"));
    }

    @Test
    void usesRightmostUntrustedAddressBehindConfiguredProxy() throws Exception {
        RateLimitingFilter filter = new RateLimitingFilter("10.0.0.0/8");

        for (int i = 1; i <= 25; i++) {
            assertEquals(200, invoke(filter, "10.1.2.3",
                    "192.0.2." + i + ", 198.51.100.45", "/api/auth/login"));
        }
        assertEquals(429, invoke(filter, "10.1.2.3",
                "203.0.113.88, 198.51.100.45", "/api/auth/login"));
    }

    @Test
    void boundsCounterMemoryAndExpiresOldWindows() {
        RateLimitingFilter filter = new RateLimitingFilter("");
        for (int i = 0; i < 4096; i++) {
            assertTrue(filter.isAllowed("client-" + i, 150, 1));
        }
        assertFalse(filter.isAllowed("overflow-client", 150, 1));
        assertEquals(4096, filter.trackedCounterCount());

        assertTrue(filter.isAllowed("after-expiry", 150, 60_000_000_002L));
        assertEquals(1, filter.trackedCounterCount());
    }

    private int invoke(RateLimitingFilter filter, String remoteAddress, String forwardedFor,
                      String path) throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest("POST", path);
        request.setRemoteAddr(remoteAddress);
        request.addHeader("X-Forwarded-For", forwardedFor);
        MockHttpServletResponse response = new MockHttpServletResponse();
        AtomicInteger passed = new AtomicInteger();
        FilterChain chain = (req, res) -> passed.incrementAndGet();

        filter.doFilter(request, response, chain);
        assertEquals(response.getStatus() == 429 ? 0 : 1, passed.get());
        return response.getStatus();
    }
}
