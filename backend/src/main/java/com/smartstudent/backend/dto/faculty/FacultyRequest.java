package com.smartstudent.backend.dto.faculty;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDate;

@Getter
@Setter
public class FacultyRequest {

    private Long userId;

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

    @NotBlank(message = "Faculty code is required")
    @Size(max = 30)
    private String facultyCode;

    @NotBlank(message = "Designation is required")
    @Size(max = 80)
    private String designation;

    @Size(max = 120)
    private String specialization;

    @NotNull(message = "Hire date is required")
    private LocalDate hireDate;

    private Boolean active;
}
