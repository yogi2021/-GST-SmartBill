
package com.yogii.gstsmartbill.service;

import com.yogii.gstsmartbill.dto.ProductRequest;
import com.yogii.gstsmartbill.dto.ProductResponse;
import com.yogii.gstsmartbill.entity.Product;
import com.yogii.gstsmartbill.entity.Tenant;
import com.yogii.gstsmartbill.exception.DuplicateResourceException;
import com.yogii.gstsmartbill.exception.ResourceNotFoundException;
import com.yogii.gstsmartbill.repository.ProductRepository;
import com.yogii.gstsmartbill.repository.TenantRepository;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Locale;

@Service
public class ProductService {

    private final ProductRepository productRepository;
    private final TenantRepository tenantRepository;
    private final CurrentUserService currentUserService;

    public ProductService(
            ProductRepository productRepository,
            TenantRepository tenantRepository,
            CurrentUserService currentUserService) {

        this.productRepository = productRepository;
        this.tenantRepository = tenantRepository;
        this.currentUserService = currentUserService;
    }

    // 1. CREATE PRODUCT
    @Transactional
    public ProductResponse createProduct(ProductRequest request) {

        Long tenantId = currentUserService.getCurrentTenantId();

        String productName = normalizeRequired(request.getProductName());
        String sku = normalizeSku(request.getSku());
        String hsnCode = normalizeHsnCode(request.getHsnCode());

        if (sku != null &&
                productRepository.existsBySkuAndTenant_Id(sku, tenantId)) {

            throw new DuplicateResourceException("SKU already exists");
        }

        Tenant tenant = tenantRepository.findById(tenantId)
                .orElseThrow(() ->
                        new ResourceNotFoundException("Tenant not found"));

        Product product = new Product();

        product.setTenant(tenant);
        product.setProductName(productName);
        product.setSku(sku);
        product.setHsnCode(hsnCode);
        product.setGstRate(request.getGstRate());
        product.setPurchasePrice(request.getPurchasePrice());
        product.setSellingPrice(request.getSellingPrice());
        product.setStockQuantity(request.getStockQuantity());
        product.setMinStockLevel(request.getMinStockLevel());
        product.setActive(true);

        Product savedProduct = productRepository.save(product);

        return mapToResponse(savedProduct);
    }

    // 2. GET ALL ACTIVE PRODUCTS
    @Transactional(readOnly = true)
    public Page<ProductResponse> getAllProducts(
            String search, int page, int size) {

        Long tenantId = currentUserService.getCurrentTenantId();

        if (page < 0) {
            throw new IllegalArgumentException(
                    "Page number cannot be negative");
        }

        if (size < 1 || size > 100) {
            throw new IllegalArgumentException(
                    "Page size must be between 1 and 100");
        }

        Pageable pageable = PageRequest.of(
                page,
                size,
                Sort.by("productName").ascending()
        );

        Page<Product> products;

        if (search == null || search.isBlank()) {

            products = productRepository
                    .findByTenant_IdAndActiveTrue(
                            tenantId, pageable);

        } else {

            products = productRepository
                    .findByTenant_IdAndActiveTrueAndProductNameContainingIgnoreCase(
                            tenantId,
                            search.trim(),
                            pageable
                    );
        }

        return products.map(this::mapToResponse);
    }

    // 3. GET PRODUCT BY ID
    @Transactional(readOnly = true)
    public ProductResponse getProductById(Long id) {

        Long tenantId = currentUserService.getCurrentTenantId();

        Product product = getProduct(id, tenantId);

        return mapToResponse(product);
    }

    // 4. UPDATE PRODUCT
    @Transactional
    public ProductResponse updateProduct(
            Long id, ProductRequest request) {

        Long tenantId = currentUserService.getCurrentTenantId();

        Product product = getProduct(id, tenantId);

        String productName = normalizeRequired(request.getProductName());
        String sku = normalizeSku(request.getSku());
        String hsnCode = normalizeHsnCode(request.getHsnCode());

        if (sku != null &&
                productRepository.existsBySkuAndTenant_IdAndIdNot(
                        sku, tenantId, id)) {

            throw new DuplicateResourceException("SKU already exists");
        }

        product.setProductName(productName);
        product.setSku(sku);
        product.setHsnCode(hsnCode);
        product.setGstRate(request.getGstRate());
        product.setPurchasePrice(request.getPurchasePrice());
        product.setSellingPrice(request.getSellingPrice());
        product.setStockQuantity(request.getStockQuantity());
        product.setMinStockLevel(request.getMinStockLevel());

        Product updatedProduct = productRepository.save(product);

        return mapToResponse(updatedProduct);
    }

    // 5. SOFT DELETE PRODUCT
    @Transactional
    public void deleteProduct(Long id) {

        Long tenantId = currentUserService.getCurrentTenantId();

        Product product = getProduct(id, tenantId);

        product.setActive(false);

        productRepository.save(product);
    }

    // 6. TENANT-SCOPED PRODUCT LOOKUP
    private Product getProduct(Long id, Long tenantId) {

        Product product = productRepository
                .findByIdAndTenant_Id(id, tenantId)
                .orElseThrow(() ->
                        new ResourceNotFoundException("Product not found"));

        if (!product.isActive()) {
            throw new ResourceNotFoundException("Product not found");
        }

        return product;
    }

    // 7. CONVERT ENTITY TO RESPONSE
    private ProductResponse mapToResponse(Product product) {

        ProductResponse response = new ProductResponse();

        response.setId(product.getId());
        response.setProductName(product.getProductName());
        response.setSku(product.getSku());
        response.setHsnCode(product.getHsnCode());
        response.setGstRate(product.getGstRate());
        response.setPurchasePrice(product.getPurchasePrice());
        response.setSellingPrice(product.getSellingPrice());
        response.setStockQuantity(product.getStockQuantity());
        response.setMinStockLevel(product.getMinStockLevel());
        response.setActive(product.isActive());
        response.setCreatedAt(product.getCreatedAt());
        response.setUpdatedAt(product.getUpdatedAt());

        return response;
    }

    // 8. NORMALIZE REQUIRED TEXT
    private String normalizeRequired(String value) {

        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(
                    "Product name is required");
        }

        return value.trim();
    }

    // 9. NORMALIZE SKU
    private String normalizeSku(String sku) {

        if (sku == null || sku.isBlank()) {
            return null;
        }

        return sku.trim().toUpperCase(Locale.ROOT);
    }

    // 10. NORMALIZE HSN CODE
    private String normalizeHsnCode(String hsnCode) {

        if (hsnCode == null || hsnCode.isBlank()) {
            return null;
        }

        return hsnCode.trim().toUpperCase(Locale.ROOT);
    }

    // 11. GET LOW STOCK PRODUCTS
    @Transactional(readOnly = true)
    public List<ProductResponse> getLowStockProducts() {

        Long tenantId = currentUserService.getCurrentTenantId();

        return productRepository.findLowStockProducts(tenantId)
                .stream()
                .map(this::mapToResponse)
                .toList();
    }
}
