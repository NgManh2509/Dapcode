package com.dapcode.backend_core.config;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import java.util.Optional;
import java.util.UUID;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.util.ReflectionTestUtils;

import com.dapcode.backend_core.common.ErrorCode;
import com.dapcode.backend_core.dto.auth.AdminLoginRequest;
import com.dapcode.backend_core.entity.Users;
import com.dapcode.backend_core.exception.AppException;
import com.dapcode.backend_core.repository.UserRepository;
import com.dapcode.backend_core.service.auth.AuthServiceImpl;
import org.springframework.security.crypto.password.PasswordEncoder;

class JwtAndAuthSecurityTest {

    private JwtTokenProvider tokenProvider;
    private UserRepository userRepository;
    private JwtAuthenticationFilter jwtFilter;
    private PasswordEncoder passwordEncoder;
    private AuthServiceImpl authService;

    @BeforeEach
    void setUp() {
        tokenProvider = new JwtTokenProvider();
        ReflectionTestUtils.setField(tokenProvider, "jwtSecret", "K7vQ8zP2mR4wX9yL1tN5bC0fG3jH6kE8sA1dF4gJ7hL=");
        ReflectionTestUtils.setField(tokenProvider, "jwtExpiration", 3600000L);

        userRepository = mock(UserRepository.class);
        jwtFilter = new JwtAuthenticationFilter(tokenProvider, userRepository);
        passwordEncoder = new BCryptPasswordEncoder();
        authService = new AuthServiceImpl(userRepository, tokenProvider, passwordEncoder);
        SecurityContextHolder.clearContext();
    }

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    @Test
    @DisplayName("1. JWT: Sinh token hợp lệ, trích xuất đúng UUID và từ chối token giả mạo")
    void testGenerateAndValidateJwt() {
        UUID userId = UUID.randomUUID();
        Users user = Users.builder().id(userId).email("user@dapcode.io").username("coder").role("ROLE_USER").build();

        String token = tokenProvider.generateToken(user);

        assertTrue(tokenProvider.validateToken(token));
        assertEquals(userId, tokenProvider.getUserIdFromToken(token));
        assertFalse(tokenProvider.validateToken(token + "tampered"));
    }

    @Test
    @DisplayName("2. Filter: Chặn tài khoản bị khóa (isActive = false) dù có JWT hợp lệ")
    void testFilterBlocksLockedUser() throws Exception {
        UUID userId = UUID.randomUUID();
        Users bannedUser = Users.builder().id(userId).email("ban@dapcode.io").role("ROLE_USER").isActive(false).build();
        when(userRepository.findById(userId)).thenReturn(Optional.of(bannedUser));

        MockHttpServletRequest req = new MockHttpServletRequest();
        req.addHeader("Authorization", "Bearer " + tokenProvider.generateToken(bannedUser));

        jwtFilter.doFilterInternal(req, new MockHttpServletResponse(), new MockFilterChain());

        assertNull(SecurityContextHolder.getContext().getAuthentication());
    }

    @Test
    @DisplayName("3. Admin Auth: Chặn ROLE_USER đăng nhập Admin (1010) & Chặn Admin bị khóa (1008)")
    void testAdminAuthBlocksNonAdminAndLockedAdmin() {
        Users normalUser = Users.builder().email("user@dapcode.io").role("ROLE_USER").isActive(true).build();
        when(userRepository.findByEmail("user@dapcode.io")).thenReturn(Optional.of(normalUser));

        AppException ex1 = assertThrows(AppException.class,
                () -> authService.authenticateAdmin(new AdminLoginRequest("user@dapcode.io", "admin123")));
        assertEquals(ErrorCode.INVALID_CREDENTIALS, ex1.getErrorCode());

        Users lockedAdmin = Users.builder()
                .email("admin@dapcode.io")
                .passwordHash(passwordEncoder.encode("admin123"))
                .role("ROLE_ADMIN")
                .isActive(false)
                .build();
        when(userRepository.findByEmail("admin@dapcode.io")).thenReturn(Optional.of(lockedAdmin));

        AppException ex2 = assertThrows(AppException.class,
                () -> authService.authenticateAdmin(new AdminLoginRequest("admin@dapcode.io", "admin123")));
        assertEquals(ErrorCode.USER_LOCKED, ex2.getErrorCode());

        Users plaintextAdmin = Users.builder()
                .email("plain@dapcode.io")
                .passwordHash("admin123")
                .role("ROLE_ADMIN")
                .isActive(true)
                .build();
        when(userRepository.findByEmail("plain@dapcode.io")).thenReturn(Optional.of(plaintextAdmin));

        AppException ex3 = assertThrows(AppException.class,
                () -> authService.authenticateAdmin(new AdminLoginRequest("plain@dapcode.io", "admin123")));
        assertEquals(ErrorCode.INVALID_CREDENTIALS, ex3.getErrorCode());
    }
}
