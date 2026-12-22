package com.smartstudent.backend.dto.assessment;

import lombok.Builder;
import lombok.Getter;

import java.math.BigDecimal;

@Getter
@Builder
public class MarkDto {
    private final Long id;
    private final Long assessmentId;
    private final String assessmentTitle;
    private final String courseCode;
    private final String courseTitle;
    private final Long studentId;
    private final String studentCode;
    private final String studentName;
    private final BigDecimal marksObtained;
    private final BigDecimal maxMarks;
    private final double percentage;
    private final boolean published;
    private final String remarks;
}
