package com.smartstudent.backend.dto.faculty;

import lombok.Builder;
import lombok.Getter;

import java.time.Instant;
import java.time.LocalDate;

@Getter
@Builder
public class FacultyDto {
    private final Long id;
    private final Long userId;
    private final String username;
    private final String email;
    private final String fullName;
    private final String phone;
    private final Long departmentId;
    private final String departmentCode;
    private final String departmentName;
    private final String facultyCode;
    private final String designation;
    private final String specialization;
    private final LocalDate hireDate;
    private final boolean active;
    private final Instant createdAt;
    private final Instant updatedAt;
}
