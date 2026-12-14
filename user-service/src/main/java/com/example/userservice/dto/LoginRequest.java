package com.example.userservice.dto;

import jakarta.validation.constraints.NotBlank;

/** Body of POST /login. No length rules here: a wrong username or password is a 401, not a 400. */
public record LoginRequest(
        @NotBlank(message = "Username and password are required") String username,
        @NotBlank(message = "Username and password are required") String password) {

    public LoginRequest {
        username = username == null ? null : username.trim();
    }
}
