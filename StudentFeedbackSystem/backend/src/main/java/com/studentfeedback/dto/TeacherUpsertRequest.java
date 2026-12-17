package com.studentfeedback.dto;

import jakarta.validation.constraints.*;

public record TeacherUpsertRequest(
    @NotBlank(message = "User ID is required") String userId,
    @NotBlank(message = "Full name is required") String fullName,
    @NotBlank(message = "Email is required") @Email(message = "Invalid email format") String email,
    String password,
    @NotNull(message = "Department is required") Long departmentId,
    @NotBlank(message = "Designation is required") String designation,
    String specialization,
    String phoneNumber
) {}
