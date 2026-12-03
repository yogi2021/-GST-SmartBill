
package com.yogii.gstsmartbill.service;

import com.yogii.gstsmartbill.dto.PaymentRequest;
import com.yogii.gstsmartbill.dto.PaymentResponse;
import com.yogii.gstsmartbill.entity.*;
import com.yogii.gstsmartbill.exception.ResourceNotFoundException;
import com.yogii.gstsmartbill.repository.*;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;

@Service
public class PaymentService {

    private final PaymentRepository paymentRepository;
    private final InvoiceRepository invoiceRepository;
    private final CurrentUserService currentUserService;

    public PaymentService(
            PaymentRepository paymentRepository,
            InvoiceRepository invoiceRepository,
            CurrentUserService currentUserService) {

        this.paymentRepository = paymentRepository;
        this.invoiceRepository = invoiceRepository;
        this.currentUserService = currentUserService;
    }

    // 1. ADD PAYMENT
    @Transactional
    public PaymentResponse addPayment(
            Long invoiceId,
            PaymentRequest request) {

        Long tenantId =
                currentUserService.getCurrentTenantId();

        // Find invoice with row-level lock
        Invoice invoice = invoiceRepository
                .findByIdAndTenant_IdForUpdate(
                        invoiceId, tenantId)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Invoice not found"));

        // Check invoice status
        if (invoice.getInvoiceStatus() == InvoiceStatus.CANCELLED) {
            throw new IllegalArgumentException(
                    "Cannot add payment to cancelled invoice");
        }

        // Validate amount
        BigDecimal amount = request.getAmount();

        if (amount == null ||
                amount.compareTo(BigDecimal.ZERO) <= 0) {

            throw new IllegalArgumentException(
                    "Payment amount must be greater than zero");
        }

        // Get previous payments
        List<Payment> existingPayments =
                paymentRepository
                        .findByInvoice_IdAndTenant_IdOrderByPaymentDateDesc(
                                invoiceId, tenantId);

        BigDecimal totalPaid = existingPayments.stream()
                .map(Payment::getAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        // Calculate remaining amount
        BigDecimal remainingAmount =
                invoice.getGrandTotal().subtract(totalPaid);

        // Prevent overpayment
        if (amount.compareTo(remainingAmount) > 0) {
            throw new IllegalArgumentException(
                    "Payment exceeds remaining invoice amount. "
                            + "Remaining amount: " + remainingAmount);
        }

        // Create payment
        Payment payment = new Payment();

        payment.setTenant(invoice.getTenant());
        payment.setInvoice(invoice);
        payment.setAmount(amount);
        payment.setPaymentMethod(request.getPaymentMethod());
        payment.setTransactionReference(
                request.getTransactionReference());
        payment.setNotes(request.getNotes());

        // Save payment
        Payment savedPayment =
                paymentRepository.saveAndFlush(payment);

        // Calculate total received
        BigDecimal updatedTotalPaid =
                totalPaid.add(amount);

        // Update invoice payment status
        if (updatedTotalPaid.compareTo(
                invoice.getGrandTotal()) == 0) {

            invoice.setPaymentStatus(PaymentStatus.PAID);

        } else {

            invoice.setPaymentStatus(PaymentStatus.PARTIAL);
        }

        invoiceRepository.save(invoice);

        return mapToResponse(savedPayment);
    }

    // 2. GET PAYMENT HISTORY FOR AN INVOICE
    @Transactional(readOnly = true)
    public List<PaymentResponse> getPaymentsByInvoice(
            Long invoiceId) {

        Long tenantId =
                currentUserService.getCurrentTenantId();

        // Verify invoice belongs to logged-in tenant
        invoiceRepository
                .findByIdAndTenant_Id(invoiceId, tenantId)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Invoice not found"));

        List<Payment> payments =
                paymentRepository
                        .findByInvoice_IdAndTenant_IdOrderByPaymentDateDesc(
                                invoiceId, tenantId);

        return payments.stream()
                .map(this::mapToResponse)
                .toList();
    }

    // 3. GET ALL TENANT PAYMENTS
    @Transactional(readOnly = true)
    public List<PaymentResponse> getAllPayments() {

        Long tenantId =
                currentUserService.getCurrentTenantId();

        List<Payment> payments =
                paymentRepository
                        .findByTenant_IdOrderByPaymentDateDesc(
                                tenantId);

        return payments.stream()
                .map(this::mapToResponse)
                .toList();
    }

    // 4. CONVERT ENTITY TO RESPONSE DTO
    private PaymentResponse mapToResponse(Payment payment) {

        PaymentResponse response = new PaymentResponse();

        response.setId(payment.getId());
        response.setInvoiceId(payment.getInvoice().getId());
        response.setAmount(payment.getAmount());
        response.setPaymentMethod(payment.getPaymentMethod());
        response.setTransactionReference(
                payment.getTransactionReference());
        response.setNotes(payment.getNotes());
        response.setPaymentDate(payment.getPaymentDate());

        return response;
    }
}
