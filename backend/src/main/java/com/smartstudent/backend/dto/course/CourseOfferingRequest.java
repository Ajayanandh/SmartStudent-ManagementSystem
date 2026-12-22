package com.smartstudent.backend.dto.course;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class CourseOfferingRequest {
    @NotNull(message = "Course ID is required")
    private Long courseId;

    @NotNull(message = "Faculty ID is required")
    private Long facultyId;

    @NotBlank(message = "Academic term is required")
    @Size(max = 40)
    private String academicTerm;

    @Size(max = 10)
    private String section;

    @Min(1)
    private Integer maxCapacity;
}
