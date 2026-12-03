
package com.yogii.gstsmartbill.service;

import com.yogii.gstsmartbill.entity.Invoice;
import com.yogii.gstsmartbill.entity.InvoiceItem;
import com.yogii.gstsmartbill.repository.InvoiceRepository;
import com.yogii.gstsmartbill.repository.InvoiceItemRepository;
import com.lowagie.text.Document;
import com.lowagie.text.Element;
import com.lowagie.text.Font;
import com.lowagie.text.FontFactory;
import com.lowagie.text.PageSize;
import com.lowagie.text.Paragraph;
import com.lowagie.text.Phrase;
import com.lowagie.text.pdf.PdfPCell;
import com.lowagie.text.pdf.PdfPTable;
import com.lowagie.text.pdf.PdfWriter;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.awt.Color;
import java.io.ByteArrayOutputStream;
import java.math.BigDecimal;
import java.util.List;

@Service
public class InvoicePdfService {

    private final InvoiceRepository invoiceRepository;
    private final InvoiceItemRepository invoiceItemRepository;
    private final CurrentUserService currentUserService;

    public InvoicePdfService(
            InvoiceRepository invoiceRepository,
            InvoiceItemRepository invoiceItemRepository,
            CurrentUserService currentUserService) {

        this.invoiceRepository = invoiceRepository;
        this.invoiceItemRepository = invoiceItemRepository;
        this.currentUserService = currentUserService;
    }

    @Transactional(readOnly = true)
    public byte[] generateInvoicePdf(Long invoiceId) {

        Long tenantId = currentUserService.getCurrentTenantId();

        Invoice invoice = invoiceRepository
                .findByIdAndTenant_Id(invoiceId, tenantId)
                .orElseThrow(() ->
                        new IllegalArgumentException("Invoice not found"));

        List<InvoiceItem> items =
                invoiceItemRepository.findByInvoice_Id(invoiceId);

        try (ByteArrayOutputStream outputStream =
                     new ByteArrayOutputStream()) {

            Document document = new Document(PageSize.A4, 36, 36, 36, 36);

            PdfWriter.getInstance(document, outputStream);

            document.open();

            Font titleFont = FontFactory.getFont(
                    FontFactory.HELVETICA_BOLD, 20, Color.BLACK);

            Font headingFont = FontFactory.getFont(
                    FontFactory.HELVETICA_BOLD, 12, Color.BLACK);

            Font normalFont = FontFactory.getFont(
                    FontFactory.HELVETICA, 10, Color.BLACK);

            // Shop details
            Paragraph shopName = new Paragraph(
                    invoice.getTenant().getShopName(), titleFont);

            shopName.setAlignment(Element.ALIGN_CENTER);
            document.add(shopName);

            Paragraph shopDetails = new Paragraph(
                    "Phone: " + safe(invoice.getTenant().getPhone())
                            + "\nEmail: " + safe(invoice.getTenant().getEmail())
                            + "\nGSTIN: " + safe(invoice.getTenant().getGstin()),
                    normalFont);

            shopDetails.setAlignment(Element.ALIGN_CENTER);
            document.add(shopDetails);

            document.add(new Paragraph(" "));

            Paragraph invoiceTitle =
                    new Paragraph("TAX INVOICE", headingFont);

            invoiceTitle.setAlignment(Element.ALIGN_CENTER);
            document.add(invoiceTitle);

            document.add(new Paragraph(" "));

            // Invoice information
            PdfPTable infoTable = new PdfPTable(2);
            infoTable.setWidthPercentage(100);

            infoTable.addCell(cell(
                    "Invoice Number: " + invoice.getInvoiceNumber(),
                    headingFont));

            infoTable.addCell(cell(
                    "Invoice Date: " + invoice.getInvoiceDate(),
                    normalFont));

            infoTable.addCell(cell(
                    "Due Date: " + invoice.getDueDate(),
                    normalFont));

            infoTable.addCell(cell(
                    "Invoice Status: " + invoice.getInvoiceStatus(),
                    normalFont));

            infoTable.addCell(cell(
                    "Payment Status: " + invoice.getPaymentStatus(),
                    normalFont));

            infoTable.addCell(cell(
                    "Customer Type: " +
                            invoice.getCustomer().getCustomerType(),
                    normalFont));

            document.add(infoTable);

            document.add(new Paragraph(" "));

            // Customer details
            document.add(new Paragraph("Bill To:", headingFont));

            document.add(new Paragraph(
                    "Name: " + invoice.getCustomer().getCustomerName(),
                    normalFont));

            document.add(new Paragraph(
                    "Phone: " + safe(invoice.getCustomer().getPhone()),
                    normalFont));

            document.add(new Paragraph(
                    "Email: " + safe(invoice.getCustomer().getEmail()),
                    normalFont));

            document.add(new Paragraph(
                    "GSTIN: " + safe(invoice.getCustomer().getGstin()),
                    normalFont));

            document.add(new Paragraph(
                    "Address: " +
                            safe(invoice.getCustomer().getAddress()) + ", " +
                            safe(invoice.getCustomer().getCity()) + ", " +
                            safe(invoice.getCustomer().getState()) + " - " +
                            safe(invoice.getCustomer().getPincode()),
                    normalFont));

            document.add(new Paragraph(" "));

            // Product table
            PdfPTable itemTable = new PdfPTable(
                    new float[]{3, 2, 1, 1.5f, 1, 1.5f, 1.5f});

            itemTable.setWidthPercentage(100);

            String[] headers = {
                    "Item", "HSN", "Qty", "Price",
                    "GST %", "Taxable", "Total"
            };

            for (String header : headers) {
                PdfPCell headerCell = cell(header, headingFont);
                headerCell.setBackgroundColor(
                        new Color(220, 230, 241));
                itemTable.addCell(headerCell);
            }

            for (InvoiceItem item : items) {

                itemTable.addCell(cell(item.getItemName(), normalFont));
                itemTable.addCell(cell(safe(item.getHsnCode()), normalFont));
                itemTable.addCell(cell(item.getQuantity().toString(), normalFont));
                itemTable.addCell(cell(money(item.getUnitPrice()), normalFont));
                itemTable.addCell(cell(item.getGstRate() + "%", normalFont));
                itemTable.addCell(cell(money(item.getTaxableAmount()), normalFont));
                itemTable.addCell(cell(money(item.getTotalAmount()), normalFont));
            }

            document.add(itemTable);

            document.add(new Paragraph(" "));

            // GST summary
            PdfPTable summaryTable = new PdfPTable(2);
            summaryTable.setWidthPercentage(55);
            summaryTable.setHorizontalAlignment(Element.ALIGN_RIGHT);

            addSummaryRow(summaryTable, "Taxable Amount",
                    invoice.getTaxableAmount(), normalFont);

            addSummaryRow(summaryTable, "CGST",
                    invoice.getCgstAmount(), normalFont);

            addSummaryRow(summaryTable, "SGST",
                    invoice.getSgstAmount(), normalFont);

            addSummaryRow(summaryTable, "IGST",
                    invoice.getIgstAmount(), normalFont);

            addSummaryRow(summaryTable, "Total GST",
                    invoice.getTotalGst(), normalFont);

            addSummaryRow(summaryTable, "Round Off",
                    invoice.getRoundOff(), normalFont);

            addSummaryRow(summaryTable, "Grand Total",
                    invoice.getGrandTotal(), headingFont);

            document.add(summaryTable);

            document.add(new Paragraph(" "));

            Paragraph footer = new Paragraph(
                    "Thank you for your business!",
                    headingFont);

            footer.setAlignment(Element.ALIGN_CENTER);
            document.add(footer);

            document.close();

            return outputStream.toByteArray();

        } catch (Exception e) {
            throw new RuntimeException(
                    "Unable to generate invoice PDF", e);
        }
    }

    private PdfPCell cell(String value, Font font) {

        PdfPCell cell = new PdfPCell(new Phrase(value, font));

        cell.setPadding(6);
        cell.setVerticalAlignment(Element.ALIGN_MIDDLE);

        return cell;
    }

    private void addSummaryRow(
            PdfPTable table,
            String label,
            BigDecimal amount,
            Font font) {

        table.addCell(cell(label, font));
        table.addCell(cell("Rs. " + money(amount), font));
    }

    private String money(BigDecimal amount) {
        return amount == null ? "0.00" :
                amount.setScale(2, java.math.RoundingMode.HALF_UP)
                        .toPlainString();
    }

    private String safe(String value) {
        return value == null || value.isBlank() ? "-" : value;
    }
}
