package com.wayhome.security;

import com.wayhome.model.Role;
import com.wayhome.model.User;
import com.wayhome.repository.UserRepository;
import jakarta.servlet.FilterChain;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.Optional;
import java.util.concurrent.atomic.AtomicBoolean;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class JwtSessionInvalidationTest {

    @AfterEach
    void clearSecurityContext() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void passwordResetVersionInvalidatesPreviouslyIssuedJwt() throws Exception {
        JwtUtil jwtUtil = new JwtUtil();
        ReflectionTestUtils.setField(jwtUtil, "secret",
                "0123456789abcdef0123456789abcdef0123456789abcdef0123456789abcdef");
        ReflectionTestUtils.setField(jwtUtil, "expirationMs", 3_600_000L);

        UserRepository userRepository = mock(UserRepository.class);
        User currentUser = User.builder()
                .email("student@wayhome.test")
                .role(Role.STUDENT)
                .status("Active")
                .tokenVersion(1)
                .build();
        when(userRepository.findByEmail(currentUser.getEmail())).thenReturn(Optional.of(currentUser));

        String oldToken = jwtUtil.generateToken(currentUser.getEmail(), "STUDENT", 0);
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.addHeader("Authorization", "Bearer " + oldToken);
        MockHttpServletResponse response = new MockHttpServletResponse();
        AtomicBoolean authenticatedDuringChain = new AtomicBoolean();
        FilterChain chain = (req, res) ->
                authenticatedDuringChain.set(SecurityContextHolder.getContext().getAuthentication() != null);

        new JwtAuthenticationFilter(jwtUtil, userRepository).doFilter(request, response, chain);

        assertFalse(authenticatedDuringChain.get());
    }
}
