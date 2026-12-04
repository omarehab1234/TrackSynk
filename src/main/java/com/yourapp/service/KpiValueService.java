
package com.yourapp.service;

import java.time.LocalDate;
import java.util.UUID;

import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.yourapp.dto.kpi.KpiValueRequest;
import com.yourapp.model.entity.KPI;
import com.yourapp.model.entity.KpiValue;
import com.yourapp.model.entity.User;
import com.yourapp.repository.KpiRepository;
import com.yourapp.repository.KpiValueRepository;
import com.yourapp.repository.UserRepository;

@Service
public class KpiValueService {

    private final KpiValueRepository kpiValueRepository;
    private final KpiRepository kpiRepository;
    private final UserRepository userRepository;

    public KpiValueService(
            KpiValueRepository kpiValueRepository,
            KpiRepository kpiRepository,
            UserRepository userRepository) {

        this.kpiValueRepository = kpiValueRepository;
        this.kpiRepository = kpiRepository;
        this.userRepository = userRepository;
    }

    @Transactional
    public void submitKpiValue(
            KpiValueRequest request,
            UUID employeeId,
            UUID tenantId) {

        // Validate recording date
        if (request.getRecordedAt().isAfter(LocalDate.now())) {
            throw new IllegalArgumentException(
                    "Recording date cannot be in the future"
            );
        }

        // Retrieve KPI within employee's tenant
        KPI kpi = kpiRepository
                .findByIdAndTenantId(request.getKpiId(), tenantId)
                .orElseThrow(() ->
                        new IllegalArgumentException("KPI not found")
                );

        // Retrieve authenticated employee
        User employee = userRepository
                .findByIdAndTenantId(employeeId, tenantId)
                .orElseThrow(() ->
                        new IllegalArgumentException("Employee not found")
                );


        if (!isEmployeeAssignedToKpi(employee, kpi)) {
            throw new AccessDeniedException(
                    "You are not assigned to this KPI"
            );
        }

        // Create a new measurement record
        KpiValue kpiValue = new KpiValue();

        kpiValue.setValue(request.getValue());
        kpiValue.setRecordedAt(request.getRecordedAt());
        kpiValue.setComment(request.getComment());
        kpiValue.setKpi(kpi);
        kpiValue.setSubmittedBy(employee);
        kpiValue.setTenantId(employee.getTenantId());

        kpiValueRepository.save(kpiValue);
    }

    private boolean isEmployeeAssignedToKpi(
            User employee,
            KPI kpi) {

        if (employee.getDepartment() == null ||
            kpi.getOwner().getDepartment() == null) {
            return false;
            }

        return employee.getDepartment()
                .getId()
                .equals(kpi.getOwner().getDepartment().getId());
    }
}
