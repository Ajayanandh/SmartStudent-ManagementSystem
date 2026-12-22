package com.smartstudent.backend.service;

import com.smartstudent.backend.dto.PagedResponse;
import com.smartstudent.backend.dto.auth.UserSummaryDto;
import com.smartstudent.backend.dto.user.CreateUserRequest;
import com.smartstudent.backend.dto.user.UpdateRolesRequest;
import com.smartstudent.backend.dto.user.UpdateUserRequest;
import com.smartstudent.backend.entity.AppUser;
import com.smartstudent.backend.entity.Role;
import com.smartstudent.backend.exception.DuplicateResourceException;
import com.smartstudent.backend.exception.ResourceNotFoundException;
import com.smartstudent.backend.repository.AppUserRepository;
import com.smartstudent.backend.repository.RefreshTokenRepository;
import com.smartstudent.backend.repository.RoleRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.HashSet;
import java.util.Set;

@Service
@RequiredArgsConstructor
public class UserService {

    private final AppUserRepository appUserRepository;
    private final RoleRepository roleRepository;
    private final RefreshTokenRepository refreshTokenRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuditLogService auditLogService;

    @Transactional
    public UserSummaryDto createUser(CreateUserRequest request, Long actorUserId) {
        String username = request.getUsername().trim();
        String email = request.getEmail().trim().toLowerCase();

        if (appUserRepository.existsByUsernameIgnoreCase(username)) {
            throw new DuplicateResourceException("Username already exists");
        }
        if (appUserRepository.existsByEmailIgnoreCase(email)) {
            throw new DuplicateResourceException("Email already exists");
        }

        Set<Role> resolvedRoles = resolveRoles(request.getRoles());
        AppUser user = AppUser.builder()
                .username(username)
                .email(email)
                .passwordHash(passwordEncoder.encode(request.getPassword()))
                .fullName(request.getFullName().trim())
                .phone(request.getPhone())
                .active(true)
                .roles(resolvedRoles)
                .build();

        AppUser saved = appUserRepository.save(user);
        auditLogService.record(actorUserId, "USER_CREATED", "USER", String.valueOf(saved.getId()),
                "Created user " + saved.getUsername(), null);
        return AuthService.toUserSummary(saved);
    }

    @Transactional(readOnly = true)
    public PagedResponse<UserSummaryDto> listUsers(String role, String search, Pageable pageable) {
        String cleanRole = (role == null || role.isBlank()) ? null : role.trim();
        String cleanSearch = (search == null || search.isBlank()) ? null : search.trim();
        Page<AppUser> page = appUserRepository.search(cleanRole, cleanSearch, pageable);
        return PagedResponse.from(page, AuthService::toUserSummary);
    }

    @Transactional(readOnly = true)
    public UserSummaryDto getUserById(Long id) {
        AppUser user = appUserRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
        return AuthService.toUserSummary(user);
    }

    @Transactional
    public UserSummaryDto updateUser(Long id, UpdateUserRequest request, Long actorUserId) {
        AppUser user = appUserRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));

        String newEmail = request.getEmail().trim().toLowerCase();
        if (!user.getEmail().equalsIgnoreCase(newEmail) && appUserRepository.existsByEmailIgnoreCase(newEmail)) {
            throw new DuplicateResourceException("Email already exists");
        }

        user.setEmail(newEmail);
        user.setFullName(request.getFullName().trim());
        user.setPhone(request.getPhone());
        if (request.getActive() != null) {
            user.setActive(request.getActive());
            if (!request.getActive()) {
                refreshTokenRepository.revokeAllActiveByUserId(user.getId(), Instant.now());
            }
        }

        AppUser saved = appUserRepository.save(user);
        auditLogService.record(actorUserId, "USER_UPDATED", "USER", String.valueOf(saved.getId()),
                "Updated user " + saved.getUsername(), null);
        return AuthService.toUserSummary(saved);
    }

    @Transactional
    public UserSummaryDto updateUserRoles(Long id, UpdateRolesRequest request, Long actorUserId) {
        AppUser user = appUserRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
        user.setRoles(resolveRoles(request.getRoles()));
        AppUser saved = appUserRepository.save(user);
        auditLogService.record(actorUserId, "USER_ROLES_UPDATED", "USER", String.valueOf(saved.getId()),
                "Updated roles for " + saved.getUsername(), null);
        return AuthService.toUserSummary(saved);
    }

    @Transactional
    public UserSummaryDto setActiveStatus(Long id, boolean active, Long actorUserId) {
        AppUser user = appUserRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
        user.setActive(active);
        if (!active) {
            refreshTokenRepository.revokeAllActiveByUserId(user.getId(), Instant.now());
        }
        AppUser saved = appUserRepository.save(user);
        auditLogService.record(actorUserId, active ? "USER_ACTIVATED" : "USER_DEACTIVATED",
                "USER", String.valueOf(saved.getId()), "Status set to " + active, null);
        return AuthService.toUserSummary(saved);
    }

    private Set<Role> resolveRoles(Set<String> roleNames) {
        Set<Role> roles = new HashSet<>();
        for (String name : roleNames) {
            String normalized = name.trim().toUpperCase();
            Role role = roleRepository.findByName(normalized)
                    .orElseThrow(() -> new ResourceNotFoundException("Role not found: " + normalized));
            roles.add(role);
        }
        return roles;
    }
}
