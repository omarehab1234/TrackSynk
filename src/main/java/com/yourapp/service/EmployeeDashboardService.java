package com.yourapp.service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.yourapp.dto.employee.EmployeeDashboardResponse;
import com.yourapp.dto.employee.EmployeeKpiDTO;
import com.yourapp.dto.employee.EmployeeObjectiveDTO;
import com.yourapp.dto.employee.EmployeeTaskDTO;
import com.yourapp.model.entity.KPI;
import com.yourapp.model.entity.KpiValue;
import com.yourapp.model.entity.Objective;
import com.yourapp.model.entity.Task;
import com.yourapp.model.entity.User;
import com.yourapp.model.enums.Role;
import com.yourapp.model.enums.TaskStatus;
import com.yourapp.repository.KpiRepository;
import com.yourapp.repository.KpiValueRepository;
import com.yourapp.repository.ObjectiveRepository;
import com.yourapp.repository.TaskRepository;
import com.yourapp.repository.UserRepository;

import jakarta.persistence.EntityNotFoundException;

@Service
@Transactional(readOnly = true)
public class EmployeeDashboardService {

    private final UserRepository userRepository;
    private final KpiRepository kpiRepository;
    private final KpiValueRepository kpiValueRepository;
    private final ObjectiveRepository objectiveRepository;
    private final TaskRepository taskRepository;

    public EmployeeDashboardService(
            UserRepository userRepository,
            KpiRepository kpiRepository,
            KpiValueRepository kpiValueRepository,
            ObjectiveRepository objectiveRepository,
            TaskRepository taskRepository
    ) {
        this.userRepository = userRepository;
        this.kpiRepository = kpiRepository;
        this.kpiValueRepository = kpiValueRepository;
        this.objectiveRepository = objectiveRepository;
        this.taskRepository = taskRepository;
    }

    public EmployeeDashboardResponse getEmployeeDashboard(
            UUID tenantId,
            UUID employeeId
    ) {
        // 1. Fetch employee
        User employee = userRepository
                .findByIdAndTenantId(employeeId, tenantId)
                .orElseThrow(() ->
                        new EntityNotFoundException("Employee not found")
                );

        // 2. Prepare employee information variables
        String employeeName = employee.getFirstName() + " " + employee.getLastName();
        String departmentName = employee.getDepartment() != null
                ? employee.getDepartment().getName()
                : "No Department";

        // 3. Fetch employee KPIs
        // 3 & 4. Fetch department KPIs and department objectives
        List<KPI> departmentKpis = new ArrayList<>();
        List<EmployeeKpiDTO> kpiDTOs = new ArrayList<>();
        List<EmployeeObjectiveDTO> objectiveDTOs = new ArrayList<>();
        Map<UUID, BigDecimal> kpiProgressMap = new HashMap<>();

        BigDecimal totalKpiProgress = BigDecimal.ZERO;
        int measuredKpiCount = 0;

        if (employee.getDepartment() != null) {
            UUID departmentId = employee.getDepartment().getId();

            // Fetch all KPIs assigned to this department
            departmentKpis = kpiRepository.findAllByTenantIdAndObjective_Department_Id(
                    tenantId,
                    departmentId
            );

            for (KPI kpi : departmentKpis) {
                // Use Scenario A (by employeeId) OR Scenario B (without employeeId)
                KpiValue latestValue = kpiValueRepository
                        .findFirstByTenantIdAndKpi_IdAndSubmittedBy_IdOrderByRecordedAtDesc(
                                tenantId,
                                kpi.getId(),
                                employeeId
                        )
                        .orElse(null);

                BigDecimal actualValue = latestValue != null ? latestValue.getValue() : null;
                BigDecimal targetValue = kpi.getTargetValue();
                BigDecimal progress = calculateProgress(
                        actualValue,
                        targetValue,
                        kpi
                );

                kpiDTOs.add(new EmployeeKpiDTO(
                        kpi.getId(),
                        kpi.getName(),
                        actualValue,
                        targetValue,
                        kpi.getUnit(),
                        progress
                ));

                if (progress != null) {
                kpiProgressMap.put(kpi.getId(), progress);
                totalKpiProgress = totalKpiProgress.add(progress);
                measuredKpiCount++;
                }
        }

            // Fetch department objectives
            List<Objective> objectives = objectiveRepository.findDepartmentObjectivesByRole(
                    tenantId,
                    departmentId,
                    Role.DEPARTMENT_MANAGER
                    
            );

            for (Objective objective : objectives) {
                String status = objective.getStatus() != null
                        ? objective.getStatus().name()
                        : null;

                BigDecimal objectiveProgress = calculateObjectiveProgress(
                        departmentKpis,
                        kpiProgressMap,
                        objective.getId()
                );

                objectiveDTOs.add(new EmployeeObjectiveDTO(
                        objective.getId(),
                        objective.getTitle(),
                        objective.getDescription(),
                        status,
                        objectiveProgress
                ));
            }
        }

        BigDecimal kpiPerformance = measuredKpiCount > 0
                ? totalKpiProgress.divide(
                        BigDecimal.valueOf(measuredKpiCount),
                        2,
                        RoundingMode.HALF_UP
                )
                : BigDecimal.ZERO;

        

        // 5. Fetch tasks assigned to this employee
        List<Task> tasks = taskRepository.findAllByTenantIdAndAssignedUsers_Id(
                tenantId,
                employeeId
        );

        List<EmployeeTaskDTO> taskDTOs = new ArrayList<>();
        long completedTasks = 0;
        long inProgressTasks = 0;

        for (Task task : tasks) {
            // Record constructor instantiation
            EmployeeTaskDTO dto = new EmployeeTaskDTO(
                    task.getId(),
                    task.getTitle(),
                    task.getDescription(),
                    task.getDueDate(),
                    task.getStatus()
            );

            taskDTOs.add(dto);

            if (task.getStatus() == TaskStatus.DONE) {
                completedTasks++;
            }

            if (task.getStatus() == TaskStatus.IN_PROGRESS) {
                inProgressTasks++;
            }
        }

        // 6. Instantiate and return the main Record response
        return new EmployeeDashboardResponse(
                employeeName,
                departmentName,
                kpiPerformance,
                (long) tasks.size(),
                completedTasks,
                inProgressTasks,
                kpiDTOs,
                objectiveDTOs,
                taskDTOs
        );
    }

        private BigDecimal calculateProgress(
                BigDecimal actualValue,
                BigDecimal targetValue,
                KPI kpi
        ) {
        if (actualValue == null
                || targetValue == null
                || targetValue.compareTo(BigDecimal.ZERO) <= 0) {
                return BigDecimal.ZERO;
        }

        BigDecimal progress;

        if (kpi.getDirection() == null) {
                return BigDecimal.ZERO;
        }

        switch (kpi.getDirection()) {

                case HIGHER_IS_BETTER:
                progress = actualValue
                        .multiply(BigDecimal.valueOf(100))
                        .divide(targetValue, 2, RoundingMode.HALF_UP);
                break;

                case LOWER_IS_BETTER:
                if (actualValue.compareTo(BigDecimal.ZERO) == 0) {
                        progress = BigDecimal.valueOf(100);
                } else {
                        progress = targetValue
                                .multiply(BigDecimal.valueOf(100))
                                .divide(actualValue, 2, RoundingMode.HALF_UP);
                }
                break;

                default:
                return BigDecimal.ZERO;
        }

        return progress.min(BigDecimal.valueOf(100));
        }

        private BigDecimal calculateObjectiveProgress(
                List<KPI> departmentKpis,
                Map<UUID, BigDecimal> kpiProgressMap,
                UUID objectiveId
        ) {
        BigDecimal totalProgress = BigDecimal.ZERO;
        int count = 0;

        for (KPI kpi : departmentKpis) {

                if (kpi.getObjective() == null
                        || !kpi.getObjective().getId().equals(objectiveId)) {
                continue;
                }

                BigDecimal progress = kpiProgressMap.get(kpi.getId());

                if (progress != null) {
                totalProgress = totalProgress.add(progress);
                count++;
                }
        }

        if (count == 0) {
                return BigDecimal.ZERO;
        }

        return totalProgress.divide(
                BigDecimal.valueOf(count),
                2,
                RoundingMode.HALF_UP
        );
        }
}