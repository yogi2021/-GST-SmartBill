
package com.yogii.gstsmartbill.controller;

import com.yogii.gstsmartbill.dto.ApiResponse;
import com.yogii.gstsmartbill.dto.DashboardSummaryResponse;
import com.yogii.gstsmartbill.service.DashboardService;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/dashboard")
public class DashboardController {

    private final DashboardService dashboardService;

    public DashboardController(DashboardService dashboardService) {
        this.dashboardService = dashboardService;
    }

    @GetMapping("/summary")
    public ResponseEntity<ApiResponse<DashboardSummaryResponse>>
    getDashboardSummary() {

        DashboardSummaryResponse summary =
                dashboardService.getDashboardSummary();

        ApiResponse<DashboardSummaryResponse> response =
                new ApiResponse<>(
                        true,
                        "Dashboard summary fetched successfully",
                        summary
                );

        return ResponseEntity.ok(response);
    }
}
