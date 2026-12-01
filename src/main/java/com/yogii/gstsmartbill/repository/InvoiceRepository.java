
package com.yogii.gstsmartbill.repository;

import com.yogii.gstsmartbill.entity.Invoice;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface InvoiceRepository
        extends JpaRepository<Invoice, Long> {

    List<Invoice> findByTenant_Id(Long tenantId);

    List<Invoice> findByTenant_IdOrderByInvoiceDateDescIdDesc(
            Long tenantId);

    Optional<Invoice> findByIdAndTenant_Id(
            Long id,
            Long tenantId);

    Optional<Invoice> findTopByTenant_IdOrderByIdDesc(
            Long tenantId);

    boolean existsByInvoiceNumberAndTenant_Id(
            String invoiceNumber,
            Long tenantId);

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
            @Param("endDate") LocalDate endDate);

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
