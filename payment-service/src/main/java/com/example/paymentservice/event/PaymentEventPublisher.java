package com.example.paymentservice.event;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.apache.kafka.common.KafkaException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.support.SendResult;
import org.springframework.stereotype.Component;

import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

@Component
public class PaymentEventPublisher {

    private static final Logger log = LoggerFactory.getLogger(PaymentEventPublisher.class);

    private final KafkaTemplate<String, String> kafkaTemplate;
    private final ObjectMapper objectMapper;
    private final String topic;

    public PaymentEventPublisher(KafkaTemplate<String, String> kafkaTemplate, ObjectMapper objectMapper,
                                 @Value("${app.kafka.topic}") String topic) {
        this.kafkaTemplate = kafkaTemplate;
        this.objectMapper = objectMapper;
        this.topic = topic;
    }

    /** Sends the event as JSON, keyed by userId, and waits until Kafka confirms it. */
    public void publish(PaymentCompletedEvent event) {
        try {
            String json = objectMapper.writeValueAsString(event);
            SendResult<String, String> result = kafkaTemplate
                    .send(topic, String.valueOf(event.userId()), json)
                    .get(5, TimeUnit.SECONDS);
            log.info("PaymentCompleted sent to {} (partition {}, offset {}): {}",
                    topic,
                    result.getRecordMetadata().partition(),
                    result.getRecordMetadata().offset(),
                    json);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();   // keep the interrupt flag for whoever is above us
            throw new IllegalStateException("Interrupted while sending PaymentCompleted event", e);
        } catch (JsonProcessingException | ExecutionException | TimeoutException | KafkaException
                 | org.springframework.kafka.KafkaException e) {
            // KafkaException is thrown straight from send() when Kafka cannot be reached before the first message
            throw new IllegalStateException("Could not send PaymentCompleted event", e);
        }
    }
}
