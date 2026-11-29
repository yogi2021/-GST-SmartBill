
package com.yogii.gstsmartbill.service;

import com.yogii.gstsmartbill.entity.InvoiceSequence;
import com.yogii.gstsmartbill.entity.Tenant;
import com.yogii.gstsmartbill.exception.ResourceNotFoundException;
import com.yogii.gstsmartbill.repository.InvoiceSequenceRepository;
import com.yogii.gstsmartbill.repository.TenantRepository;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.Year;
import java.time.Month;
import java.time.format.DateTimeFormatter;

@Service
public class InvoiceNumberService {

    private final InvoiceSequenceRepository sequenceRepository;
    private final TenantRepository tenantRepository;

    public InvoiceNumberService(
            InvoiceSequenceRepository sequenceRepository,
            TenantRepository tenantRepository) {

        this.sequenceRepository = sequenceRepository;
        this.tenantRepository = tenantRepository;
    }

    // 1. DETERMINE FINANCIAL YEAR
    public String getFinancialYear(LocalDate date) {

        int year = date.getYear();

        if (date.getMonthValue() < 4) {
            year--;
        }

        int nextYear = year + 1;

        return String.format(
                "%d-%02d",
                year,
                nextYear % 100
        );
    }

    // 2. GENERATE NEXT INVOICE NUMBER
    @Transactional
    public String generateInvoiceNumber(Long tenantId, LocalDate invoiceDate) {

        String financialYear = getFinancialYear(invoiceDate);

        InvoiceSequence sequence = sequenceRepository
                .findByTenantAndFinancialYearForUpdate(
                        tenantId, financialYear)
                .orElseGet(() -> createSequence(tenantId, financialYear));

        Long nextNumber = sequence.getLastNumber() + 1;

        sequence.setLastNumber(nextNumber);

        sequenceRepository.saveAndFlush(sequence);

        return String.format(
                "INV/%s/%04d",
                financialYear,
                nextNumber
        );
    }

    // 3. CREATE FIRST SEQUENCE FOR A FINANCIAL YEAR
    private InvoiceSequence createSequence(
            Long tenantId,
            String financialYear) {

        Tenant tenant = tenantRepository.findById(tenantId)
                .orElseThrow(() ->
                        new ResourceNotFoundException("Tenant not found"));

        InvoiceSequence sequence = new InvoiceSequence();

        sequence.setTenant(tenant);
        sequence.setFinancialYear(financialYear);
        sequence.setLastNumber(0L);

        return sequenceRepository.saveAndFlush(sequence);
    }
}
