package com.studentfeedback.dto;

public record LoginResponse(
    String token,
    UserSummary user
) {
    public record UserSummary(
        String userId,
        String fullName,
        String email,
        String role
    ) {}
}
