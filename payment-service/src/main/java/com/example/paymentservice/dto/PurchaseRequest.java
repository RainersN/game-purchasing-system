package com.example.paymentservice.dto;

public record PurchaseRequest(Long userId, Long gameId, boolean simulateFailure) {
}
