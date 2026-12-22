package com.smartstudent.backend.dto.student;

import lombok.Builder;
import lombok.Getter;

import java.time.Instant;
import java.time.LocalDate;

@Getter
@Builder
public class StudentDto {
    private final Long id;
    private final Long userId;
    private final String username;
    private final String email;
    private final String fullName;
    private final String phone;
    private final Long departmentId;
    private final String departmentCode;
    private final String departmentName;
    private final String studentCode;
    private final Integer academicYear;
    private final Integer semester;
    private final LocalDate enrollmentDate;
    private final String guardianName;
    private final String guardianPhone;
    private final String address;
    private final boolean active;
    private final Instant createdAt;
    private final Instant updatedAt;
}
