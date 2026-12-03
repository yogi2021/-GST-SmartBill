
package com.yogii.gstsmartbill.service;

import com.yogii.gstsmartbill.dto.*;
import com.yogii.gstsmartbill.entity.*;
import com.yogii.gstsmartbill.exception.ResourceNotFoundException;
import com.yogii.gstsmartbill.repository.*;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Service
public class InvoiceService {

    private static final int SCALE = 2;
    private static final RoundingMode ROUNDING = RoundingMode.HALF_UP;

    private final InvoiceRepository invoiceRepository;
    private final InvoiceItemRepository invoiceItemRepository;
    private final ProductRepository productRepository;
    private final CustomerRepository customerRepository;
    private final TenantRepository tenantRepository;
    private final InvoiceNumberService invoiceNumberService;
    private final CurrentUserService currentUserService;
    private final StockMovementRepository stockMovementRepository;

    // CONSTRUCTOR INJECTION
    public InvoiceService(
            InvoiceRepository invoiceRepository,
            InvoiceItemRepository invoiceItemRepository,
            ProductRepository productRepository,
            CustomerRepository customerRepository,
            TenantRepository tenantRepository,
            InvoiceNumberService invoiceNumberService,
            CurrentUserService currentUserService,
            StockMovementRepository stockMovementRepository) {

        this.invoiceRepository = invoiceRepository;
        this.invoiceItemRepository = invoiceItemRepository;
        this.productRepository = productRepository;
        this.customerRepository = customerRepository;
        this.tenantRepository = tenantRepository;
        this.invoiceNumberService = invoiceNumberService;
        this.currentUserService = currentUserService;
        this.stockMovementRepository = stockMovementRepository;
    }

    // 1. CREATE INVOICE
    @Transactional
    public InvoiceResponse createInvoice(InvoiceRequest request) {

        Long tenantId = currentUserService.getCurrentTenantId();

        // Get logged-in tenant
        Tenant tenant = tenantRepository.findById(tenantId)
                .orElseThrow(() ->
                        new ResourceNotFoundException("Tenant not found"));

        // Validate customer ownership
        Customer customer = customerRepository
                .findByIdAndTenant_Id(request.getCustomerId(), tenantId)
                .orElseThrow(() ->
                        new ResourceNotFoundException("Customer not found"));

        if (!customer.isActive()) {
            throw new IllegalArgumentException("Customer is inactive");
        }

        // Validate state codes
        String sellerState = tenant.getStateCode();
        String customerState = customer.getStateCode();

        if (sellerState == null || customerState == null) {
            throw new IllegalArgumentException(
                    "Shop and customer state codes are required");
        }

        boolean intraState = sellerState.trim()
                .equalsIgnoreCase(customerState.trim());

        // Invoice date
        LocalDate invoiceDate = LocalDate.now();

        if (request.getDueDate() != null &&
                request.getDueDate().isBefore(invoiceDate)) {

            throw new IllegalArgumentException(
                    "Due date cannot be before invoice date");
        }

        Invoice invoice = new Invoice();

        invoice.setTenant(tenant);
        invoice.setCustomer(customer);
        invoice.setInvoiceDate(invoiceDate);
        invoice.setDueDate(request.getDueDate());
        invoice.setInvoiceStatus(InvoiceStatus.ISSUED);
        invoice.setPaymentStatus(PaymentStatus.UNPAID);

        // Generate invoice number
        String invoiceNumber =
                invoiceNumberService.generateInvoiceNumber(
                        tenantId, invoiceDate);

        invoice.setInvoiceNumber(invoiceNumber);

        BigDecimal taxableTotal = BigDecimal.ZERO;
        BigDecimal cgstTotal = BigDecimal.ZERO;
        BigDecimal sgstTotal = BigDecimal.ZERO;
        BigDecimal igstTotal = BigDecimal.ZERO;

        List<InvoiceItem> invoiceItems = new ArrayList<>();

        // Collect stock audit records
        List<StockMovement> stockMovements = new ArrayList<>();

        // Validate invoice items
        if (request.getItems() == null ||
                request.getItems().isEmpty()) {

            throw new IllegalArgumentException(
                    "Invoice must contain at least one item");
        }

        // Process invoice products
        for (InvoiceItemRequest itemRequest : request.getItems()) {

            Product product = productRepository
                    .findActiveProductForUpdate(
                            itemRequest.getProductId(), tenantId)
                    .orElseThrow(() ->
                            new ResourceNotFoundException(
                                    "Product not found: "
                                            + itemRequest.getProductId()));

            BigDecimal quantity = itemRequest.getQuantity();

            if (quantity == null ||
                    quantity.compareTo(BigDecimal.ZERO) <= 0) {

                throw new IllegalArgumentException(
                        "Quantity must be greater than zero");
            }

            if (quantity.scale() > 3) {
                throw new IllegalArgumentException(
                        "Quantity can have maximum 3 decimal places");
            }

            BigDecimal stockBefore = product.getStockQuantity();

            if (stockBefore == null ||
                    stockBefore.compareTo(quantity) < 0) {

                throw new IllegalArgumentException(
                        "Insufficient stock for product: "
                                + product.getProductName());
            }

            BigDecimal unitPrice = product.getSellingPrice();
            BigDecimal gstRate = product.getGstRate();

            if (unitPrice == null ||
                    unitPrice.compareTo(BigDecimal.ZERO) < 0) {

                throw new IllegalArgumentException(
                        "Invalid selling price");
            }

            if (gstRate == null ||
                    gstRate.compareTo(BigDecimal.ZERO) < 0 ||
                    gstRate.compareTo(new BigDecimal("100")) > 0) {

                throw new IllegalArgumentException(
                        "Invalid GST rate");
            }

            // Calculate taxable amount
            BigDecimal taxableAmount = quantity
                    .multiply(unitPrice)
                    .setScale(SCALE, ROUNDING);

            // Calculate GST
            BigDecimal totalGst = taxableAmount
                    .multiply(gstRate)
                    .divide(
                            new BigDecimal("100"),
                            SCALE,
                            ROUNDING);

            BigDecimal cgst = BigDecimal.ZERO;
            BigDecimal sgst = BigDecimal.ZERO;
            BigDecimal igst = BigDecimal.ZERO;

            if (intraState) {

                cgst = totalGst.divide(
                        new BigDecimal("2"),
                        SCALE,
                        ROUNDING);

                sgst = totalGst.subtract(cgst);

            } else {

                igst = totalGst;
            }

            BigDecimal itemTotal = taxableAmount.add(totalGst);

            // Create invoice item snapshot
            InvoiceItem invoiceItem = new InvoiceItem();

            invoiceItem.setInvoice(invoice);
            invoiceItem.setProduct(product);
            invoiceItem.setItemName(product.getProductName());
            invoiceItem.setHsnCode(product.getHsnCode());
            invoiceItem.setQuantity(quantity);
            invoiceItem.setUnitPrice(unitPrice);
            invoiceItem.setGstRate(gstRate);
            invoiceItem.setTaxableAmount(taxableAmount);
            invoiceItem.setCgstAmount(cgst);
            invoiceItem.setSgstAmount(sgst);
            invoiceItem.setIgstAmount(igst);
            invoiceItem.setTotalAmount(itemTotal);

            invoiceItems.add(invoiceItem);

            // Update invoice totals
            taxableTotal = taxableTotal.add(taxableAmount);
            cgstTotal = cgstTotal.add(cgst);
            sgstTotal = sgstTotal.add(sgst);
            igstTotal = igstTotal.add(igst);

            // Deduct product stock
            BigDecimal stockAfter = stockBefore.subtract(quantity);

            product.setStockQuantity(stockAfter);
            productRepository.save(product);

            // Create SALE stock movement
            StockMovement movement = new StockMovement();

            movement.setTenant(tenant);
            movement.setProduct(product);
            movement.setMovementType(StockMovementType.SALE);
            movement.setQuantity(quantity);
            movement.setStockBefore(stockBefore);
            movement.setStockAfter(stockAfter);
            movement.setRemarks(
                    "Stock deducted for invoice: " + invoiceNumber);

            stockMovements.add(movement);
        }

        // Calculate final invoice totals
        BigDecimal totalGst = cgstTotal
                .add(sgstTotal)
                .add(igstTotal);

        BigDecimal subTotal = taxableTotal.add(totalGst);

        BigDecimal grandTotal = subTotal
                .setScale(0, ROUNDING)
                .setScale(SCALE, ROUNDING);

        BigDecimal roundOff = grandTotal.subtract(subTotal);

        invoice.setTaxableAmount(taxableTotal);
        invoice.setCgstAmount(cgstTotal);
        invoice.setSgstAmount(sgstTotal);
        invoice.setIgstAmount(igstTotal);
        invoice.setTotalGst(totalGst);
        invoice.setRoundOff(roundOff);
        invoice.setGrandTotal(grandTotal);

        // Save invoice
        Invoice savedInvoice = invoiceRepository.saveAndFlush(invoice);

        // Save invoice items
        invoiceItemRepository.saveAll(invoiceItems);

        // Link stock movements to saved invoice
        for (StockMovement movement : stockMovements) {
            movement.setInvoice(savedInvoice);
        }

        // Save stock audit records
        stockMovementRepository.saveAll(stockMovements);

        return mapToResponse(savedInvoice, invoiceItems);
    }

    // 2. GET ALL INVOICES - TENANT WISE
    @Transactional(readOnly = true)
    public List<InvoiceResponse> getAllInvoices() {

        Long tenantId = currentUserService.getCurrentTenantId();

        List<Invoice> invoices =
                invoiceRepository
                        .findByTenant_IdOrderByInvoiceDateDescIdDesc(
                                tenantId);

        return invoices.stream()
                .map(invoice -> {

                    List<InvoiceItem> items =
                            invoiceItemRepository
                                    .findByInvoice_Id(invoice.getId());

                    return mapToResponse(invoice, items);
                })
                .toList();
    }

    // 3. CANCEL INVOICE AND RESTORE STOCK
    @Transactional
    public InvoiceResponse cancelInvoice(
            Long invoiceId,
            CancellationRequest request) {

        Long tenantId = currentUserService.getCurrentTenantId();

        // Find invoice with tenant restriction and row lock
        Invoice invoice = invoiceRepository
                .findByIdAndTenant_IdForUpdate(invoiceId, tenantId)
                .orElseThrow(() ->
                        new ResourceNotFoundException("Invoice not found"));

        // Prevent duplicate cancellation
        if (invoice.getInvoiceStatus() == InvoiceStatus.CANCELLED) {
            throw new IllegalArgumentException(
                    "Invoice is already cancelled");
        }

        // Do not cancel invoices with payments yet
        if (invoice.getPaymentStatus() != PaymentStatus.UNPAID) {
            throw new IllegalArgumentException(
                    "Paid or partially paid invoices cannot be cancelled. "
                            + "Handle payment reversal first.");
        }

        // Get invoice items
        List<InvoiceItem> items =
                invoiceItemRepository.findByInvoice_Id(invoiceId);

        List<StockMovement> stockMovements = new ArrayList<>();

        // Restore product stock
        for (InvoiceItem item : items) {

            if (item.getProduct() == null) {
                throw new IllegalStateException(
                        "Product reference missing. Cannot restore stock.");
            }

            Product product = productRepository
                    .findProductForStockUpdate(
                            item.getProduct().getId(),
                            tenantId)
                    .orElseThrow(() ->
                            new ResourceNotFoundException(
                                    "Product not found for stock restoration"));

            BigDecimal stockBefore = product.getStockQuantity();

            if (stockBefore == null) {
                throw new IllegalStateException(
                        "Product stock quantity is missing");
            }

            BigDecimal stockAfter =
                    stockBefore.add(item.getQuantity());

            product.setStockQuantity(stockAfter);
            productRepository.save(product);

            // Create SALE_CANCEL movement
            StockMovement movement = new StockMovement();

            movement.setTenant(invoice.getTenant());
            movement.setProduct(product);
            movement.setInvoice(invoice);
            movement.setMovementType(
                    StockMovementType.SALE_CANCEL);
            movement.setQuantity(item.getQuantity());
            movement.setStockBefore(stockBefore);
            movement.setStockAfter(stockAfter);
            movement.setRemarks(
                    "Stock restored after invoice cancellation: "
                            + invoice.getInvoiceNumber());

            stockMovements.add(movement);
        }

        // Save stock movement audit records
        stockMovementRepository.saveAll(stockMovements);

        // Update invoice cancellation details
        invoice.setInvoiceStatus(InvoiceStatus.CANCELLED);
        invoice.setCancellationReason(request.getReason());
        invoice.setCancelledAt(LocalDateTime.now());

        invoiceRepository.save(invoice);

        return mapToResponse(invoice, items);
    }

    // 4. GET INVOICE BY ID - TENANT SECURITY
    @Transactional(readOnly = true)
    public InvoiceResponse getInvoiceById(Long id) {

        Long tenantId = currentUserService.getCurrentTenantId();

        Invoice invoice = invoiceRepository
                .findByIdAndTenant_Id(id, tenantId)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Invoice not found"));

        List<InvoiceItem> items =
                invoiceItemRepository.findByInvoice_Id(id);

        return mapToResponse(invoice, items);
    }

    // 5. CONVERT ENTITY TO RESPONSE DTO
    private InvoiceResponse mapToResponse(
            Invoice invoice,
            List<InvoiceItem> items) {

        InvoiceResponse response = new InvoiceResponse();

        response.setId(invoice.getId());
        response.setInvoiceNumber(invoice.getInvoiceNumber());

        response.setCustomerId(invoice.getCustomer().getId());

        response.setCustomerName(
                invoice.getCustomer().getCustomerName());

        response.setInvoiceDate(invoice.getInvoiceDate());
        response.setDueDate(invoice.getDueDate());

        response.setInvoiceStatus(invoice.getInvoiceStatus());
        response.setPaymentStatus(invoice.getPaymentStatus());

        response.setTaxableAmount(invoice.getTaxableAmount());
        response.setCgstAmount(invoice.getCgstAmount());
        response.setSgstAmount(invoice.getSgstAmount());
        response.setIgstAmount(invoice.getIgstAmount());
        response.setTotalGst(invoice.getTotalGst());
        response.setRoundOff(invoice.getRoundOff());
        response.setGrandTotal(invoice.getGrandTotal());

        List<InvoiceItemResponse> itemResponses =
                items.stream()
                        .map(item -> {

                            InvoiceItemResponse itemResponse =
                                    new InvoiceItemResponse();

                            itemResponse.setProductId(
                                    item.getProduct() == null
                                            ? null
                                            : item.getProduct().getId());

                            itemResponse.setItemName(item.getItemName());
                            itemResponse.setHsnCode(item.getHsnCode());
                            itemResponse.setQuantity(item.getQuantity());
                            itemResponse.setUnitPrice(item.getUnitPrice());
                            itemResponse.setGstRate(item.getGstRate());

                            itemResponse.setTaxableAmount(
                                    item.getTaxableAmount());

                            itemResponse.setCgstAmount(
                                    item.getCgstAmount());

                            itemResponse.setSgstAmount(
                                    item.getSgstAmount());

                            itemResponse.setIgstAmount(
                                    item.getIgstAmount());

                            itemResponse.setTotalAmount(
                                    item.getTotalAmount());

                            return itemResponse;
                        })
                        .toList();

        response.setItems(itemResponses);

        return response;
    }
}
