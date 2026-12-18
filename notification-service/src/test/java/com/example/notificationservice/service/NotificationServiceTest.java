package com.example.notificationservice.service;

import com.example.notificationservice.event.PaymentCompletedEvent;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class NotificationServiceTest {

    private final NotificationService notificationService = new NotificationService();

    @Test
    void sendsAnEmailForACompletePurchase() {
        assertTrue(notificationService.sendEmail(new PaymentCompletedEvent("purchase-1", 12L, 35L, 1795525360L)));
    }

    @Test
    void doesNotNeedTheTimestamp() {
        assertTrue(notificationService.sendEmail(new PaymentCompletedEvent("purchase-1", 12L, 35L, null)));
    }

    @Test
    void doesNotSendAnEmailWhenAFieldIsMissing() {
        assertFalse(notificationService.sendEmail(new PaymentCompletedEvent(null, 12L, 35L, 1L)));
        assertFalse(notificationService.sendEmail(new PaymentCompletedEvent("purchase-1", null, 35L, 1L)));
        assertFalse(notificationService.sendEmail(new PaymentCompletedEvent("purchase-1", 12L, null, 1L)));
    }
}
