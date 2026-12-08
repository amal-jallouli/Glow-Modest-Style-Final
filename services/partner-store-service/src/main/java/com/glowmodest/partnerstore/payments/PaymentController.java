package com.glowmodest.partnerstore.payments;

import org.springframework.web.bind.annotation.*;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/v1/partner-store/payments")
public class PaymentController {
    private final VirtualPaymentService payments;

    public PaymentController(VirtualPaymentService payments) {
        this.payments = payments;
    }

    @PostMapping("/initiate")
    public VirtualPaymentService.PaymentInitResponse initiate(
            @RequestBody VirtualPaymentService.CheckoutRequest request, @AuthenticationPrincipal Jwt jwt) {
        requireOwner(jwt, request == null ? null : request.userId());
        return payments.initiate(request);
    }

    @PostMapping("/{orderId}/simulate-success")
    public VirtualPaymentService.PaymentStatusResponse simulateSuccess(
            @PathVariable String orderId, @RequestParam String userId, @AuthenticationPrincipal Jwt jwt) {
        requireOwner(jwt, userId);
        return payments.simulatePayment(orderId, userId);
    }

    @GetMapping("/{orderId}/status")
    public VirtualPaymentService.PaymentStatusResponse status(
            @PathVariable String orderId, @RequestParam String userId, @AuthenticationPrincipal Jwt jwt) {
        requireOwner(jwt, userId);
        return payments.checkStatus(orderId, userId);
    }
    private void requireOwner(Jwt jwt, String userId) {
        if (jwt == null || !java.util.Objects.equals("profile-" + jwt.getClaim("uid"), userId))
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Ce paiement ne correspond pas à ton compte.");
    }
}
