package com.yogii.gstsmartbill.repository;

import com.yogii.gstsmartbill.entity.Invoice;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.time.LocalDate;

public interface InvoiceRepository extends JpaRepository<Invoice, Long> {

    List<Invoice> findByTenant_Id(Long tenantId);

    Optional<Invoice> findByIdAndTenant_Id(Long id, Long tenantId);

    Optional<Invoice> findTopByTenant_IdOrderByIdDesc(Long tenantId);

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

}