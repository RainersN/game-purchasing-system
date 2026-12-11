package com.example.paymentservice.service;

import com.example.paymentservice.event.PaymentCompletedEvent;
import com.example.paymentservice.event.PaymentEventPublisher;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.web.server.ResponseStatusException;

import java.time.Instant;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

@ExtendWith(MockitoExtension.class)
class PaymentServiceTest {

    @Mock
    private PaymentEventPublisher publisher;

    @InjectMocks
    private PaymentService paymentService;

    @Test
    void successfulPaymentPublishesTheEventAndReturnsIt() {
        long before = Instant.now().getEpochSecond();

        PaymentCompletedEvent event = paymentService.pay(12L, 35L, false);

        long after = Instant.now().getEpochSecond();
        ArgumentCaptor<PaymentCompletedEvent> published = ArgumentCaptor.forClass(PaymentCompletedEvent.class);
        verify(publisher).publish(published.capture());

        assertEquals(event, published.getValue());
        assertEquals(12L, event.userId());
        assertEquals(35L, event.gameId());
        assertDoesNotThrow(() -> UUID.fromString(event.purchaseId()));
        assertTrue(event.timestamp() >= before && event.timestamp() <= after);
    }

    @Test
    void everyPaymentGetsItsOwnPurchaseId() {
        PaymentCompletedEvent first = paymentService.pay(12L, 35L, false);
        PaymentCompletedEvent second = paymentService.pay(12L, 35L, false);

        assertNotEquals(first.purchaseId(), second.purchaseId());
    }

    @Test
    void simulatedFailureReturns402AndPublishesNothing() {
        ResponseStatusException e = assertThrows(ResponseStatusException.class,
                () -> paymentService.pay(12L, 35L, true));

        assertEquals(402, e.getStatusCode().value());
        verifyNoInteractions(publisher);
    }

    @Test
    void returns503WhenTheEventCannotBePublished() {
        doThrow(new IllegalStateException("kafka down")).when(publisher).publish(any(PaymentCompletedEvent.class));

        ResponseStatusException e = assertThrows(ResponseStatusException.class,
                () -> paymentService.pay(12L, 35L, false));

        assertEquals(503, e.getStatusCode().value());
    }
}
