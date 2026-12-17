package com.studentfeedback.dto;

import jakarta.validation.constraints.*;

public record RegisterRequest(
    @NotBlank(message = "USN / Student ID is required")
    @Size(min = 3, max = 40, message = "USN / Student ID must be between 3 and 40 characters")
    @Pattern(regexp = "^[A-Za-z0-9_-]+$", message = "USN / Student ID may only contain letters, numbers, '-' and '_'")
    String userId,

    @NotBlank(message = "Full name is required")
    @Size(min = 2, max = 120, message = "Full name must be between 2 and 120 characters")
    String fullName,

    @NotBlank(message = "Email is required")
    @Email(message = "Invalid email format")
    @Size(max = 150, message = "Email must not exceed 150 characters")
    String email,

    @NotBlank(message = "Password is required")
    @Size(min = 6, max = 100, message = "Password must be at least 6 characters")
    String password,

    @NotBlank(message = "Confirm Password is required")
    String confirmPassword,

    @NotNull(message = "Department is required")
    Long departmentId,

    @Min(value = 1, message = "Semester must be between 1 and 10")
    @Max(value = 10, message = "Semester must be between 1 and 10")
    int semester,

    String rollNumber,

    @NotBlank(message = "Phone number is required")
    @Pattern(regexp = "^[+0-9()\\s-]{7,25}$", message = "Invalid phone number format")
    String phoneNumber,

    String role
) {}
