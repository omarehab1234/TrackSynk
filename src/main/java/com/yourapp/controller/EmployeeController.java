package com.yourapp.controller;
import java.util.UUID;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;

import com.yourapp.security.CustomUserDetails;
import com.yourapp.service.EmployeeDashboardService;

@Controller
@RequestMapping("/employee")
public class EmployeeController {

    private final EmployeeDashboardService employeeDashboardService;

    public EmployeeController(EmployeeDashboardService employeeDashboardService) {
        this.employeeDashboardService = employeeDashboardService;
    }

    @GetMapping("/dashboard")
    public String getDashboard(
            @AuthenticationPrincipal CustomUserDetails userDetails,
            Model model) {
            UUID tenantId = userDetails.getTenantId();
            UUID userId = userDetails.getUserId();
            model.addAttribute(
                    "dashboard",
                    employeeDashboardService.getEmployeeDashboard(tenantId, userId)
            );

            return "company/employee-dashboard";
        }
    
}