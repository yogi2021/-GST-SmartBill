
package com.yogii.gstsmartbill.repository;

import com.yogii.gstsmartbill.entity.Payment;
import com.yogii.gstsmartbill.entity.PaymentMethod;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

public interface PaymentRepository
        extends JpaRepository<Payment, Long> {

    List<Payment> findByInvoice_IdAndTenant_IdOrderByPaymentDateDesc(
            Long invoiceId,
            Long tenantId
    );

    List<Payment> findByTenant_IdOrderByPaymentDateDesc(
            Long tenantId
    );

    // Count payments within date range
    @Query("""
        SELECT COUNT(p)
        FROM Payment p
        WHERE p.tenant.id = :tenantId
        AND p.paymentDate >= :startDate
        AND p.paymentDate < :endDate
    """)
    long countPaymentsByDateRange(
            @Param("tenantId") Long tenantId,
            @Param("startDate") LocalDateTime startDate,
            @Param("endDate") LocalDateTime endDate
    );

    // Total collected amount
    @Query("""
        SELECT COALESCE(SUM(p.amount), 0)
        FROM Payment p
        WHERE p.tenant.id = :tenantId
        AND p.paymentDate >= :startDate
        AND p.paymentDate < :endDate
    """)
    BigDecimal getTotalCollected(
            @Param("tenantId") Long tenantId,
            @Param("startDate") LocalDateTime startDate,
            @Param("endDate") LocalDateTime endDate
    );

    // Collection by payment method
    @Query("""
        SELECT COALESCE(SUM(p.amount), 0)
        FROM Payment p
        WHERE p.tenant.id = :tenantId
        AND p.paymentMethod = :paymentMethod
        AND p.paymentDate >= :startDate
        AND p.paymentDate < :endDate
    """)
    BigDecimal getCollectionByPaymentMethod(
            @Param("tenantId") Long tenantId,
            @Param("paymentMethod") PaymentMethod paymentMethod,
            @Param("startDate") LocalDateTime startDate,
            @Param("endDate") LocalDateTime endDate
    );
}
