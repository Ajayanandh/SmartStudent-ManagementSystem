package com.smartstudent.backend.dto.assessment;

import com.smartstudent.backend.entity.AssessmentType;
import lombok.Builder;
import lombok.Getter;

import java.math.BigDecimal;
import java.time.LocalDate;

@Getter
@Builder
public class AssessmentDto {
    private final Long id;
    private final Long courseOfferingId;
    private final String courseCode;
    private final String courseTitle;
    private final String title;
    private final AssessmentType assessmentType;
    private final BigDecimal maxMarks;
    private final BigDecimal weightage;
    private final LocalDate assessmentDate;
    private final boolean published;
}
