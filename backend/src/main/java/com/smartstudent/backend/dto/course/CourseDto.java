package com.smartstudent.backend.dto.course;

import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class CourseDto {
    private final Long id;
    private final Long departmentId;
    private final String departmentCode;
    private final String departmentName;
    private final String courseCode;
    private final String title;
    private final String description;
    private final Integer credits;
    private final Integer semester;
    private final boolean active;
}
