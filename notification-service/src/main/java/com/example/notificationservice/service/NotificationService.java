package com.example.notificationservice.service;

import com.example.notificationservice.event.PaymentCompletedEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

@Service
public class NotificationService {

    private static final Logger log = LoggerFactory.getLogger(NotificationService.class);

    /** There is no real email: "sending" is a log line. Returns false if the event is too incomplete to notify. */
    public boolean sendEmail(PaymentCompletedEvent event) {
        if (event.purchaseId() == null || event.userId() == null || event.gameId() == null) {
            log.warn("Not sending an email, event has missing fields: {}", event);
            return false;
        }
        log.info("Email sent to user {}: purchase {} of game {} is complete",
                event.userId(), event.purchaseId(), event.gameId());
        return true;
    }
}
