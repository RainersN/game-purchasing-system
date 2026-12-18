package com.example.notificationservice.kafka;

import com.example.notificationservice.event.PaymentCompletedEvent;
import com.example.notificationservice.service.NotificationService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

@ExtendWith(MockitoExtension.class)
class PaymentCompletedConsumerTest {

    @Mock
    private NotificationService notificationService;

    private PaymentCompletedConsumer consumer;

    @BeforeEach
    void setUp() {
        consumer = new PaymentCompletedConsumer(notificationService, new ObjectMapper());
    }

    @Test
    void passesTheParsedEventToTheNotificationService() {
        consumer.onMessage("""
                {"purchaseId": "purchase-1", "userId": 12, "gameId": 35, "timestamp": 1795525360}
                """);

        verify(notificationService).sendEmail(new PaymentCompletedEvent("purchase-1", 12L, 35L, 1795525360L));
    }

    @Test
    void skipsAMessageThatIsNotJson() {
        assertDoesNotThrow(() -> consumer.onMessage("this is not json"));

        verifyNoInteractions(notificationService);
    }

    @Test
    void skipsAMessageWithTheWrongFieldTypes() {
        assertDoesNotThrow(() -> consumer.onMessage("""
                {"purchaseId": "purchase-1", "userId": "abc", "gameId": 35, "timestamp": 1795525360}
                """));

        verifyNoInteractions(notificationService);
    }
}
