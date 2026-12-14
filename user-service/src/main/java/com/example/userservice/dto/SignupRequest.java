package com.example.userservice.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Body of POST /signup. */
public record SignupRequest(
        @NotBlank(message = "Username and password are required")
        @Size(min = 3, max = 30, message = "Username must be 3-30 characters")
        String username,

        @NotBlank(message = "Username and password are required")
        @Size(min = 6, message = "Password must be at least 6 characters")
        String password) {

    /** Surrounding spaces are not part of the username, so trim before the constraints run. */
    public SignupRequest {
        username = username == null ? null : username.trim();
    }
}
