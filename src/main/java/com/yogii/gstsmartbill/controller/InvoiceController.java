
package com.yogii.gstsmartbill.controller;

import com.yogii.gstsmartbill.dto.InvoiceRequest;
import com.yogii.gstsmartbill.dto.InvoiceResponse;
import com.yogii.gstsmartbill.service.InvoiceService;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.security.access.prepost.PreAuthorize;
import jakarta.validation.Valid;
import com.yogii.gstsmartbill.dto.CancellationRequest;

@RestController
@RequestMapping("/api/invoices")
public class InvoiceController {

    private final InvoiceService invoiceService;

    public InvoiceController(InvoiceService invoiceService) {
        this.invoiceService = invoiceService;
    }

    // CREATE INVOICE
    @PostMapping
    @PreAuthorize("hasAnyRole('OWNER', 'MANAGER', 'BILLING_STAFF')")
    public ResponseEntity<InvoiceResponse> createInvoice(
            @Valid @RequestBody InvoiceRequest request) {

        InvoiceResponse response =
                invoiceService.createInvoice(request);

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(response);
    }

    // GET ALL INVOICES
    @GetMapping
    @PreAuthorize("hasAnyRole('OWNER', 'MANAGER', 'BILLING_STAFF')")
    public ResponseEntity<List<InvoiceResponse>> getAllInvoices() {

        return ResponseEntity.ok(
                invoiceService.getAllInvoices());
    }

    // GET INVOICE BY ID
    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('OWNER', 'MANAGER', 'BILLING_STAFF')")
    public ResponseEntity<InvoiceResponse> getInvoiceById(
            @PathVariable Long id) {

        return ResponseEntity.ok(
                invoiceService.getInvoiceById(id));


        @PatchMapping("/{id}/cancel")
        @PreAuthorize("hasAnyRole('OWNER', 'MANAGER')")
        public ResponseEntity<ApiResponse<InvoiceResponse>> cancelInvoice(
                @PathVariable Long id,
                @Valid @RequestBody CancellationRequest request) {

            InvoiceResponse response =
                    invoiceService.cancelInvoice(id, request);

            return ResponseEntity.ok(
                    new ApiResponse<>(
                            true,
                            "Invoice cancelled and stock restored successfully",
                            response
                    )
            );
        }


    }
}
