package com.studentfeedback.dto;

import jakarta.validation.constraints.*;

public record RegisterRequest(
    @NotBlank(message = "Student ID is required") String userId,
    @NotBlank(message = "Full name is required") String fullName,
    @NotBlank(message = "Email is required") @Email(message = "Invalid email format") String email,
    @NotBlank(message = "Password is required") @Size(min = 6, max = 100, message = "Password must be at least 6 characters") String password,
    @NotNull(message = "Department is required") Long departmentId,
    @Min(1) @Max(10) int semester,
    String rollNumber,
    String phoneNumber
) {}
