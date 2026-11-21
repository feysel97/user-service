package com.microservice.userservice.dto;

public record UserProfileUpdatedEvent(
        Long userId,
        String username,
        String firstName,
        String lastName,
        String phoneNumber,
        String profilePictureUrl
) {}