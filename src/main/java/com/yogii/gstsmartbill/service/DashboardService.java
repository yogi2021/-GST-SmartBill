
package com.yogii.gstsmartbill.service;

import com.yogii.gstsmartbill.dto.DashboardSummaryResponse;
import com.yogii.gstsmartbill.entity.InvoiceStatus;
import com.yogii.gstsmartbill.entity.PaymentStatus;
import com.yogii.gstsmartbill.repository.InvoiceRepository;
import com.yogii.gstsmartbill.repository.ProductRepository;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;

@Service
public class DashboardService {

    private final InvoiceRepository invoiceRepository;
    private final ProductRepository productRepository;
    private final CurrentUserService currentUserService;

    public DashboardService(
            InvoiceRepository invoiceRepository,
            ProductRepository productRepository,
            CurrentUserService currentUserService) {

        this.invoiceRepository = invoiceRepository;
        this.productRepository = productRepository;
        this.currentUserService = currentUserService;
    }

    @Transactional(readOnly = true)
    public DashboardSummaryResponse getDashboardSummary() {

        // Get logged-in user's tenant ID
        Long tenantId = currentUserService.getCurrentTenantId();

        // Current date
        LocalDate today = LocalDate.now();

        // Current month start and end dates
        LocalDate startDate = today.withDayOfMonth(1);
        LocalDate endDate = today.withDayOfMonth(
                today.lengthOfMonth()
        );

        // Only issued invoices are included
        InvoiceStatus invoiceStatus = InvoiceStatus.ISSUED;

        // Today's sales
        BigDecimal todaySales =
                invoiceRepository.getTodaySales(
                        tenantId,
                        invoiceStatus,
                        today
                );

        // Current month's sales
        BigDecimal monthlySales =
                invoiceRepository.getMonthlySales(
                        tenantId,
                        invoiceStatus,
                        startDate,
                        endDate
                );

        // Total issued invoices
        Long totalInvoices =
                invoiceRepository.countByTenant_IdAndInvoiceStatus(
                        tenantId,
                        invoiceStatus
                );

        // Low stock products count
        Long lowStockProducts =
                productRepository.countLowStockProducts(tenantId);

        // Pending payments
        BigDecimal pendingPayments =
                invoiceRepository.getPendingPayments(
                        tenantId,
                        invoiceStatus,
                        PaymentStatus.PAID
                );

        // Monthly GST summary
        BigDecimal cgst =
                invoiceRepository.getMonthlyCgst(
                        tenantId,
                        invoiceStatus,
                        startDate,
                        endDate
                );

        BigDecimal sgst =
                invoiceRepository.getMonthlySgst(
                        tenantId,
                        invoiceStatus,
                        startDate,
                        endDate
                );

        BigDecimal igst =
                invoiceRepository.getMonthlyIgst(
                        tenantId,
                        invoiceStatus,
                        startDate,
                        endDate
                );

        BigDecimal totalGst =
                invoiceRepository.getMonthlyTotalGst(
                        tenantId,
                        invoiceStatus,
                        startDate,
                        endDate
                );

        // Prepare dashboard response
        return new DashboardSummaryResponse(
                todaySales,
                monthlySales,
                totalInvoices,
                lowStockProducts,
                pendingPayments,
                cgst,
                sgst,
                igst,
                totalGst
        );
    }
}
