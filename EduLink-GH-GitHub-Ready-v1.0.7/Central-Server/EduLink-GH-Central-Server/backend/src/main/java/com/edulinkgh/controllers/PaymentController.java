package com.edulinkgh.controllers;

import com.edulinkgh.services.PaymentService;

import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/payments")

public class PaymentController {

    private final PaymentService paymentService;

    public PaymentController(PaymentService paymentService) {
        this.paymentService = paymentService;
    }

    @GetMapping("/history")
    public ResponseEntity<?> getPaymentHistory(@AuthenticationPrincipal UserDetails ud) {
        return ResponseEntity.ok(paymentService.getPaymentHistory(ud.getUsername()));
    }

    @PostMapping("/session/{sessionId}")
    public ResponseEntity<?> payForSession(
        @PathVariable Long sessionId,
        @AuthenticationPrincipal UserDetails ud,
        @RequestBody(required = false) Map<String, String> body
    ) {
        try {
            String provider = body == null
                ? "Mobile Money"
                : body.getOrDefault("provider", "Mobile Money");
            String momoNumber = body == null
                ? ""
                : body.getOrDefault("momoNumber", "");

            return ResponseEntity.ok(
                paymentService.payForSession(
                    ud.getUsername(),
                    sessionId,
                    provider,
                    momoNumber
                )
            );
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest().body(
                Map.of("error", e.getMessage())
            );
        }
    }

    @PostMapping("/withdraw")
    public ResponseEntity<?> withdraw(
        @AuthenticationPrincipal UserDetails ud,
        @RequestBody Map<String, Object> body
    ) {
        try {
            Object amountValue = body.get("amount");
            if (!(amountValue instanceof Number number)) {
                throw new RuntimeException("Withdrawal amount is required.");
            }
            double amount = number.doubleValue();
            String momoNumber = String.valueOf(body.getOrDefault("momoNumber", ""));
            return ResponseEntity.ok(paymentService.requestWithdrawal(ud.getUsername(), amount, momoNumber));
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }
}
