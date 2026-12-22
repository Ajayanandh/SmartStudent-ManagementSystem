package com.smartstudent.backend.dto.attendance;

import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class AttendanceSummaryDto {
    private final Long studentId;
    private final long totalSessions;
    private final long presentCount;
    private final long lateCount;
    private final long excusedCount;
    private final long absentCount;
    private final double attendancePercentage;
}
