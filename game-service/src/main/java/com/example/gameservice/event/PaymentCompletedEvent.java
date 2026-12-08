package com.example.gameservice.event;

public record PaymentCompletedEvent(String purchaseId, Long userId, Long gameId, long timestamp) {
}
