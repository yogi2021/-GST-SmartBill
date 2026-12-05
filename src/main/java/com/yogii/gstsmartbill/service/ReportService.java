
package com.yogii.gstsmartbill.service;

import com.yogii.gstsmartbill.dto.report.SalesReportResponse;
import com.yogii.gstsmartbill.entity.InvoiceStatus;
import com.yogii.gstsmartbill.repository.InvoiceRepository;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;

import com.yogii.gstsmartbill.dto.report.GstReportResponse;
import java.math.BigDecimal;

@Service
public class ReportService {

    private final InvoiceRepository invoiceRepository;
    private final CurrentUserService currentUserService;

    public ReportService(
            InvoiceRepository invoiceRepository,
            CurrentUserService currentUserService) {

        this.invoiceRepository = invoiceRepository;
        this.currentUserService = currentUserService;
    }


    @Transactional(readOnly = true)
    public GstReportResponse getGstReport(
            LocalDate startDate,
            LocalDate endDate) {

        if (startDate == null || endDate == null) {
            throw new IllegalArgumentException(
                    "Start date and end date are required"
            );
        }

        if (startDate.isAfter(endDate)) {
            throw new IllegalArgumentException(
                    "Start date cannot be after end date"
            );
        }

        Long tenantId = currentUserService.getCurrentTenantId();

        InvoiceStatus status = InvoiceStatus.ISSUED;

        long totalInvoices =
                invoiceRepository.countSalesReportInvoices(
                        tenantId, status, startDate, endDate
                );

        BigDecimal taxableAmount =
                invoiceRepository.getSalesReportTaxableAmount(
                        tenantId, status, startDate, endDate
                );

        BigDecimal cgst =
                invoiceRepository.getMonthlyCgst(
                        tenantId, status, startDate, endDate
                );

        BigDecimal sgst =
                invoiceRepository.getMonthlySgst(
                        tenantId, status, startDate, endDate
                );

        BigDecimal igst =
                invoiceRepository.getMonthlyIgst(
                        tenantId, status, startDate, endDate
                );

        BigDecimal totalGst =
                invoiceRepository.getMonthlyTotalGst(
                        tenantId, status, startDate, endDate
                );

        BigDecimal totalSales =
                invoiceRepository.getSalesReportTotalSales(
                        tenantId, status, startDate, endDate
                );

        return new GstReportResponse(
                startDate,
                endDate,
                totalInvoices,
                taxableAmount,
                cgst,
                sgst,
                igst,
                totalGst,
                totalSales
        );
    }


    @Transactional(readOnly = true)
    public SalesReportResponse getSalesReport(
            LocalDate startDate,
            LocalDate endDate) {

        // Validate date range
        if (startDate == null || endDate == null) {
            throw new IllegalArgumentException(
                    "Start date and end date are required"
            );
        }

        if (startDate.isAfter(endDate)) {
            throw new IllegalArgumentException(
                    "Start date cannot be after end date"
            );
        }

        // Get logged-in user's tenant ID
        Long tenantId = currentUserService.getCurrentTenantId();

        // Only issued invoices are included
        InvoiceStatus status = InvoiceStatus.ISSUED;

        // Fetch report data
        long totalInvoices =
                invoiceRepository.countSalesReportInvoices(
                        tenantId, status, startDate, endDate
                );

        BigDecimal taxableAmount =
                invoiceRepository.getSalesReportTaxableAmount(
                        tenantId, status, startDate, endDate
                );

        BigDecimal totalGst =
                invoiceRepository.getSalesReportTotalGst(
                        tenantId, status, startDate, endDate
                );

        BigDecimal totalSales =
                invoiceRepository.getSalesReportTotalSales(
                        tenantId, status, startDate, endDate
                );

        // Calculate average invoice value
        BigDecimal averageInvoiceValue = BigDecimal.ZERO;

        if (totalInvoices > 0) {
            averageInvoiceValue = totalSales.divide(
                    BigDecimal.valueOf(totalInvoices),
                    2,
                    RoundingMode.HALF_UP
            );
        }

        // Return response DTO
        return new SalesReportResponse(
                startDate,
                endDate,
                totalInvoices,
                taxableAmount,
                totalGst,
                totalSales,
                averageInvoiceValue
        );



    }
}
