package com.example.paymentservice.controller;

import com.example.paymentservice.event.PaymentCompletedEvent;
import com.example.paymentservice.exception.GlobalExceptionHandler;
import com.example.paymentservice.service.PaymentService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.server.ResponseStatusException;

import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(MockitoExtension.class)
class PurchaseControllerTest {

    @Mock
    private PaymentService paymentService;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(new PurchaseController(paymentService))
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
    }

    private ResultActions postPurchase(String json) throws Exception {
        return mockMvc.perform(post("/purchases").contentType(MediaType.APPLICATION_JSON).content(json));
    }

    @Test
    void successfulPurchaseReturnsThePurchaseId() throws Exception {
        when(paymentService.pay(12L, 35L, false)).thenReturn(new PaymentCompletedEvent("p-1", 12L, 35L, 1L));

        postPurchase("""
                {"userId": 12, "gameId": 35}
                """)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.purchaseId").value("p-1"));
    }

    @Test
    void simulateFailureIsPassedOnAndAFailedPaymentIs402() throws Exception {
        when(paymentService.pay(12L, 35L, true))
                .thenThrow(new ResponseStatusException(HttpStatus.PAYMENT_REQUIRED, "Payment failed"));

        postPurchase("""
                {"userId": 12, "gameId": 35, "simulateFailure": true}
                """)
                .andExpect(status().isPaymentRequired());
    }

    @Test
    void returns503WhenThePaymentCannotBeCompleted() throws Exception {
        when(paymentService.pay(12L, 35L, false))
                .thenThrow(new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "Payment could not be completed, please try again"));

        postPurchase("""
                {"userId": 12, "gameId": 35}
                """)
                .andExpect(status().isServiceUnavailable());
    }

    @Test
    void rejectsMissingUserId() throws Exception {
        postPurchase("""
                {"gameId": 35}
                """)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("userId and gameId are required"));

        verifyNoInteractions(paymentService);
    }

    @Test
    void rejectsMissingGameId() throws Exception {
        postPurchase("""
                {"userId": 12}
                """)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("userId and gameId are required"));

        verifyNoInteractions(paymentService);
    }

    @Test
    void validationErrorsUseTheSameJsonShapeAsOtherErrors() throws Exception {
        postPurchase("{}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.timestamp").exists())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.error").value("Bad Request"))
                .andExpect(jsonPath("$.message").value("userId and gameId are required"))
                .andExpect(jsonPath("$.path").value("/purchases"));
    }

    @Test
    void rejectsAnIdThatIsNotANumber() throws Exception {
        postPurchase("""
                {"userId": "abc", "gameId": 35}
                """)
                .andExpect(status().isBadRequest());

        verifyNoInteractions(paymentService);
    }

    @Test
    void rejectsMalformedJson() throws Exception {
        postPurchase("{\"userId\": ")
                .andExpect(status().isBadRequest());

        verifyNoInteractions(paymentService);
    }
}
