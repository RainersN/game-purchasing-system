package com.example.paymentservice.controller;

import com.example.paymentservice.dto.PurchaseRequest;
import com.example.paymentservice.dto.PurchaseResponse;
import com.example.paymentservice.event.PaymentCompletedEvent;
import com.example.paymentservice.service.PaymentService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class PurchaseController {

    private final PaymentService paymentService;

    public PurchaseController(PaymentService paymentService) {
        this.paymentService = paymentService;
    }

    @PostMapping("/purchases")
    public PurchaseResponse purchase(@Valid @RequestBody PurchaseRequest request) {
        PaymentCompletedEvent event = paymentService.pay(request.userId(), request.gameId(), request.simulateFailure());
        return new PurchaseResponse(event.purchaseId());
    }
}
