package com.wayhome.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.wayhome.service.AuthService;
import com.wayhome.service.OtpService;
import com.wayhome.service.PasswordResetService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.ApplicationContext;
import org.springframework.http.MediaType;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.test.web.servlet.MockMvc;

import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.Map;

import static org.hamcrest.Matchers.*;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
class AuthControllerSecurityTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private ApplicationContext applicationContext;

    @MockBean
    private AuthService authService;

    @MockBean
    private OtpService otpService;

    @MockBean
    private PasswordResetService passwordResetService;

    @Test
    @DisplayName("Fix 1: POST /api/auth/forgot-password response never exposes devCode")
    void forgotPassword_neverExposesDevCode() throws Exception {
        when(passwordResetService.request(anyString()))
                .thenReturn(Map.of("message", "If an account exists with this email address, a verification code has been sent."));

        mockMvc.perform(post("/api/auth/forgot-password")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("email", "student@wayhome.test"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message", containsString("If an account exists")))
                .andExpect(jsonPath("$.devCode").doesNotExist())
                .andExpect(jsonPath("$.code").doesNotExist())
                .andExpect(jsonPath("$.otp").doesNotExist());
    }

    @Test
    @DisplayName("Fix 1: POST /api/auth/verify-reset returns token on success")
    void verifyReset_returnsToken() throws Exception {
        when(passwordResetService.verify("student@wayhome.test", "123456"))
                .thenReturn("single-use-reset-token-xyz");

        mockMvc.perform(post("/api/auth/verify-reset")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("email", "student@wayhome.test", "code", "123456"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token", is("single-use-reset-token-xyz")));
    }

    @Test
    @DisplayName("Fix 1: POST /api/auth/verify-reset returns 400 with message on invalid code")
    void verifyReset_returns400OnInvalidCode() throws Exception {
        when(passwordResetService.verify("student@wayhome.test", "000000"))
                .thenThrow(new IllegalArgumentException("Invalid verification code. 4 attempt(s) remaining."));

        mockMvc.perform(post("/api/auth/verify-reset")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("email", "student@wayhome.test", "code", "000000"))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message", containsString("Invalid verification code")));
    }

    @Test
    @DisplayName("Fix 1: POST /api/auth/reset-password completes reset successfully")
    void resetPassword_success() throws Exception {
        mockMvc.perform(post("/api/auth/reset-password")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("token", "valid-token-123", "password", "NewSecurePassword#123"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.ok", is(true)));
    }

    @Test
    @DisplayName("JWT-only security does not expose a generated password or HTTP Basic login")
    void protectedEndpointsRequireJwtAuthentication() throws Exception {
        assertTrue(applicationContext.getBeansOfType(UserDetailsService.class).isEmpty());

        mockMvc.perform(get("/api/admin/stats"))
                .andExpect(status().isUnauthorized());

        String basicCredentials = Base64.getEncoder()
                .encodeToString("user:password".getBytes(StandardCharsets.UTF_8));
        mockMvc.perform(get("/api/admin/stats")
                        .header("Authorization", "Basic " + basicCredentials))
                .andExpect(status().isUnauthorized());
    }
}

