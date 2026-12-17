package com.studentfeedback.dto;

import jakarta.validation.constraints.*;

public record SubjectUpsertRequest(
    @NotBlank(message = "Subject code is required") String code,
    @NotBlank(message = "Subject name is required") String name,
    @NotNull(message = "Department is required") Long departmentId,
    @Min(1) @Max(10) int semester,
    @Min(1) @Max(6) int credits
) {}
