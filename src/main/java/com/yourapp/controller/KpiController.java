package com.yourapp.controller;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;

import com.yourapp.dto.kpi.CreateKpiRequest;
import com.yourapp.dto.manager.ManagerKpiDTO;
import com.yourapp.security.CustomUserDetails;
import com.yourapp.service.KpiService;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@Controller
@RequestMapping("/manager/kpis/api")
@PreAuthorize("hasRole('DEPARTMENT_MANAGER')")
@RequiredArgsConstructor
public class KpiController {

    private final KpiService kpiService;

    @PostMapping
    public ResponseEntity<ManagerKpiDTO> createKpi(
            @Valid @RequestBody CreateKpiRequest request,
            @AuthenticationPrincipal CustomUserDetails principal) {
        ManagerKpiDTO created = kpiService.createDepartmentKpi(request, principal);
        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }
}