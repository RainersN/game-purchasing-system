package com.example.gameservice.kafka;

import com.example.gameservice.event.PaymentCompletedEvent;
import com.example.gameservice.service.OwnershipService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

@ExtendWith(MockitoExtension.class)
class PaymentCompletedConsumerTest {

    @Mock
    private OwnershipService ownershipService;

    private PaymentCompletedConsumer consumer;

    @BeforeEach
    void setUp() {
        consumer = new PaymentCompletedConsumer(ownershipService, new ObjectMapper());
    }

    @Test
    void passesTheParsedEventToTheOwnershipService() {
        consumer.onMessage("""
                {"purchaseId": "purchase-1", "userId": 12, "gameId": 35, "timestamp": 1795525360}
                """);

        verify(ownershipService).addOwnedGame(new PaymentCompletedEvent("purchase-1", 12L, 35L, 1795525360L));
    }

    @Test
    void skipsAMessageThatIsNotJson() {
        consumer.onMessage("this is not json");

        verifyNoInteractions(ownershipService);
    }

    @Test
    void skipsATruncatedMessage() {
        consumer.onMessage("{\"purchaseId\": \"purchase-1\", \"userId\": ");

        verifyNoInteractions(ownershipService);
    }

    @Test
    void skipsAMessageWithTheWrongFieldTypes() {
        consumer.onMessage("""
                {"purchaseId": "purchase-1", "userId": "abc", "gameId": 35, "timestamp": 1795525360}
                """);

        verifyNoInteractions(ownershipService);
    }
}
