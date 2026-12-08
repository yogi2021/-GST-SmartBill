
package com.yogii.gstsmartbill.dto.report;

import java.math.BigDecimal;
import java.time.LocalDate;

public class PaymentReportResponse {

    private LocalDate startDate;
    private LocalDate endDate;

    private long totalPayments;

    private BigDecimal totalCollected;

    private BigDecimal cashCollection;
    private BigDecimal upiCollection;
    private BigDecimal cardCollection;
    private BigDecimal bankTransferCollection;
    private BigDecimal otherCollection;

    // Parameterized Constructor
    public PaymentReportResponse(
            LocalDate startDate,
            LocalDate endDate,
            long totalPayments,
            BigDecimal totalCollected,
            BigDecimal cashCollection,
            BigDecimal upiCollection,
            BigDecimal cardCollection,
            BigDecimal bankTransferCollection,
            BigDecimal otherCollection) {

        this.startDate = startDate;
        this.endDate = endDate;
        this.totalPayments = totalPayments;
        this.totalCollected = totalCollected;
        this.cashCollection = cashCollection;
        this.upiCollection = upiCollection;
        this.cardCollection = cardCollection;
        this.bankTransferCollection = bankTransferCollection;
        this.otherCollection = otherCollection;
    }

    // Getters and Setters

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

    public long getTotalPayments() {
        return totalPayments;
    }

    public void setTotalPayments(long totalPayments) {
        this.totalPayments = totalPayments;
    }

    public BigDecimal getTotalCollected() {
        return totalCollected;
    }

    public void setTotalCollected(BigDecimal totalCollected) {
        this.totalCollected = totalCollected;
    }

    public BigDecimal getCashCollection() {
        return cashCollection;
    }

    public void setCashCollection(BigDecimal cashCollection) {
        this.cashCollection = cashCollection;
    }

    public BigDecimal getUpiCollection() {
        return upiCollection;
    }

    public void setUpiCollection(BigDecimal upiCollection) {
        this.upiCollection = upiCollection;
    }

    public BigDecimal getCardCollection() {
        return cardCollection;
    }

    public void setCardCollection(BigDecimal cardCollection) {
        this.cardCollection = cardCollection;
    }

    public BigDecimal getBankTransferCollection() {
        return bankTransferCollection;
    }

    public void setBankTransferCollection(BigDecimal bankTransferCollection) {
        this.bankTransferCollection = bankTransferCollection;
    }

    public BigDecimal getOtherCollection() {
        return otherCollection;
    }

    public void setOtherCollection(BigDecimal otherCollection) {
        this.otherCollection = otherCollection;
    }
}
