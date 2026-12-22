package com.smartstudent.backend.service;

import com.smartstudent.backend.dto.auth.*;
import com.smartstudent.backend.entity.AppUser;
import com.smartstudent.backend.entity.PasswordResetToken;
import com.smartstudent.backend.entity.RefreshToken;
import com.smartstudent.backend.exception.BadRequestException;
import com.smartstudent.backend.exception.UnauthorizedException;
import com.smartstudent.backend.repository.AppUserRepository;
import com.smartstudent.backend.repository.PasswordResetTokenRepository;
import com.smartstudent.backend.repository.RefreshTokenRepository;
import com.smartstudent.backend.security.JwtService;
import com.smartstudent.backend.security.LoginRateLimiter;
import com.smartstudent.backend.security.UserPrincipal;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.DisabledException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class AuthService {

    private static final long RESET_TOKEN_EXPIRATION_SECONDS = 1800; // 30 minutes

    private final AuthenticationManager authenticationManager;
    private final AppUserRepository appUserRepository;
    private final RefreshTokenRepository refreshTokenRepository;
    private final PasswordResetTokenRepository passwordResetTokenRepository;
    private final JwtService jwtService;
    private final PasswordEncoder passwordEncoder;
    private final LoginRateLimiter loginRateLimiter;
    private final AuditLogService auditLogService;

    @Transactional
    public AuthResponse login(LoginRequest request, String clientIp) {
        String key = request.getUsernameOrEmail().trim().toLowerCase() + "|" + (clientIp == null ? "" : clientIp);
        if (loginRateLimiter.isBlocked(key)) {
            throw new UnauthorizedException("Too many failed login attempts. Please try again later.");
        }

        Authentication authentication;
        try {
            authentication = authenticationManager.authenticate(
                    new UsernamePasswordAuthenticationToken(request.getUsernameOrEmail().trim(), request.getPassword())
            );
        } catch (DisabledException ex) {
            throw new UnauthorizedException("Account is deactivated");
        } catch (BadCredentialsException ex) {
            loginRateLimiter.recordFailure(key);
            auditLogService.record(null, "LOGIN_FAILED", "AUTH", null, "Invalid credentials", clientIp);
            throw new UnauthorizedException("Invalid username/email or password");
        }

        loginRateLimiter.reset(key);
        UserPrincipal principal = (UserPrincipal) authentication.getPrincipal();
        AppUser user = appUserRepository.findById(principal.getId())
                .orElseThrow(() -> new UnauthorizedException("User account not found"));

        String accessToken = jwtService.generateAccessToken(principal);
        String rawRefreshToken = issueRefreshToken(user, null);

        auditLogService.record(user.getId(), "LOGIN_SUCCESS", "AUTH", String.valueOf(user.getId()), "User authenticated", clientIp);

        return AuthResponse.builder()
                .accessToken(accessToken)
                .refreshToken(rawRefreshToken)
                .expiresInMs(jwtService.getAccessExpirationMs())
                .user(toUserSummary(user))
                .build();
    }

    @Transactional
    public AuthResponse refresh(RefreshTokenRequest request, String clientIp) {
        String incomingHash = jwtService.sha256Hex(request.getRefreshToken().trim());
        RefreshToken existing = refreshTokenRepository.findByTokenHash(incomingHash)
                .orElseThrow(() -> new UnauthorizedException("Invalid refresh token"));

        Instant now = Instant.now();
        if (existing.isRevoked()) {
            // Reuse detected: revoke all active sessions for this user
            refreshTokenRepository.revokeAllActiveByUserId(existing.getUser().getId(), now);
            auditLogService.record(existing.getUser().getId(), "REFRESH_TOKEN_REUSE", "AUTH",
                    String.valueOf(existing.getUser().getId()), "Revoked all active tokens due to reuse", clientIp);
            throw new UnauthorizedException("Refresh token has been revoked");
        }

        if (existing.getExpiresAt().isBefore(now)) {
            existing.setRevoked(true);
            existing.setRevokedAt(now);
            refreshTokenRepository.save(existing);
            throw new UnauthorizedException("Refresh token has expired");
        }

        AppUser user = existing.getUser();
        if (!user.isActive()) {
            throw new UnauthorizedException("Account is deactivated");
        }

        String newRawRefresh = jwtService.generateOpaqueToken();
        String newHash = jwtService.sha256Hex(newRawRefresh);

        existing.setRevoked(true);
        existing.setRevokedAt(now);
        existing.setReplacedByHash(newHash);
        refreshTokenRepository.save(existing);

        RefreshToken rotated = RefreshToken.builder()
                .user(user)
                .tokenHash(newHash)
                .expiresAt(now.plusMillis(jwtService.getRefreshExpirationMs()))
                .build();
        refreshTokenRepository.save(rotated);

        UserPrincipal principal = new UserPrincipal(user);
        String newAccessToken = jwtService.generateAccessToken(principal);

        return AuthResponse.builder()
                .accessToken(newAccessToken)
                .refreshToken(newRawRefresh)
                .expiresInMs(jwtService.getAccessExpirationMs())
                .user(toUserSummary(user))
                .build();
    }

    @Transactional
    public void logout(LogoutRequest request, Long actorUserId, String clientIp) {
        String tokenHash = jwtService.sha256Hex(request.getRefreshToken().trim());
        refreshTokenRepository.findByTokenHash(tokenHash).ifPresent(token -> {
            if (!token.isRevoked()) {
                token.setRevoked(true);
                token.setRevokedAt(Instant.now());
                refreshTokenRepository.save(token);
            }
        });
        auditLogService.record(actorUserId, "LOGOUT", "AUTH",
                actorUserId == null ? null : String.valueOf(actorUserId), "User logged out", clientIp);
    }

    @Transactional(readOnly = true)
    public UserSummaryDto getCurrentUser(UserPrincipal principal) {
        if (principal == null) {
            throw new UnauthorizedException("Authentication required");
        }
        AppUser user = appUserRepository.findById(principal.getId())
                .orElseThrow(() -> new UnauthorizedException("User not found"));
        return toUserSummary(user);
    }

    @Transactional
    public void requestPasswordReset(ForgotPasswordRequest request, String clientIp) {
        appUserRepository.findByEmailIgnoreCase(request.getEmail().trim()).ifPresent(user -> {
            if (!user.isActive()) {
                return;
            }
            String rawToken = jwtService.generateOpaqueToken();
            PasswordResetToken resetToken = PasswordResetToken.builder()
                    .user(user)
                    .tokenHash(jwtService.sha256Hex(rawToken))
                    .expiresAt(Instant.now().plusSeconds(RESET_TOKEN_EXPIRATION_SECONDS))
                    .build();
            passwordResetTokenRepository.save(resetToken);
            auditLogService.record(user.getId(), "PASSWORD_RESET_REQUESTED", "AUTH",
                    String.valueOf(user.getId()), "Password reset token issued", clientIp);
        });
    }

    @Transactional
    public void resetPassword(ResetPasswordRequest request, String clientIp) {
        String tokenHash = jwtService.sha256Hex(request.getToken().trim());
        PasswordResetToken resetToken = passwordResetTokenRepository.findByTokenHash(tokenHash)
                .orElseThrow(() -> new BadRequestException("Invalid or expired reset token"));

        Instant now = Instant.now();
        if (resetToken.isUsed() || resetToken.getExpiresAt().isBefore(now)) {
            throw new BadRequestException("Invalid or expired reset token");
        }

        AppUser user = resetToken.getUser();
        user.setPasswordHash(passwordEncoder.encode(request.getNewPassword()));
        appUserRepository.save(user);

        resetToken.setUsed(true);
        resetToken.setUsedAt(now);
        passwordResetTokenRepository.save(resetToken);

        refreshTokenRepository.revokeAllActiveByUserId(user.getId(), now);
        auditLogService.record(user.getId(), "PASSWORD_RESET_COMPLETED", "AUTH",
                String.valueOf(user.getId()), "Password updated and active sessions revoked", clientIp);
    }

    private String issueRefreshToken(AppUser user, String replacedByHash) {
        String raw = jwtService.generateOpaqueToken();
        RefreshToken token = RefreshToken.builder()
                .user(user)
                .tokenHash(jwtService.sha256Hex(raw))
                .expiresAt(Instant.now().plusMillis(jwtService.getRefreshExpirationMs()))
                .replacedByHash(replacedByHash)
                .build();
        refreshTokenRepository.save(token);
        return raw;
    }

    public static UserSummaryDto toUserSummary(AppUser user) {
        return UserSummaryDto.builder()
                .id(user.getId())
                .username(user.getUsername())
                .email(user.getEmail())
                .fullName(user.getFullName())
                .phone(user.getPhone())
                .active(user.isActive())
                .roles(user.getRoles().stream()
                        .map(r -> r.getName().toUpperCase())
                        .collect(Collectors.toUnmodifiableSet()))
                .build();
    }
}
