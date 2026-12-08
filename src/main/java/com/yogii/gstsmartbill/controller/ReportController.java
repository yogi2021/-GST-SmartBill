
package com.yogii.gstsmartbill.controller;

import com.yogii.gstsmartbill.dto.report.SalesReportResponse;
import com.yogii.gstsmartbill.dto.report.GstReportResponse;
import com.yogii.gstsmartbill.dto.report.PaymentReportResponse;

import com.yogii.gstsmartbill.service.ReportService;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;

@RestController
@RequestMapping("/api/reports")
public class ReportController {

    private final ReportService reportService;

    public ReportController(ReportService reportService) {
        this.reportService = reportService;
    }

    // SALES REPORT API

    @GetMapping("/sales")
    public ResponseEntity<SalesReportResponse> getSalesReport(

            @RequestParam
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
            LocalDate startDate,

            @RequestParam
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
            LocalDate endDate

    ) {

        SalesReportResponse response =
                reportService.getSalesReport(startDate, endDate);

        return ResponseEntity.ok(response);
    }

    // GST REPORT API

    @GetMapping("/gst")
    public ResponseEntity<GstReportResponse> getGstReport(

            @RequestParam
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
            LocalDate startDate,

            @RequestParam
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
            LocalDate endDate

    ) {

        GstReportResponse response =
                reportService.getGstReport(startDate, endDate);

        return ResponseEntity.ok(response);
    }

    // PAYMENT REPORT API

    @GetMapping("/payments")
    public ResponseEntity<PaymentReportResponse> getPaymentReport(

            @RequestParam
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
            LocalDate startDate,

            @RequestParam
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
            LocalDate endDate

    ) {

        PaymentReportResponse response =
                reportService.getPaymentReport(startDate, endDate);

        return ResponseEntity.ok(response);
    }
}
