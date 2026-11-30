
package com.yogii.gstsmartbill.repository;

import com.yogii.gstsmartbill.entity.Invoice;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface InvoiceRepository
        extends JpaRepository<Invoice, Long> {

    // 1. Get all invoices of a tenant
    List<Invoice> findByTenant_Id(Long tenantId);

    // 2. Get invoice history - latest invoice first
    List<Invoice> findByTenant_IdOrderByInvoiceDateDescIdDesc(
            Long tenantId
    );

    // 3. Get invoice by ID and tenant ID
    Optional<Invoice> findByIdAndTenant_Id(
            Long id,
            Long tenantId
    );

    // 4. Get latest invoice of a tenant
    Optional<Invoice> findTopByTenant_IdOrderByIdDesc(
            Long tenantId
    );

    // 5. Check duplicate invoice number
    boolean existsByInvoiceNumberAndTenant_Id(
            String invoiceNumber,
            Long tenantId
    );

    // 6. Get invoices between two dates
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
