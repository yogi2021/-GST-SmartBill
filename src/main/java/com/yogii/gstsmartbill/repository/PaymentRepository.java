
package com.yogii.gstsmartbill.repository;

import com.yogii.gstsmartbill.entity.Payment;
import org.springframework.data.jpa.repository.JpaRepository;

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
}
