
package com.yogii.gstsmartbill.repository;

import com.yogii.gstsmartbill.entity.Product;

import jakarta.persistence.LockModeType;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface ProductRepository extends JpaRepository<Product, Long> {

    List<Product> findByTenant_Id(Long tenantId);

    List<Product> findByTenant_IdAndActiveTrue(Long tenantId);

    Optional<Product> findByIdAndTenant_Id(Long id, Long tenantId);

    boolean existsBySkuAndTenant_Id(String sku, Long tenantId);

    boolean existsBySkuAndTenant_IdAndIdNot(
            String sku, Long tenantId, Long id
    );

    List<Product> findByTenant_IdAndProductNameContainingIgnoreCase(
            Long tenantId, String productName
    );

    // Pagination
    Page<Product> findByTenant_IdAndActiveTrue(
            Long tenantId, Pageable pageable
    );

    Page<Product> findByTenant_IdAndActiveTrueAndProductNameContainingIgnoreCase(
            Long tenantId, String productName, Pageable pageable
    );

    // Low stock products
    @Query("""
            SELECT p FROM Product p
            WHERE p.tenant.id = :tenantId
            AND p.active = true
            AND p.stockQuantity <= p.minStockLevel
            ORDER BY p.stockQuantity ASC
            """)
    List<Product> findLowStockProducts(
            @Param("tenantId") Long tenantId
    );

    // Dashboard: Low stock count
    @Query("""
            SELECT COUNT(p) FROM Product p
            WHERE p.tenant.id = :tenantId
            AND p.active = true
            AND p.stockQuantity <= p.minStockLevel
            """)
    long countLowStockProducts(
            @Param("tenantId") Long tenantId
    );

    // Lock active product for stock update
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            SELECT p FROM Product p
            WHERE p.id = :productId
            AND p.tenant.id = :tenantId
            AND p.active = true
            """)
    Optional<Product> findActiveProductForUpdate(
            @Param("productId") Long productId,
            @Param("tenantId") Long tenantId
    );

    // Lock product for stock restoration
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            SELECT p FROM Product p
            WHERE p.id = :productId
            AND p.tenant.id = :tenantId
            """)
    Optional<Product> findProductForStockUpdate(
            @Param("productId") Long productId,
            @Param("tenantId") Long tenantId
    );
}
