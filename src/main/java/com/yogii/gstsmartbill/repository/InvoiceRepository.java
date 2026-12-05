
package com.yogii.gstsmartbill.repository;

import com.yogii.gstsmartbill.entity.Invoice;
import com.yogii.gstsmartbill.entity.InvoiceStatus;
import com.yogii.gstsmartbill.entity.Payment;
import com.yogii.gstsmartbill.entity.PaymentStatus;

import jakarta.persistence.LockModeType;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface InvoiceRepository extends JpaRepository<Invoice, Long> {

    // EXISTING QUERIES

    List<Invoice> findByTenant_Id(Long tenantId);

    List<Invoice> findByTenant_IdOrderByInvoiceDateDescIdDesc(
            Long tenantId
    );

    Optional<Invoice> findByIdAndTenant_Id(
            Long id,
            Long tenantId
    );

    Optional<Invoice> findTopByTenant_IdOrderByIdDesc(
            Long tenantId
    );

    boolean existsByInvoiceNumberAndTenant_Id(
            String invoiceNumber,
            Long tenantId
    );

    @Query("""
            SELECT i FROM Invoice i
            WHERE i.tenant.id = :tenantId
            AND i.invoiceDate >= :startDate
            AND i.invoiceDate <= :endDate
            ORDER BY i.id DESC
            """)
    List<Invoice> findInvoicesByFinancialYear(
            @Param("tenantId") Long tenantId,
            @Param("startDate") LocalDate startDate,
            @Param("endDate") LocalDate endDate
    );


    // DASHBOARD - TODAY'S SALES

    @Query("""
            SELECT COALESCE(SUM(i.grandTotal), 0)
            FROM Invoice i
            WHERE i.tenant.id = :tenantId
            AND i.invoiceStatus = :status
            AND i.invoiceDate = :today
            """)
    BigDecimal getTodaySales(
            @Param("tenantId") Long tenantId,
            @Param("status") InvoiceStatus status,
            @Param("today") LocalDate today
    );


    // DASHBOARD - MONTHLY SALES

    @Query("""
            SELECT COALESCE(SUM(i.grandTotal), 0)
            FROM Invoice i
            WHERE i.tenant.id = :tenantId
            AND i.invoiceStatus = :status
            AND i.invoiceDate BETWEEN :startDate AND :endDate
            """)
    BigDecimal getMonthlySales(
            @Param("tenantId") Long tenantId,
            @Param("status") InvoiceStatus status,
            @Param("startDate") LocalDate startDate,
            @Param("endDate") LocalDate endDate
    );


    // DASHBOARD - TOTAL INVOICES

    long countByTenant_IdAndInvoiceStatus(
            Long tenantId,
            InvoiceStatus status
    );


    // DASHBOARD - GST SUMMARY

    @Query("""
            SELECT COALESCE(SUM(i.cgstAmount), 0)
            FROM Invoice i
            WHERE i.tenant.id = :tenantId
            AND i.invoiceStatus = :status
            AND i.invoiceDate BETWEEN :startDate AND :endDate
            """)
    BigDecimal getMonthlyCgst(
            @Param("tenantId") Long tenantId,
            @Param("status") InvoiceStatus status,
            @Param("startDate") LocalDate startDate,
            @Param("endDate") LocalDate endDate
    );

    @Query("""
            SELECT COALESCE(SUM(i.sgstAmount), 0)
            FROM Invoice i
            WHERE i.tenant.id = :tenantId
            AND i.invoiceStatus = :status
            AND i.invoiceDate BETWEEN :startDate AND :endDate
            """)
    BigDecimal getMonthlySgst(
            @Param("tenantId") Long tenantId,
            @Param("status") InvoiceStatus status,
            @Param("startDate") LocalDate startDate,
            @Param("endDate") LocalDate endDate
    );

    @Query("""
            SELECT COALESCE(SUM(i.igstAmount), 0)
            FROM Invoice i
            WHERE i.tenant.id = :tenantId
            AND i.invoiceStatus = :status
            AND i.invoiceDate BETWEEN :startDate AND :endDate
            """)
    BigDecimal getMonthlyIgst(
            @Param("tenantId") Long tenantId,
            @Param("status") InvoiceStatus status,
            @Param("startDate") LocalDate startDate,
            @Param("endDate") LocalDate endDate
    );

    @Query("""
            SELECT COALESCE(SUM(i.totalGst), 0)
            FROM Invoice i
            WHERE i.tenant.id = :tenantId
            AND i.invoiceStatus = :status
            AND i.invoiceDate BETWEEN :startDate AND :endDate
            """)
    BigDecimal getMonthlyTotalGst(
            @Param("tenantId") Long tenantId,
            @Param("status") InvoiceStatus status,
            @Param("startDate") LocalDate startDate,
            @Param("endDate") LocalDate endDate
    );


    // DASHBOARD - PENDING PAYMENTS

    @Query("""
            SELECT COALESCE(
                SUM(
                    i.grandTotal - COALESCE(
                        (
                            SELECT SUM(p.amount)
                            FROM Payment p
                            WHERE p.invoice.id = i.id
                            AND p.tenant.id = :tenantId
                        ),
                        0
                    )
                ),
                0
            )
            FROM Invoice i
            WHERE i.tenant.id = :tenantId
            AND i.invoiceStatus = :invoiceStatus
            AND i.paymentStatus <> :paidStatus
            """)
    BigDecimal getPendingPayments(
            @Param("tenantId") Long tenantId,
            @Param("invoiceStatus") InvoiceStatus invoiceStatus,
            @Param("paidStatus") PaymentStatus paidStatus
    );


    // SALES REPORT - TOTAL INVOICES

    @Query("""
            SELECT COUNT(i)
            FROM Invoice i
            WHERE i.tenant.id = :tenantId
            AND i.invoiceStatus = :status
            AND i.invoiceDate BETWEEN :startDate AND :endDate
            """)
    long countSalesReportInvoices(
            @Param("tenantId") Long tenantId,
            @Param("status") InvoiceStatus status,
            @Param("startDate") LocalDate startDate,
            @Param("endDate") LocalDate endDate
    );


    // SALES REPORT - TOTAL TAXABLE AMOUNT

    @Query("""
            SELECT COALESCE(SUM(i.taxableAmount), 0)
            FROM Invoice i
            WHERE i.tenant.id = :tenantId
            AND i.invoiceStatus = :status
            AND i.invoiceDate BETWEEN :startDate AND :endDate
            """)
    BigDecimal getSalesReportTaxableAmount(
            @Param("tenantId") Long tenantId,
            @Param("status") InvoiceStatus status,
            @Param("startDate") LocalDate startDate,
            @Param("endDate") LocalDate endDate
    );


    // SALES REPORT - TOTAL GST

    @Query("""
            SELECT COALESCE(SUM(i.totalGst), 0)
            FROM Invoice i
            WHERE i.tenant.id = :tenantId
            AND i.invoiceStatus = :status
            AND i.invoiceDate BETWEEN :startDate AND :endDate
            """)
    BigDecimal getSalesReportTotalGst(
            @Param("tenantId") Long tenantId,
            @Param("status") InvoiceStatus status,
            @Param("startDate") LocalDate startDate,
            @Param("endDate") LocalDate endDate
    );


    // SALES REPORT - TOTAL SALES

    @Query("""
            SELECT COALESCE(SUM(i.grandTotal), 0)
            FROM Invoice i
            WHERE i.tenant.id = :tenantId
            AND i.invoiceStatus = :status
            AND i.invoiceDate BETWEEN :startDate AND :endDate
            """)
    BigDecimal getSalesReportTotalSales(
            @Param("tenantId") Long tenantId,
            @Param("status") InvoiceStatus status,
            @Param("startDate") LocalDate startDate,
            @Param("endDate") LocalDate endDate
    );


    // FIND INVOICE WITH LOCK

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            SELECT i FROM Invoice i
            WHERE i.id = :invoiceId
            AND i.tenant.id = :tenantId
            """)
    Optional<Invoice> findByIdAndTenant_IdForUpdate(
            @Param("invoiceId") Long invoiceId,
            @Param("tenantId") Long tenantId
    );

}
