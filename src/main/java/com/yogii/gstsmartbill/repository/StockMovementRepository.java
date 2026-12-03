
package com.yogii.gstsmartbill.repository;

import com.yogii.gstsmartbill.entity.StockMovement;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface StockMovementRepository
        extends JpaRepository<StockMovement, Long> {

    List<StockMovement> findByTenant_IdOrderByCreatedAtDesc(
            Long tenantId);

    List<StockMovement> findByProduct_IdAndTenant_IdOrderByCreatedAtDesc(
            Long productId,
            Long tenantId);

    List<StockMovement> findByInvoice_IdAndTenant_Id(
            Long invoiceId,
            Long tenantId);
}
