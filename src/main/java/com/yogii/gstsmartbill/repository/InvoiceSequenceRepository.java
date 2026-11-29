package com.yogii.gstsmartbill.repository;

import com.yogii.gstsmartbill.entity.InvoiceSequence;

import jakarta.persistence.LockModeType;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface InvoiceSequenceRepository
        extends JpaRepository<InvoiceSequence, Long> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
        SELECT s FROM InvoiceSequence s
        WHERE s.tenant.id = :tenantId
        AND s.financialYear = :financialYear
    """)
    Optional<InvoiceSequence> findByTenantAndFinancialYearForUpdate(
            @Param("tenantId") Long tenantId,
            @Param("financialYear") String financialYear
    );
}