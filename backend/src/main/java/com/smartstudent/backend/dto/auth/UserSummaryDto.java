package com.smartstudent.backend.dto.auth;

import lombok.Builder;
import lombok.Getter;

import java.util.Set;

@Getter
@Builder
public class UserSummaryDto {
    private final Long id;
    private final String username;
    private final String email;
    private final String fullName;
    private final String phone;
    private final boolean active;
    private final Set<String> roles;
}
