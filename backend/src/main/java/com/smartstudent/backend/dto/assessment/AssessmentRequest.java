package com.smartstudent.backend.dto.assessment;

import com.smartstudent.backend.entity.AssessmentType;
import jakarta.validation.constraints.*;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDate;

@Getter
@Setter
public class AssessmentRequest {
    @NotNull(message = "Course offering ID is required")
    private Long courseOfferingId;

    @NotBlank(message = "Assessment title is required")
    @Size(max = 150)
    private String title;

    @NotNull(message = "Assessment type is required")
    private AssessmentType assessmentType;

    @NotNull(message = "Max marks is required")
    @DecimalMin(value = "1.00", message = "Max marks must be at least 1.00")
    private BigDecimal maxMarks;

    @DecimalMin("0.00")
    @DecimalMax("100.00")
    private BigDecimal weightage;

    private LocalDate assessmentDate;

    private Boolean published;
}
