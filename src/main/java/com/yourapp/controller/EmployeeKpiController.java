
package com.yourapp.controller;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import com.yourapp.dto.kpi.KpiValueRequest;
import com.yourapp.security.CustomUserDetails;
import com.yourapp.service.KpiValueService;

import jakarta.validation.Valid;

@Controller
@RequestMapping("/employee/kpis")
public class EmployeeKpiController {

    private final KpiValueService kpiValueService;

    public EmployeeKpiController(
            KpiValueService kpiValueService) {

        this.kpiValueService = kpiValueService;
    }

    @PostMapping("/values")
    public String submitKpiValue(

            @Valid @ModelAttribute KpiValueRequest request,

            BindingResult bindingResult,

            @AuthenticationPrincipal CustomUserDetails userDetails,

            RedirectAttributes redirectAttributes) {

        if (bindingResult.hasErrors()) {

            redirectAttributes.addFlashAttribute(
                    "errorMessage",
                    bindingResult.getFieldError() != null
                            ? bindingResult.getFieldError().getDefaultMessage()
                            : "Invalid KPI measurement"
            );

            return "redirect:/employee/dashboard";
        }

        try {

            kpiValueService.submitKpiValue(
                    request,
                    userDetails.getUserId(),
                    userDetails.getTenantId()
            );

            redirectAttributes.addFlashAttribute(
                    "successMessage",
                    "KPI measurement submitted successfully!"
            );

        } catch (Exception e) {

            redirectAttributes.addFlashAttribute(
                    "errorMessage",
                    e.getMessage()
            );
        }

        return "redirect:/employee/dashboard";
    }
}
