package com.example.paymentservice.dto;

import jakarta.validation.constraints.NotNull;

public record PurchaseRequest(
        @NotNull(message = "userId and gameId are required") Long userId,
        @NotNull(message = "userId and gameId are required") Long gameId,
        boolean simulateFailure) {
}
