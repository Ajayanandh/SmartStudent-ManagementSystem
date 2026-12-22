package com.smartstudent.backend.dto.attendance;

import com.smartstudent.backend.entity.AttendanceStatus;
import lombok.Builder;
import lombok.Getter;

import java.time.LocalDate;

@Getter
@Builder
public class AttendanceRecordDto {
    private final Long id;
    private final Long sessionId;
    private final Long courseOfferingId;
    private final String courseCode;
    private final String courseTitle;
    private final LocalDate sessionDate;
    private final Integer sessionNumber;
    private final Long studentId;
    private final String studentCode;
    private final String studentName;
    private final AttendanceStatus status;
    private final String remarks;
}
