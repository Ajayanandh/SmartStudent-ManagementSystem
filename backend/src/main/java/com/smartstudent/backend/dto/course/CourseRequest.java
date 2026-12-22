package com.smartstudent.backend.dto.course;

import jakarta.validation.constraints.*;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class CourseRequest {
    @NotNull(message = "Department ID is required")
    private Long departmentId;

    @NotBlank(message = "Course code is required")
    @Size(max = 20)
    private String courseCode;

    @NotBlank(message = "Course title is required")
    @Size(max = 150)
    private String title;

    @Size(max = 500)
    private String description;

    @NotNull(message = "Credits are required")
    @Min(1)
    @Max(10)
    private Integer credits;

    @Min(1)
    @Max(12)
    private Integer semester;

    private Boolean active;
}
