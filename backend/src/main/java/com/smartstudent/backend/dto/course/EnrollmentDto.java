package com.smartstudent.backend.dto.course;

import com.smartstudent.backend.entity.EnrollmentStatus;
import lombok.Builder;
import lombok.Getter;

import java.time.Instant;

@Getter
@Builder
public class EnrollmentDto {
    private final Long id;
    private final Long studentId;
    private final String studentCode;
    private final String studentName;
    private final Long courseOfferingId;
    private final String courseCode;
    private final String courseTitle;
    private final String academicTerm;
    private final String section;
    private final EnrollmentStatus status;
    private final Instant enrolledAt;
}
