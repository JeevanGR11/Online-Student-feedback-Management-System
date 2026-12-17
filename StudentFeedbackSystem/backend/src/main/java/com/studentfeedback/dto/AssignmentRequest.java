package com.studentfeedback.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record AssignmentRequest(
    @NotNull(message = "Teacher is required") Long teacherId,
    @NotNull(message = "Subject is required") Long subjectId,
    String evaluationCycle
) {}
