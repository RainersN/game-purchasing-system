package com.example.paymentservice.event;

public record PaymentCompletedEvent(String purchaseId, Long userId, Long gameId, long timestamp) {
}
