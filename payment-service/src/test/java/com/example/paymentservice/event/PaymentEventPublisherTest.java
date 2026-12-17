package com.example.paymentservice.event;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.apache.kafka.clients.producer.RecordMetadata;
import org.apache.kafka.common.KafkaException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.support.SendResult;

import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutionException;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PaymentEventPublisherTest {

    @Mock
    private KafkaTemplate<String, String> kafkaTemplate;

    private static final String TOPIC = "gamePurchases";

    private final ObjectMapper objectMapper = new ObjectMapper();
    private final PaymentCompletedEvent event = new PaymentCompletedEvent("purchase-1", 12L, 35L, 1795525360L);

    private PaymentEventPublisher publisher;

    @BeforeEach
    void setUp() {
        publisher = new PaymentEventPublisher(kafkaTemplate, objectMapper, TOPIC);
    }

    @Test
    void sendsTheEventAsJsonToTheTopicKeyedByUserId() throws Exception {
        SendResult<String, String> result = new SendResult<>(null, mock(RecordMetadata.class));
        CompletableFuture<SendResult<String, String>> sent = CompletableFuture.completedFuture(result);
        when(kafkaTemplate.send(eq(TOPIC), eq("12"), anyString())).thenReturn(sent);

        publisher.publish(event);

        ArgumentCaptor<String> json = ArgumentCaptor.forClass(String.class);
        verify(kafkaTemplate).send(eq(TOPIC), eq("12"), json.capture());
        JsonNode message = objectMapper.readTree(json.getValue());
        assertEquals("purchase-1", message.get("purchaseId").asText());
        assertEquals(12L, message.get("userId").asLong());
        assertEquals(35L, message.get("gameId").asLong());
        assertEquals(1795525360L, message.get("timestamp").asLong());
    }

    @Test
    void throwsWhenKafkaReportsAnError() {
        CompletableFuture<SendResult<String, String>> failed = new CompletableFuture<>();
        failed.completeExceptionally(new RuntimeException("broker down"));
        when(kafkaTemplate.send(eq(TOPIC), eq("12"), anyString())).thenReturn(failed);

        IllegalStateException e = assertThrows(IllegalStateException.class, () -> publisher.publish(event));

        assertInstanceOf(ExecutionException.class, e.getCause());
    }

    @Test
    void throwsWhenSendFailsImmediatelyWithAKafkaException() {
        when(kafkaTemplate.send(eq(TOPIC), eq("12"), anyString())).thenThrow(new KafkaException("Failed to construct kafka producer"));

        IllegalStateException e = assertThrows(IllegalStateException.class, () -> publisher.publish(event));

        assertInstanceOf(KafkaException.class, e.getCause());
    }

    @Test
    void throwsWhenSendFailsImmediatelyWithASpringKafkaException() {
        when(kafkaTemplate.send(eq(TOPIC), eq("12"), anyString()))
                .thenThrow(new org.springframework.kafka.KafkaException("Send failed"));

        IllegalStateException e = assertThrows(IllegalStateException.class, () -> publisher.publish(event));

        assertInstanceOf(org.springframework.kafka.KafkaException.class, e.getCause());
    }

    @Test
    void keepsTheInterruptFlagWhenInterruptedWhileWaiting() {
        CompletableFuture<SendResult<String, String>> neverCompletes = new CompletableFuture<>();
        when(kafkaTemplate.send(eq(TOPIC), eq("12"), anyString())).thenReturn(neverCompletes);

        Thread.currentThread().interrupt();
        try {
            assertThrows(IllegalStateException.class, () -> publisher.publish(event));
            assertTrue(Thread.currentThread().isInterrupted());
        } finally {
            Thread.interrupted();
        }
    }
}
