package com.minibkash.service;

import com.minibkash.dto.request.LoginRequest;
import com.minibkash.dto.request.RefreshTokenRequest;
import com.minibkash.dto.request.RegisterRequest;
import com.minibkash.dto.response.AuthResponse;
import com.minibkash.entity.User;
import com.minibkash.entity.UserStatus;
import com.minibkash.entity.Wallet;
import com.minibkash.exception.AuthenticationException;
import com.minibkash.exception.DuplicateResourceException;
import com.minibkash.repository.UserRepository;
import com.minibkash.repository.WalletRepository;
import com.minibkash.security.JwtTokenProvider;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Slf4j
public class AuthService {

    private final UserRepository userRepository;
    private final WalletRepository walletRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtTokenProvider jwtTokenProvider;
    private final AuditService auditService;

    @Value("${app.security.max-failed-attempts:5}")
    private int maxFailedAttempts;

    @Value("${app.security.lock-duration-minutes:30}")
    private int lockDurationMinutes;

    @Value("${app.jwt.expiration:3600000}")
    private long jwtExpiration;

    @Transactional
    public AuthResponse register(RegisterRequest request) {
        if (userRepository.existsByPhoneNumber(request.getPhoneNumber())) {
            throw new DuplicateResourceException("User with this phone number");
        }

        User user = User.builder()
                .phoneNumber(request.getPhoneNumber())
                .passwordHash(passwordEncoder.encode(request.getPassword()))
                .status(UserStatus.ACTIVE)
                .build();
        user = userRepository.save(user);

        Wallet wallet = Wallet.builder()
                .user(user)
                .currency("BDT")
                .build();
        walletRepository.save(wallet);

        // Audit log
        auditService.logUserAction(user.getId(), "USER_REGISTERED", "USER", user.getId().toString(), null, "New user registered");

        return generateTokenResponse(user.getId().toString());
    }

    @Transactional
    public AuthResponse login(LoginRequest request) {
        User user = userRepository.findByPhoneNumber(request.getPhoneNumber())
                .orElseThrow(() -> new AuthenticationException("Invalid credentials"));

        if (user.getStatus() != UserStatus.ACTIVE) {
            auditService.logUserAction(user.getId(), "LOGIN_FAILED", "USER", user.getId().toString(), null, "Account not active");
            throw new AuthenticationException("Account is not active");
        }

        if (user.isAccountLocked()) {
            auditService.logUserAction(user.getId(), "LOGIN_FAILED", "USER", user.getId().toString(), null, "Account locked");
            throw new AuthenticationException("Account is locked. Try again later");
        }

        if (!passwordEncoder.matches(request.getPassword(), user.getPasswordHash())) {
            handleFailedLogin(user);
            auditService.logUserAction(user.getId(), "LOGIN_FAILED", "USER", user.getId().toString(), null, "Invalid password");
            throw new AuthenticationException("Invalid credentials");
        }

        user.resetFailedAttempts();
        userRepository.save(user);

        // Audit log
        auditService.logUserAction(user.getId(), "LOGIN_SUCCESS", "USER", user.getId().toString(), null, "User logged in");

        return generateTokenResponse(user.getId().toString());
    }

    public AuthResponse refreshToken(RefreshTokenRequest request) {
        String refreshToken = request.getRefreshToken();

        if (!jwtTokenProvider.validateToken(refreshToken)) {
            throw new AuthenticationException("Invalid refresh token");
        }

        if (!jwtTokenProvider.isRefreshToken(refreshToken)) {
            throw new AuthenticationException("Token is not a refresh token");
        }

        String userId = jwtTokenProvider.getUserIdFromToken(refreshToken);
        return generateTokenResponse(userId);
    }

    private void handleFailedLogin(User user) {
        user.incrementFailedAttempts();
        if (user.getFailedLoginAttempts() >= maxFailedAttempts) {
            user.lockAccount(lockDurationMinutes);
            log.warn("Account locked for user: {}", user.getId());
        }
        userRepository.save(user);
    }

    private AuthResponse generateTokenResponse(String userId) {
        return AuthResponse.builder()
                .accessToken(jwtTokenProvider.generateToken(userId))
                .refreshToken(jwtTokenProvider.generateRefreshToken(userId))
                .tokenType("Bearer")
                .expiresIn(jwtExpiration / 1000)
                .build();
    }
}
