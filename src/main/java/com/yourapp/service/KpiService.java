package com.yourapp.service;

import java.util.UUID;

import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.yourapp.dto.kpi.CreateKpiRequest;
import com.yourapp.dto.manager.ManagerKpiDTO;
import com.yourapp.model.entity.KPI;
import com.yourapp.model.entity.Objective;
import com.yourapp.model.entity.User;
import com.yourapp.model.enums.KPIStatus;
import com.yourapp.model.enums.KpiFrequency;
import com.yourapp.repository.KpiRepository;
import com.yourapp.repository.ObjectiveRepository;
import com.yourapp.repository.UserRepository;
import com.yourapp.security.CustomUserDetails;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
@Transactional
public class KpiService {

    private final KpiRepository kpiRepository;
    private final ObjectiveRepository objectiveRepository;
    private final UserRepository userRepository;

    public ManagerKpiDTO createDepartmentKpi(CreateKpiRequest request, CustomUserDetails principal) {
        if (principal == null || principal.getTenantId() == null || principal.getUserId() == null) {
            throw new AccessDeniedException("Authenticated manager context is required");
        }

        UUID tenantId = principal.getTenantId();
        User manager = userRepository.findByIdAndTenantId(principal.getUserId(), tenantId)
                .orElseThrow(() -> new AccessDeniedException("Manager account not found in current tenant"));

        if (manager.getDepartment() == null || manager.getDepartment().getId() == null) {
            throw new IllegalArgumentException("Manager must be assigned to a department to create KPIs");
        }
        UUID departmentId = manager.getDepartment().getId();

        Objective objective = objectiveRepository.findByIdAndTenantId(request.objectiveId(), tenantId)
                .orElseThrow(() -> new IllegalArgumentException("Selected objective was not found in your organization"));

        if (objective.getDepartment() == null || !departmentId.equals(objective.getDepartment().getId())) {
            throw new AccessDeniedException("KPI can only be linked to an objective belonging to your department");
        }

        User owner = manager;
        if (request.ownerId() != null && !request.ownerId().equals(manager.getId())) {
            owner = userRepository.findByIdAndTenantId(request.ownerId(), tenantId)
                    .orElseThrow(() -> new IllegalArgumentException("Selected KPI owner was not found in your organization"));

            if (owner.getDepartment() == null || !departmentId.equals(owner.getDepartment().getId())) {
                throw new AccessDeniedException("KPI owner must belong to your department");
            }
        }

        KpiFrequency resolvedFrequency = request.frequency() != null
                ? request.frequency()
                : KpiFrequency.MONTHLY;

        KPI kpi = new KPI();
        kpi.setTenantId(tenantId);
        kpi.setName(request.name().trim());
        kpi.setDescription(request.description() != null && !request.description().isBlank()
                ? request.description().trim()
                : null);
        kpi.setTargetValue(request.targetValue());
        kpi.setUnit(request.unit().trim());
        kpi.setFrequency(resolvedFrequency);
        kpi.setDirection(request.direction());
        kpi.setStatus(KPIStatus.ACTIVE);
        kpi.setObjective(objective);
        kpi.setOwner(owner);

        KPI saved = kpiRepository.save(kpi);
        return toManagerKpiDTO(saved, objective, owner);
    }

    private ManagerKpiDTO toManagerKpiDTO(KPI kpi, Objective objective, User owner) {
        String ownerName = buildFullName(owner);
        String frequencyName = kpi.getFrequency() != null
                ? kpi.getFrequency().name()
                : KpiFrequency.MONTHLY.name();
        String statusName = kpi.getStatus() != null
                ? kpi.getStatus().name()
                : KPIStatus.ACTIVE.name();
        String directionName = kpi.getDirection() != null
                ? kpi.getDirection().name()
                : null;

        return new ManagerKpiDTO(
                kpi.getId(),
                kpi.getName(),
                objective != null ? objective.getTitle() : null,
                ownerName,
                kpi.getTargetValue(),
                directionName,
                frequencyName,
                statusName
        );
    }

    private String buildFullName(User user) {
        if (user == null) {
            return null;
        }
        String first = user.getFirstName() != null ? user.getFirstName().trim() : "";
        String last = user.getLastName() != null ? user.getLastName().trim() : "";
        String full = (first + " " + last).trim();
        return full.isEmpty() ? user.getEmail() : full;
    }
}