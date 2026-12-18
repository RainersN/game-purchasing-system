package com.example.notificationservice.event;

public record PaymentCompletedEvent(String purchaseId, Long userId, Long gameId, Long timestamp) {
}
