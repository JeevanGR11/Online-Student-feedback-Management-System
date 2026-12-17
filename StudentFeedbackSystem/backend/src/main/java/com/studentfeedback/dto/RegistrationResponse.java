package com.studentfeedback.dto;

public record RegistrationResponse(
    String status,
    String message,
    RegisteredUserSummary user
) {
    public record RegisteredUserSummary(
        String userId,
        String fullName,
        String email,
        String role,
        String status,
        String registeredAt
    ) {}
}
