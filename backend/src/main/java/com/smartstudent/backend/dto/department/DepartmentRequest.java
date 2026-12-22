package com.smartstudent.backend.dto.department;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class DepartmentRequest {

    @NotBlank(message = "Department code is required")
    @Size(max = 20)
    private String code;

    @NotBlank(message = "Department name is required")
    @Size(max = 120)
    private String name;

    @Size(max = 500)
    private String description;

    @Size(max = 120)
    private String headName;

    private Boolean active;
}
