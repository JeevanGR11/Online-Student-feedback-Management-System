package com.studentfeedback.dto;

import jakarta.validation.constraints.*;

public record FeedbackRequest(
    @NotNull(message = "Subject is required") Long subjectId,
    @NotNull(message = "Teacher is required") Long teacherId,
    @Min(1) @Max(5) int teachingQualityRating,
    @Min(1) @Max(5) int communicationRating,
    @Min(1) @Max(5) int subjectKnowledgeRating,
    @Min(1) @Max(5) int interactionRating,
    @Min(1) @Max(5) int overallRating,
    @NotBlank(message = "Comments are required") @Size(min = 5, max = 1000) String comments,
    boolean anonymous
) {}
