package com.smartstudent.backend.dto.attendance;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDate;

@Getter
@Setter
public class AttendanceSessionRequest {
    @NotNull(message = "Course offering ID is required")
    private Long courseOfferingId;

    @NotNull(message = "Session date is required")
    private LocalDate sessionDate;

    @Min(1)
    private Integer sessionNumber;

    @Size(max = 200)
    private String topic;
}
