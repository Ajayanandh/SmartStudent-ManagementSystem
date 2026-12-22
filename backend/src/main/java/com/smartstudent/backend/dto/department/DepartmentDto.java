package com.smartstudent.backend.dto.department;

import lombok.Builder;
import lombok.Getter;

import java.time.Instant;

@Getter
@Builder
public class DepartmentDto {
    private final Long id;
    private final String code;
    private final String name;
    private final String description;
    private final String headName;
    private final boolean active;
    private final Instant createdAt;
    private final Instant updatedAt;
}
