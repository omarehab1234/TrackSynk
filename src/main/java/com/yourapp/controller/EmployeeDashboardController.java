package com.yourapp.controller;

import java.util.UUID;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import com.yourapp.model.enums.TaskStatus;
import com.yourapp.security.CustomUserDetails;
import com.yourapp.service.EmployeeDashboardService;
import com.yourapp.service.EmployeeTaskService;

import lombok.RequiredArgsConstructor;


@Controller
@RequestMapping("/employee")
@RequiredArgsConstructor
public class EmployeeDashboardController {

    private final EmployeeDashboardService dashboardService;
    private final EmployeeTaskService taskService;

    @GetMapping("/dashboard")
    public String dashboard(
            @AuthenticationPrincipal CustomUserDetails user,
            Model model) {

        UUID userId = user.getUserId();
        UUID tenantId = user.getTenantId();

        model.addAttribute(
            "dashboard",
            dashboardService.getEmployeeDashboard(tenantId, userId)
        );

        return "employee/employee-dashboard";
    }

    @PostMapping("/tasks/{taskId}/status")
    public String updateTaskStatus(
            @PathVariable UUID taskId,
            @RequestParam TaskStatus status,
            @AuthenticationPrincipal CustomUserDetails user,
            RedirectAttributes redirectAttributes) {

        try {

            taskService.updateTaskStatus(
                taskId,
                user.getTenantId(),
                user.getUserId(),
                status
            );

            redirectAttributes.addFlashAttribute(
                "successMessage",
                "Task status updated successfully."
            );

        } catch (IllegalArgumentException ex) {

            redirectAttributes.addFlashAttribute(
                "errorMessage",
                ex.getMessage()
            );
        }

        return "redirect:/employee/dashboard";
    }
}