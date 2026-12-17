package com.studentfeedback.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record DepartmentUpsertRequest(
    @NotBlank(message = "Department code is required") @Size(max = 20) String code,
    @NotBlank(message = "Department name is required") @Size(max = 120) String name
) {}
