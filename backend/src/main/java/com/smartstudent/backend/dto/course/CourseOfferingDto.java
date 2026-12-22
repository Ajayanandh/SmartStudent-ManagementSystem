package com.smartstudent.backend.dto.course;

import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class CourseOfferingDto {
    private final Long id;
    private final Long courseId;
    private final String courseCode;
    private final String courseTitle;
    private final Long facultyId;
    private final String facultyCode;
    private final String facultyName;
    private final String academicTerm;
    private final String section;
    private final Integer maxCapacity;
    private final boolean active;
}
