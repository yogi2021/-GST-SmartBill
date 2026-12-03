
package com.yogii.gstsmartbill.controller;

import com.yogii.gstsmartbill.dto.ApiResponse;
import com.yogii.gstsmartbill.dto.PaymentRequest;
import com.yogii.gstsmartbill.dto.PaymentResponse;
import com.yogii.gstsmartbill.service.PaymentService;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/payments")
public class PaymentController {

    private final PaymentService paymentService;

    public PaymentController(PaymentService paymentService) {
        this.paymentService = paymentService;
    }

    // 1. ADD PAYMENT TO INVOICE
    @PostMapping("/invoices/{invoiceId}")
    @PreAuthorize("hasAnyRole('OWNER', 'MANAGER', 'BILLING_STAFF')")
    public ResponseEntity<ApiResponse<PaymentResponse>> addPayment(
            @PathVariable Long invoiceId,
            @Valid @RequestBody PaymentRequest request) {

        PaymentResponse response =
                paymentService.addPayment(invoiceId, request);

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(
                        new ApiResponse<>(
                                true,
                                "Payment recorded successfully",
                                response
                        )
                );
    }

    // 2. GET PAYMENTS FOR SPECIFIC INVOICE
    @GetMapping("/invoices/{invoiceId}")
    @PreAuthorize("hasAnyRole('OWNER', 'MANAGER', 'BILLING_STAFF')")
    public ResponseEntity<List<PaymentResponse>> getPaymentsByInvoice(
            @PathVariable Long invoiceId) {

        return ResponseEntity.ok(
                paymentService.getPaymentsByInvoice(invoiceId)
        );
    }

    // 3. GET ALL PAYMENTS FOR LOGGED-IN TENANT
    @GetMapping
    @PreAuthorize("hasAnyRole('OWNER', 'MANAGER', 'BILLING_STAFF')")
    public ResponseEntity<List<PaymentResponse>> getAllPayments() {

        return ResponseEntity.ok(
                paymentService.getAllPayments()
        );
    }
}
