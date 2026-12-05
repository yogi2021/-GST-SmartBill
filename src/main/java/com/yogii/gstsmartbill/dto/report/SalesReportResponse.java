
package com.yogii.gstsmartbill.dto.report;

import java.math.BigDecimal;
import java.time.LocalDate;

public class SalesReportResponse {

    private LocalDate startDate;
    private LocalDate endDate;

    private long totalInvoices;

    private BigDecimal totalTaxableAmount;
    private BigDecimal totalGst;
    private BigDecimal totalSales;
    private BigDecimal averageInvoiceValue;

    public SalesReportResponse() {
    }

    public SalesReportResponse(
            LocalDate startDate,
            LocalDate endDate,
            long totalInvoices,
            BigDecimal totalTaxableAmount,
            BigDecimal totalGst,
            BigDecimal totalSales,
            BigDecimal averageInvoiceValue) {

        this.startDate = startDate;
        this.endDate = endDate;
        this.totalInvoices = totalInvoices;
        this.totalTaxableAmount = totalTaxableAmount;
        this.totalGst = totalGst;
        this.totalSales = totalSales;
        this.averageInvoiceValue = averageInvoiceValue;
    }

    public LocalDate getStartDate() {
        return startDate;
    }

    public void setStartDate(LocalDate startDate) {
        this.startDate = startDate;
    }

    public LocalDate getEndDate() {
        return endDate;
    }

    public void setEndDate(LocalDate endDate) {
        this.endDate = endDate;
    }

    public long getTotalInvoices() {
        return totalInvoices;
    }

    public void setTotalInvoices(long totalInvoices) {
        this.totalInvoices = totalInvoices;
    }

    public BigDecimal getTotalTaxableAmount() {
        return totalTaxableAmount;
    }

    public void setTotalTaxableAmount(BigDecimal totalTaxableAmount) {
        this.totalTaxableAmount = totalTaxableAmount;
    }

    public BigDecimal getTotalGst() {
        return totalGst;
    }

    public void setTotalGst(BigDecimal totalGst) {
        this.totalGst = totalGst;
    }

    public BigDecimal getTotalSales() {
        return totalSales;
    }

    public void setTotalSales(BigDecimal totalSales) {
        this.totalSales = totalSales;
    }

    public BigDecimal getAverageInvoiceValue() {
        return averageInvoiceValue;
    }

    public void setAverageInvoiceValue(BigDecimal averageInvoiceValue) {
        this.averageInvoiceValue = averageInvoiceValue;
    }
}
