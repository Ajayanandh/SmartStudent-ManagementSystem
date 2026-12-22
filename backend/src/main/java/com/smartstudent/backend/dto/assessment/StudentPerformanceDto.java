package com.smartstudent.backend.dto.assessment;

import lombok.Builder;
import lombok.Getter;

import java.math.BigDecimal;
import java.util.List;

@Getter
@Builder
public class StudentPerformanceDto {
    private final Long studentId;
    private final int totalAssessments;
    private final BigDecimal totalMarksObtained;
    private final BigDecimal totalMaxMarks;
    private final double overallPercentage;
    private final List<MarkDto> marks;
}
