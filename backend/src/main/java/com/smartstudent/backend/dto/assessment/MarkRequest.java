package com.smartstudent.backend.dto.assessment;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;

@Getter
@Setter
public class MarkRequest {
    @NotNull(message = "Assessment ID is required")
    private Long assessmentId;

    @NotNull(message = "Student ID is required")
    private Long studentId;

    @NotNull(message = "Marks obtained is required")
    @DecimalMin(value = "0.00", message = "Marks cannot be negative")
    private BigDecimal marksObtained;

    @Size(max = 255)
    private String remarks;
}
