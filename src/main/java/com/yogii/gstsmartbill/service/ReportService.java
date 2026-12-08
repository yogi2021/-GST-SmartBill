
package com.yogii.gstsmartbill.service;

import com.yogii.gstsmartbill.dto.report.SalesReportResponse;
import com.yogii.gstsmartbill.dto.report.GstReportResponse;

import com.yogii.gstsmartbill.entity.InvoiceStatus;
import com.yogii.gstsmartbill.entity.PaymentMethod;

import com.yogii.gstsmartbill.repository.InvoiceRepository;
import com.yogii.gstsmartbill.repository.PaymentRepository;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.yogii.gstsmartbill.dto.report.PaymentReportResponse;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;

@Service
public class ReportService {

    private final InvoiceRepository invoiceRepository;
    private final PaymentRepository paymentRepository;
    private final CurrentUserService currentUserService;

    public ReportService(
            InvoiceRepository invoiceRepository,
            PaymentRepository paymentRepository,
            CurrentUserService currentUserService) {

        this.invoiceRepository = invoiceRepository;
        this.paymentRepository = paymentRepository;
        this.currentUserService = currentUserService;
    }

    // GST REPORT
    @Transactional(readOnly = true)
    public GstReportResponse getGstReport(
            LocalDate startDate,
            LocalDate endDate) {

        validateDateRange(startDate, endDate);

        Long tenantId = currentUserService.getCurrentTenantId();

        InvoiceStatus status = InvoiceStatus.ISSUED;

        long totalInvoices =
                invoiceRepository.countSalesReportInvoices(
                        tenantId, status, startDate, endDate);

        BigDecimal taxableAmount =
                invoiceRepository.getSalesReportTaxableAmount(
                        tenantId, status, startDate, endDate);

        BigDecimal cgst =
                invoiceRepository.getMonthlyCgst(
                        tenantId, status, startDate, endDate);

        BigDecimal sgst =
                invoiceRepository.getMonthlySgst(
                        tenantId, status, startDate, endDate);

        BigDecimal igst =
                invoiceRepository.getMonthlyIgst(
                        tenantId, status, startDate, endDate);

        BigDecimal totalGst =
                invoiceRepository.getMonthlyTotalGst(
                        tenantId, status, startDate, endDate);

        BigDecimal totalSales =
                invoiceRepository.getSalesReportTotalSales(
                        tenantId, status, startDate, endDate);

        return new GstReportResponse(
                startDate, endDate, totalInvoices,
                taxableAmount, cgst, sgst, igst,
                totalGst, totalSales);
    }

    // SALES REPORT
    @Transactional(readOnly = true)
    public SalesReportResponse getSalesReport(
            LocalDate startDate,
            LocalDate endDate) {

        validateDateRange(startDate, endDate);

        Long tenantId = currentUserService.getCurrentTenantId();

        InvoiceStatus status = InvoiceStatus.ISSUED;

        long totalInvoices =
                invoiceRepository.countSalesReportInvoices(
                        tenantId, status, startDate, endDate);

        BigDecimal taxableAmount =
                invoiceRepository.getSalesReportTaxableAmount(
                        tenantId, status, startDate, endDate);

        BigDecimal totalGst =
                invoiceRepository.getSalesReportTotalGst(
                        tenantId, status, startDate, endDate);

        BigDecimal totalSales =
                invoiceRepository.getSalesReportTotalSales(
                        tenantId, status, startDate, endDate);

        BigDecimal averageInvoiceValue = BigDecimal.ZERO;

        if (totalInvoices > 0) {
            averageInvoiceValue = totalSales.divide(
                    BigDecimal.valueOf(totalInvoices),
                    2,
                    RoundingMode.HALF_UP);
        }

        return new SalesReportResponse(
                startDate, endDate, totalInvoices,
                taxableAmount, totalGst, totalSales,
                averageInvoiceValue);
    }

    // PAYMENT REPORT
    @Transactional(readOnly = true)
    public PaymentReportResponse getPaymentReport(
            LocalDate startDate,
            LocalDate endDate) {

        validateDateRange(startDate, endDate);

        Long tenantId = currentUserService.getCurrentTenantId();

        long totalPayments =
                paymentRepository.countPaymentsByDateRange(
                        tenantId, startDate, endDate);

        BigDecimal totalCollected =
                paymentRepository.getTotalCollected(
                        tenantId, startDate, endDate);

        BigDecimal cash =
                getCollection(tenantId, PaymentMethod.CASH,
                        startDate, endDate);

        BigDecimal upi =
                getCollection(tenantId, PaymentMethod.UPI,
                        startDate, endDate);

        BigDecimal card =
                getCollection(tenantId, PaymentMethod.CARD,
                        startDate, endDate);

        BigDecimal bankTransfer =
                getCollection(tenantId, PaymentMethod.BANK_TRANSFER,
                        startDate, endDate);

        BigDecimal other =
                getCollection(tenantId, PaymentMethod.OTHER,
                        startDate, endDate);

        return new PaymentReportResponse(
                startDate,
                endDate,
                totalPayments,
                totalCollected,
                cash,
                upi,
                card,
                bankTransfer,
                other
        );
    }

    private BigDecimal getCollection(
            Long tenantId,
            PaymentMethod method,
            LocalDate startDate,
            LocalDate endDate) {

        return paymentRepository.getCollectionByPaymentMethod(
                tenantId, method, startDate, endDate);
    }

    private void validateDateRange(
            LocalDate startDate,
            LocalDate endDate) {

        if (startDate == null || endDate == null) {
            throw new IllegalArgumentException(
                    "Start date and end date are required");
        }

        if (startDate.isAfter(endDate)) {
            throw new IllegalArgumentException(
                    "Start date cannot be after end date");
        }
    }
}
