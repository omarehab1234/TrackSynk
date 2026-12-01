package com.yourapp.service;

import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.yourapp.dto.manager.ManagerDashboardResponse;
import com.yourapp.dto.manager.ManagerKpiDTO;
import com.yourapp.dto.objective.ObjectiveDTO;
import com.yourapp.dto.task.CreateTaskRequest;
import com.yourapp.dto.task.ManagerTaskDTO;
import com.yourapp.dto.task.TaskAssigneeDTO;
import com.yourapp.dto.task.UpdateTaskRequest;
import com.yourapp.dto.team.TeamMemberDTO;
import com.yourapp.model.entity.Department;
import com.yourapp.model.entity.KPI;
import com.yourapp.model.entity.Objective;
import com.yourapp.model.entity.Task;
import com.yourapp.model.entity.User;
import com.yourapp.model.enums.KPIStatus;
import com.yourapp.model.enums.Role;
import com.yourapp.model.enums.TaskStatus;
import com.yourapp.model.enums.UserStatus;
import com.yourapp.repository.KpiRepository;
import com.yourapp.repository.ObjectiveRepository;
import com.yourapp.repository.TaskRepository;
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
    private final TaskRepository taskRepository;

    public ManagerDashboardResponse getDashboard() {

        CustomUserDetails principal = getCurrentUser();
        User manager = getAuthenticatedManager(principal);
        Department department = requireDepartment(manager);

        UUID tenantId = principal.getTenantId();
        UUID departmentId = department.getId();

        List<Objective> companyObjectives =
                getCompanyObjectives(tenantId, departmentId);

        List<Objective> departmentObjectives =
                getDepartmentObjectives(tenantId, departmentId);

        List<Task> departmentTasks =
                getDepartmentTasks(tenantId, departmentId);

        List<KPI> kpis =
                getDepartmentKpis(tenantId, departmentId);

        List<User> teamMembers =
                getTeamMembers(tenantId, departmentId);

        return buildDashboardResponse(
                manager,
                department,
                companyObjectives,
                departmentObjectives,
                departmentTasks,
                kpis,
                teamMembers
        );
    }

    @Transactional
    public ManagerTaskDTO assignTaskToEmployees(CreateTaskRequest request) {

        CustomUserDetails principal = getCurrentUser();
        User manager = getAuthenticatedManager(principal);
        Department department = requireDepartment(manager);

        UUID tenantId = principal.getTenantId();
        UUID departmentId = department.getId();

        KPI kpi = validateDepartmentKpi(request.kpiId(), tenantId, departmentId);
        Set<User> assignees = resolveDepartmentAssignees(
                request.assigneeIds(),
                tenantId,
                departmentId
        );

        Task task = new Task();
        task.setTenantId(tenantId);
        task.setTitle(request.title().trim());
        task.setDescription(normalizeDescription(request.description()));
        task.setDueDate(request.dueDate());
        task.setKpi(kpi);
        task.setStatus(TaskStatus.TODO);
        task.setCreatedBy(manager);
        task.setAssignedUsers(assignees);

        Task savedTask = taskRepository.save(task);
        return mapTask(savedTask);
    }

    @Transactional
    public ManagerTaskDTO updateTask(UUID taskId, UpdateTaskRequest request) {

        if (taskId == null) {
            throw new IllegalArgumentException("Task ID is required");
        }
        if (request.status() == null) {
            throw new IllegalArgumentException("Task status is required");
        }

        CustomUserDetails principal = getCurrentUser();
        User manager = getAuthenticatedManager(principal);
        Department department = requireDepartment(manager);

        UUID tenantId = principal.getTenantId();
        UUID departmentId = department.getId();

        Task task = taskRepository
                .findByIdAndTenantId(taskId, tenantId)
                .orElseThrow(() -> new EntityNotFoundException("Task not found"));

        verifyTaskBelongsToDepartment(task, manager, departmentId);

        KPI kpi = validateDepartmentKpi(request.kpiId(), tenantId, departmentId);
        Set<User> assignees = resolveDepartmentAssignees(
                request.assigneeIds(),
                tenantId,
                departmentId
        );

        task.setTitle(request.title().trim());
        task.setDescription(normalizeDescription(request.description()));
        task.setDueDate(request.dueDate());
        task.setKpi(kpi);
        task.setStatus(request.status());
        task.setAssignedUsers(assignees);

        Task savedTask = taskRepository.save(task);
        return mapTask(savedTask);
    }

    @Transactional
    public ManagerTaskDTO updateTaskStatus(UUID taskId, TaskStatus newStatus) {

        if (taskId == null) {
            throw new IllegalArgumentException("Task ID is required");
        }
        if (newStatus == null) {
            throw new IllegalArgumentException("Status is required");
        }

        CustomUserDetails principal = getCurrentUser();
        User manager = getAuthenticatedManager(principal);
        Department department = requireDepartment(manager);

        UUID tenantId = principal.getTenantId();
        UUID departmentId = department.getId();

        Task task = taskRepository
                .findByIdAndTenantId(taskId, tenantId)
                .orElseThrow(() -> new EntityNotFoundException("Task not found"));

        verifyTaskBelongsToDepartment(task, manager, departmentId);

        // Ensure existing task still has a valid KPI in this department
        KPI currentKpi = task.getKpi();
        if (currentKpi == null) {
            throw new IllegalArgumentException("Task must be linked to a valid department KPI");
        }
        validateDepartmentKpi(currentKpi.getId(), tenantId, departmentId);

        task.setStatus(newStatus);
        Task savedTask = taskRepository.save(task);
        return mapTask(savedTask);
    }

    public List<ManagerTaskDTO> getDepartmentTasksForCurrentManager() {
        CustomUserDetails principal = getCurrentUser();
        User manager = getAuthenticatedManager(principal);
        Department department = requireDepartment(manager);

        return getDepartmentTasks(principal.getTenantId(), department.getId())
                .stream()
                .map(this::mapTask)
                .toList();
    }

    private KPI validateDepartmentKpi(UUID kpiId, UUID tenantId, UUID departmentId) {
        if (kpiId == null) {
            throw new IllegalArgumentException("A department KPI is required");
        }

        KPI kpi = kpiRepository.findById(kpiId)
                .orElseThrow(() -> new EntityNotFoundException("KPI not found: " + kpiId));

        if (!tenantId.equals(kpi.getTenantId())) {
            throw new IllegalArgumentException("KPI does not belong to your company");
        }

        Objective objective = kpi.getObjective();
        Department kpiDepartment = objective != null ? objective.getDepartment() : null;

        if (kpiDepartment == null || !departmentId.equals(kpiDepartment.getId())) {
            throw new IllegalArgumentException(
                    "KPI does not belong to your department"
            );
        }

        return kpi;
    }

    private Set<User> resolveDepartmentAssignees(
            List<UUID> assigneeIds,
            UUID tenantId,
            UUID departmentId) {

        if (assigneeIds == null || assigneeIds.isEmpty()) {
            throw new IllegalArgumentException("At least one employee must be selected");
        }

        Set<UUID> uniqueAssigneeIds = new HashSet<>(assigneeIds);
        Set<User> assignees = new HashSet<>();

        for (UUID assigneeId : uniqueAssigneeIds) {
            User employee = userRepository
                    .findByIdAndTenantId(assigneeId, tenantId)
                    .orElseThrow(() -> new EntityNotFoundException(
                            "Employee not found in company: " + assigneeId
                    ));

            if (employee.getRole() != Role.EMPLOYEE) {
                throw new IllegalArgumentException(
                        "Tasks can only be assigned to employees: " + employee.getEmail()
                );
            }

            if (employee.getStatus() != UserStatus.ACTIVE) {
                throw new IllegalArgumentException(
                        "Cannot assign tasks to inactive user: " + employee.getEmail()
                );
            }

            if (employee.getDepartment() == null
                    || !departmentId.equals(employee.getDepartment().getId())) {
                throw new IllegalArgumentException(
                        "Employee does not belong to your department: " + employee.getEmail()
                );
            }

            assignees.add(employee);
        }

        return assignees;
    }

    private void verifyTaskBelongsToDepartment(
            Task task,
            User manager,
            UUID departmentId) {

        boolean createdByManager = task.getCreatedBy() != null
                && manager.getId().equals(task.getCreatedBy().getId());

        boolean hasDepartmentAssignee = task.getAssignedUsers() != null
                && task.getAssignedUsers().stream()
                        .anyMatch(u -> u.getDepartment() != null
                                && departmentId.equals(u.getDepartment().getId()));

        if (!createdByManager && !hasDepartmentAssignee) {
            throw new IllegalArgumentException(
                    "Task does not belong to your department"
            );
        }
    }

    private String normalizeDescription(String description) {
        return description != null && !description.isBlank()
                ? description.trim()
                : null;
    }

    private CustomUserDetails getCurrentUser() {
        return (CustomUserDetails) SecurityContextHolder
                .getContext()
                .getAuthentication()
                .getPrincipal();
    }

    private User getAuthenticatedManager(CustomUserDetails principal) {
        User user = userRepository
                .findByIdAndTenantId(
                        principal.getUserId(),
                        principal.getTenantId()
                )
                .orElseThrow(() ->
                        new EntityNotFoundException("Manager not found")
                );

        if (user.getRole() != Role.DEPARTMENT_MANAGER) {
            throw new IllegalStateException("User is not a department manager");
        }

        return user;
    }

    private Department requireDepartment(User manager) {
        Department department = manager.getDepartment();
        if (department == null) {
            throw new IllegalStateException(
                    "Manager is not assigned to a department"
            );
        }
        return department;
    }

    private List<Objective> getCompanyObjectives(UUID tenantId, UUID departmentId) {
        return objectiveRepository
                .findAssignedCompanyObjectivesByDepartment(
                        tenantId,
                        departmentId
                );
    }

        private List<Objective> getDepartmentObjectives(
                UUID tenantId,
                UUID departmentId) {
        if (departmentId == null) {
                return List.of();
        }
                return objectiveRepository.findDepartmentObjectivesByRole(
                tenantId,
                departmentId,
                Role.DEPARTMENT_MANAGER
        );
        }

    private List<Task> getDepartmentTasks(
            UUID tenantId,
            UUID departmentId) {
        return taskRepository.findByDepartment(tenantId, departmentId);
    }

    private List<KPI> getDepartmentKpis(
            UUID tenantId,
            UUID departmentId) {
        return kpiRepository
                .findByTenantIdAndObjectiveDepartmentId(
                        tenantId,
                        departmentId
                );
    }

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

    private ManagerDashboardResponse buildDashboardResponse(
            User manager,
            Department department,
            List<Objective> companyObjectives,
            List<Objective> departmentObjectives,
            List<Task> departmentTasks,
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

                departmentTasks.stream()
                        .map(this::mapTask)
                        .toList(),

                kpis.stream()
                        .map(this::mapKpi)
                        .toList(),

                teamMembers.stream()
                        .map(this::mapTeamMember)
                        .toList(),

                teamMembers.size(),
                departmentObjectives.size(),
                departmentTasks.size(),
                activeKpisCount,
                kpis.size() - activeKpisCount
        );
    }

    private long countActiveKpis(List<KPI> kpis) {
        return kpis.stream()
                .filter(kpi -> kpi.getStatus() == KPIStatus.ACTIVE)
                .count();
    }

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

    private ManagerTaskDTO mapTask(Task task) {
        List<TaskAssigneeDTO> assignees = task.getAssignedUsers() == null
                ? List.of()
                : task.getAssignedUsers().stream()
                        .sorted(Comparator.comparing(
                                User::getFirstName,
                                Comparator.nullsLast(String::compareToIgnoreCase)
                        ))
                        .map(u -> new TaskAssigneeDTO(
                                u.getId(),
                                buildFullName(u),
                                u.getEmail()
                        ))
                        .toList();

        String creatorName = task.getCreatedBy() != null
                ? buildFullName(task.getCreatedBy())
                : null;

        KPI kpi = task.getKpi();

        return new ManagerTaskDTO(
                task.getId(),
                task.getTitle(),
                task.getDescription(),
                task.getStatus(),
                task.getDueDate(),
                kpi != null ? kpi.getId() : null,
                kpi != null ? kpi.getName() : null,
                creatorName,
                assignees
        );
    }

    private String buildFullName(User user) {
        String first = user.getFirstName() != null ? user.getFirstName().trim() : "";
        String last = user.getLastName() != null ? user.getLastName().trim() : "";
        String full = (first + " " + last).trim();
        return full.isEmpty() ? user.getEmail() : full;
    }

    private ManagerKpiDTO mapKpi(KPI kpi) {
        return new ManagerKpiDTO(
                kpi.getId(),
                kpi.getName(),
                kpi.getObjective().getTitle(),
                kpi.getOwner().getFirstName(),
                kpi.getTargetValue(),
                kpi.getDirection().name(),
                kpi.getFrequency().name(),
                kpi.getStatus().name()
        );
    }

    private TeamMemberDTO mapTeamMember(User user) {
        return new TeamMemberDTO(
                user.getId(),
                user.getFirstName(),
                user.getEmail(),
                user.getRole() != null ? user.getRole().name() : ""
        );
    }
}