
package com.yogii.gstsmartbill.repository;

import com.yogii.gstsmartbill.entity.Payment;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.time.LocalDate;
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

    @Query("""
        SELECT COUNT(p)
        FROM Payment p
        WHERE p.tenant.id = :tenantId
        AND p.paymentDate BETWEEN :startDate AND :endDate
    """)
    long countPaymentsByDateRange(
            @Param("tenantId") Long tenantId,
            @Param("startDate") LocalDate startDate,
            @Param("endDate") LocalDate endDate
    );

    @Query("""
        SELECT COALESCE(SUM(p.amount), 0)
        FROM Payment p
        WHERE p.tenant.id = :tenantId
        AND p.paymentDate BETWEEN :startDate AND :endDate
    """)
    BigDecimal getTotalCollected(
            @Param("tenantId") Long tenantId,
            @Param("startDate") LocalDate startDate,
            @Param("endDate") LocalDate endDate
    );

    @Query("""
        SELECT COALESCE(SUM(p.amount), 0)
        FROM Payment p
        WHERE p.tenant.id = :tenantId
        AND p.paymentMethod = :paymentMethod
        AND p.paymentDate BETWEEN :startDate AND :endDate
    """)
    BigDecimal getCollectionByPaymentMethod(
            @Param("tenantId") Long tenantId,
            @Param("paymentMethod") com.yogii.gstsmartbill.entity.PaymentMethod paymentMethod,
            @Param("startDate") LocalDate startDate,
            @Param("endDate") LocalDate endDate
    );
}
