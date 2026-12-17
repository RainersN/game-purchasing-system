package com.example.gameservice.kafka;

import com.example.gameservice.event.PaymentCompletedEvent;
import com.example.gameservice.exception.UnprocessableEventException;
import com.example.gameservice.service.OwnershipService;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Component
public class PaymentCompletedConsumer {

    private static final Logger log = LoggerFactory.getLogger(PaymentCompletedConsumer.class);

    private final OwnershipService ownershipService;
    private final ObjectMapper objectMapper;

    public PaymentCompletedConsumer(OwnershipService ownershipService, ObjectMapper objectMapper) {
        this.ownershipService = ownershipService;
        this.objectMapper = objectMapper;
    }

    @KafkaListener(topics = "${app.kafka.topic}")
    public void onMessage(String message) {
        PaymentCompletedEvent event;
        try {
            event = objectMapper.readValue(message, PaymentCompletedEvent.class);
        } catch (JsonProcessingException e) {
            throw new UnprocessableEventException("Unreadable message: " + message, e);
        }
        log.info("Received PaymentCompleted: {}", message);
        ownershipService.addOwnedGame(event);
    }
}
