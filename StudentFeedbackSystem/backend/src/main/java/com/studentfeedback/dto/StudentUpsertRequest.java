package com.studentfeedback.dto;

import jakarta.validation.constraints.*;

public record StudentUpsertRequest(
    @NotBlank(message = "User ID is required") String userId,
    @NotBlank(message = "Full name is required") String fullName,
    @NotBlank(message = "Email is required") @Email(message = "Invalid email format") String email,
    String password,
    @NotNull(message = "Department is required") Long departmentId,
    @Min(1) @Max(10) int semester,
    @NotBlank(message = "Roll number is required") String rollNumber,
    String phoneNumber
) {}
