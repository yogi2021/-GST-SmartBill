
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

    public InvoiceService(
            InvoiceRepository invoiceRepository,
            InvoiceItemRepository invoiceItemRepository,
            ProductRepository productRepository,
            CustomerRepository customerRepository,
            TenantRepository tenantRepository,
            InvoiceNumberService invoiceNumberService,
            CurrentUserService currentUserService) {

        this.invoiceRepository = invoiceRepository;
        this.invoiceItemRepository = invoiceItemRepository;
        this.productRepository = productRepository;
        this.customerRepository = customerRepository;
        this.tenantRepository = tenantRepository;
        this.invoiceNumberService = invoiceNumberService;
        this.currentUserService = currentUserService;
    }

    // CREATE INVOICE
    @Transactional
    public InvoiceResponse createInvoice(InvoiceRequest request) {

        Long tenantId = currentUserService.getCurrentTenantId();

        // 1. Get logged-in tenant
        Tenant tenant = tenantRepository.findById(tenantId)
                .orElseThrow(() ->
                        new ResourceNotFoundException("Tenant not found"));

        // 2. Validate customer ownership
        Customer customer = customerRepository
                .findByIdAndTenant_Id(request.getCustomerId(), tenantId)
                .orElseThrow(() ->
                        new ResourceNotFoundException("Customer not found"));

        if (!customer.isActive()) {
            throw new IllegalArgumentException(
                    "Customer is inactive");
        }

        // 3. Validate state codes
        String sellerState = tenant.getStateCode();
        String customerState = customer.getStateCode();

        if (sellerState == null || customerState == null) {
            throw new IllegalArgumentException(
                    "Shop and customer state codes are required");
        }

        boolean intraState =
                sellerState.equals(customerState);

        // 4. Create invoice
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

        // 5. Generate invoice number
        String invoiceNumber =
                invoiceNumberService.generateInvoiceNumber(
                        tenantId, invoiceDate);

        invoice.setInvoiceNumber(invoiceNumber);

        BigDecimal taxableTotal = BigDecimal.ZERO;
        BigDecimal cgstTotal = BigDecimal.ZERO;
        BigDecimal sgstTotal = BigDecimal.ZERO;
        BigDecimal igstTotal = BigDecimal.ZERO;

        List<InvoiceItem> invoiceItems = new ArrayList<>();

        // 6. Process invoice products
        for (InvoiceItemRequest itemRequest : request.getItems()) {

            Product product = productRepository
                    .findActiveProductForUpdate(
                            itemRequest.getProductId(), tenantId)
                    .orElseThrow(() ->
                            new ResourceNotFoundException(
                                    "Product not found: "
                                            + itemRequest.getProductId()));

            BigDecimal quantity = itemRequest.getQuantity();

            if (quantity == null || quantity.compareTo(BigDecimal.ZERO) <= 0) {
                throw new IllegalArgumentException(
                        "Quantity must be greater than zero");
            }

            if (quantity.scale() > 3) {
                throw new IllegalArgumentException(
                        "Quantity can have maximum 3 decimal places");
            }

            BigDecimal availableStock = product.getStockQuantity();

            if (availableStock == null ||
                    availableStock.compareTo(quantity) < 0) {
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

            // 7. Calculate GST
            BigDecimal taxableAmount = quantity
                    .multiply(unitPrice)
                    .setScale(SCALE, ROUNDING);

            BigDecimal totalGst = taxableAmount
                    .multiply(gstRate)
                    .divide(new BigDecimal("100"), SCALE, ROUNDING);

            BigDecimal cgst = BigDecimal.ZERO;
            BigDecimal sgst = BigDecimal.ZERO;
            BigDecimal igst = BigDecimal.ZERO;

            if (intraState) {

                cgst = totalGst
                        .divide(new BigDecimal("2"), SCALE, ROUNDING);

                sgst = totalGst.subtract(cgst);

            } else {

                igst = totalGst;
            }

            BigDecimal itemTotal = taxableAmount.add(totalGst);

            // 8. Create invoice item snapshot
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

            // 9. Update totals
            taxableTotal = taxableTotal.add(taxableAmount);
            cgstTotal = cgstTotal.add(cgst);
            sgstTotal = sgstTotal.add(sgst);
            igstTotal = igstTotal.add(igst);

            // 10. Deduct stock
            product.setStockQuantity(
                    availableStock.subtract(quantity));

            productRepository.save(product);
        }

        // 11. Calculate invoice totals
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

        // 12. Save invoice
        Invoice savedInvoice =
                invoiceRepository.saveAndFlush(invoice);

        // 13. Save invoice items
        invoiceItemRepository.saveAll(invoiceItems);

        // 14. Return response
        return mapToResponse(savedInvoice, invoiceItems);
    }

    // CONVERT ENTITY TO RESPONSE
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
                items.stream().map(item -> {

                    InvoiceItemResponse itemResponse =
                            new InvoiceItemResponse();

                    itemResponse.setProductId(
                            item.getProduct().getId());

                    itemResponse.setItemName(item.getItemName());
                    itemResponse.setHsnCode(item.getHsnCode());
                    itemResponse.setQuantity(item.getQuantity());
                    itemResponse.setUnitPrice(item.getUnitPrice());
                    itemResponse.setGstRate(item.getGstRate());
                    itemResponse.setTaxableAmount(
                            item.getTaxableAmount());
                    itemResponse.setCgstAmount(item.getCgstAmount());
                    itemResponse.setSgstAmount(item.getSgstAmount());
                    itemResponse.setIgstAmount(item.getIgstAmount());
                    itemResponse.setTotalAmount(item.getTotalAmount());

                    return itemResponse;

                }).toList();

        response.setItems(itemResponses);

        return response;
    }
}
