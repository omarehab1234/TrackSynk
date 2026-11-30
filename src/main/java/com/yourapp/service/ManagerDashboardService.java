package com.yourapp.service;

import java.util.List;
import java.util.UUID;

import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.yourapp.dto.manager.ManagerDashboardResponse;
import com.yourapp.dto.manager.ManagerKpiDTO;
import com.yourapp.dto.objective.ObjectiveDTO;
import com.yourapp.dto.team.TeamMemberDTO;
import com.yourapp.model.entity.Department;
import com.yourapp.model.entity.KPI;
import com.yourapp.model.entity.Objective;
import com.yourapp.model.entity.User;
import com.yourapp.model.enums.KPIStatus;
import com.yourapp.model.enums.UserStatus;
import com.yourapp.repository.KpiRepository;
import com.yourapp.repository.ObjectiveRepository;
import com.yourapp.repository.UserRepository;
import com.yourapp.security.CustomUserDetails;

import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ManagerDashboardService {

    private final UserRepository userRepository;
    private final ObjectiveRepository objectiveRepository;
    private final KpiRepository kpiRepository;

    public ManagerDashboardResponse getDashboard() {

        CustomUserDetails principal = getCurrentUser();

        User manager = getManager(principal);

        Department department = manager.getDepartment();

        if (department == null) {
            throw new IllegalStateException(
                    "Manager is not assigned to a department"
            );
        }

        UUID tenantId = principal.getTenantId();
        UUID departmentId = department.getId();

        List<Objective> companyObjectives =
                getCompanyObjectives(tenantId, departmentId);

        List<Objective> departmentObjectives =
                getDepartmentObjectives(tenantId, departmentId);

        List<KPI> kpis =
                getDepartmentKpis(tenantId, departmentId);

        List<User> teamMembers =
                getTeamMembers(tenantId, departmentId);

        return buildDashboardResponse(
                manager,
                department,
                companyObjectives,
                departmentObjectives,
                kpis,
                teamMembers
        );
    }

    // Get authenticated user
    private CustomUserDetails getCurrentUser() {

        return (CustomUserDetails) SecurityContextHolder
                .getContext()
                .getAuthentication()
                .getPrincipal();
    }

    // Get manager from database
    private User getManager(CustomUserDetails principal) {

        return userRepository
                .findByIdAndTenantId(
                        principal.getUserId(),
                        principal.getTenantId()
                )
                .orElseThrow(() ->
                        new EntityNotFoundException("Manager not found")
                );
    }

    // Get company-level objectives
    private List<Objective> getCompanyObjectives(UUID tenantId ,UUID departmentId) {

        return objectiveRepository
                .findByTenantIdAndDepartmentIdAndParentObjectiveIsNull(
                        tenantId,
                        departmentId
                );
    }

    // Get objectives belonging to the manager's department
    private List<Objective> getDepartmentObjectives(
            UUID tenantId,
            UUID departmentId) {

        return objectiveRepository
                .findByTenantIdAndDepartmentIdAndParentObjectiveIsNotNull(
                        tenantId,
                        departmentId
                );
    }

    // Get KPIs associated with the manager's department objectives
    private List<KPI> getDepartmentKpis(
            UUID tenantId,
            UUID departmentId) {

        return kpiRepository
                .findByTenantIdAndObjectiveDepartmentId(
                        tenantId,
                        departmentId
                );
    }

    // Get active team members
    private List<User> getTeamMembers(
            UUID tenantId,
            UUID departmentId) {

        return userRepository
                .findByTenantIdAndDepartmentIdAndStatus(
                        tenantId,
                        departmentId,
                        UserStatus.ACTIVE
                );
    }

    // Build dashboard response
    private ManagerDashboardResponse buildDashboardResponse(
            User manager,
            Department department,
            List<Objective> companyObjectives,
            List<Objective> departmentObjectives,
            List<KPI> kpis,
            List<User> teamMembers) {

        long activeKpisCount = countActiveKpis(kpis);

        return new ManagerDashboardResponse(
                manager.getFirstName(),
                department.getName(),

                companyObjectives.stream()
                        .map(this::mapObjective)
                        .toList(),

                departmentObjectives.stream()
                        .map(this::mapObjective)
                        .toList(),

                kpis.stream()
                        .map(this::mapKpi)
                        .toList(),

                teamMembers.stream()
                        .map(this::mapTeamMember)
                        .toList(),

                teamMembers.size(),
                departmentObjectives.size(),
                activeKpisCount,
                kpis.size() - activeKpisCount
        );
    }

    // Count active KPIs
    private long countActiveKpis(List<KPI> kpis) {

        return kpis.stream()
                .filter(kpi -> kpi.getStatus() == KPIStatus.ACTIVE)
                .count();
    }

    // Convert Objective entity to DTO
    private ObjectiveDTO mapObjective(Objective objective) {

        Objective parent = objective.getParentObjective();

        return new ObjectiveDTO(
                objective.getId(),
                objective.getTitle(),
                objective.getDescription(),
                objective.getStartDate(),
                objective.getEndDate(),
                objective.getStatus(),
                parent != null ? parent.getId() : null,
                parent != null ? parent.getTitle() : null
        );
    }

    // Convert KPI entity to DTO
    private ManagerKpiDTO mapKpi(KPI kpi) {

        return new ManagerKpiDTO(
                kpi.getId(),
                kpi.getName(),
                kpi.getObjective().getTitle(),
                kpi.getOwner().getFirstName(),
                kpi.getTargetValue(),
                // kpi.getActualValue(),
                // kpi.getMeasurementUnit(),
                kpi.getDirection().name(),
                kpi.getFrequency().name(),
                kpi.getStatus().name()
        );
    }

    // Convert User entity to DTO
    private TeamMemberDTO mapTeamMember(User user) {

        return new TeamMemberDTO(
                user.getId(),
                user.getFirstName(),
                user.getEmail(),
                user.getRole().name()
        );
    }
}