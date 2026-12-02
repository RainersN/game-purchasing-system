package com.example.paymentservice.service;

import com.example.paymentservice.event.PaymentCompletedEvent;
import com.example.paymentservice.event.PaymentEventPublisher;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.time.Instant;
import java.util.UUID;

@Service
public class PaymentService {

    private static final Logger log = LoggerFactory.getLogger(PaymentService.class);

    private final PaymentEventPublisher publisher;

    public PaymentService(PaymentEventPublisher publisher) {
        this.publisher = publisher;
    }

    public PaymentCompletedEvent pay(Long userId, Long gameId, boolean simulateFailure) {
        if (userId == null || gameId == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "userId and gameId are required");
        }
        if (simulateFailure) {
            log.info("Payment failed for userId {} and gameId {}, no event published", userId, gameId);
            throw new ResponseStatusException(HttpStatus.PAYMENT_REQUIRED, "Payment failed");
        }

        PaymentCompletedEvent event = new PaymentCompletedEvent(
                UUID.randomUUID().toString(), userId, gameId, Instant.now().getEpochSecond());
        try {
            publisher.publish(event);
        } catch (IllegalStateException e) {
            log.error("Payment event could not be published", e);
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "Payment could not be completed, please try again");
        }
        return event;
    }
}
