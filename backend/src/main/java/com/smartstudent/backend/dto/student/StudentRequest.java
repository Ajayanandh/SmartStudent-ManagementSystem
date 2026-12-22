package com.smartstudent.backend.dto.student;

import jakarta.validation.constraints.*;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDate;

@Getter
@Setter
public class StudentRequest {

    private Long userId;

    // Optional inline user creation fields when userId is not supplied
    @Size(min = 3, max = 50)
    private String username;

    @Email(message = "Invalid email format")
    private String email;

    @Size(min = 8, max = 100)
    private String password;

    @Size(max = 120)
    private String fullName;

    @Size(max = 20)
    private String phone;

    @NotNull(message = "Department ID is required")
    private Long departmentId;

    @NotBlank(message = "Student code is required")
    @Size(max = 30)
    private String studentCode;

    @NotNull(message = "Academic year is required")
    @Min(1)
    @Max(6)
    private Integer academicYear;

    @Min(1)
    @Max(12)
    private Integer semester;

    @NotNull(message = "Enrollment date is required")
    private LocalDate enrollmentDate;

    @Size(max = 120)
    private String guardianName;

    @Size(max = 20)
    private String guardianPhone;

    @Size(max = 255)
    private String address;

    private Boolean active;
}
