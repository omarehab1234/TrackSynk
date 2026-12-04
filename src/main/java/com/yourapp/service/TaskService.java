package com.yourapp.service;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.yourapp.dto.task.CreateTaskRequest;
import com.yourapp.dto.task.ManagerTaskDTO;
import com.yourapp.dto.task.TaskAssigneeDTO;
import com.yourapp.dto.task.UpdateTaskRequest;
import com.yourapp.dto.task.UpdateTaskStatusRequest;
import com.yourapp.model.entity.Department;
import com.yourapp.model.entity.KPI;
import com.yourapp.model.entity.Task;
import com.yourapp.model.entity.User;
import com.yourapp.model.enums.Role;
import com.yourapp.model.enums.TaskStatus;
import com.yourapp.repository.KpiRepository;
import com.yourapp.repository.TaskRepository;
import com.yourapp.repository.UserRepository;
import com.yourapp.security.CustomUserDetails;

import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class TaskService {

    private final TaskRepository taskRepository;
    private final KpiRepository kpiRepository;
    private final UserRepository userRepository;

    private User resolveAuthenticatedManager() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !auth.isAuthenticated() || auth.getPrincipal() == null) {
            throw new AccessDeniedException("Unauthenticated user");
        }

        Object principal = auth.getPrincipal();
        User manager;

        if (principal instanceof CustomUserDetails customUserDetails) {
            UUID userId = customUserDetails.getUserId();
            UUID tenantId = customUserDetails.getTenantId();
            if (userId != null && tenantId != null) {
                manager = userRepository.findByIdAndTenantId(userId, tenantId)
                        .orElseThrow(() -> new AccessDeniedException("Authenticated user not found in tenant"));
            } else {
                manager = userRepository.findByEmail(customUserDetails.getUsername())
                        .orElseThrow(() -> new AccessDeniedException("Authenticated user not found"));
            }
        } else if (principal instanceof UserDetails userDetails) {
            manager = userRepository.findByEmail(userDetails.getUsername())
                    .orElseThrow(() -> new AccessDeniedException("Authenticated user not found"));
        } else {
            manager = userRepository.findByEmail(auth.getName())
                    .orElseThrow(() -> new AccessDeniedException("Authenticated user not found"));
        }

        if (manager.getRole() != Role.DEPARTMENT_MANAGER) {
            throw new AccessDeniedException("Only department managers can manage department tasks");
        }

        UUID tenantId = manager.getTenantId();
        if (tenantId == null) {
            throw new IllegalStateException("Manager is not assigned to a tenant");
        }

        Department dept = manager.getDepartment();
        if (dept == null || dept.getId() == null) {
            throw new IllegalStateException("Manager is not assigned to a department");
        }

        if (dept.getTenantId() != null && !tenantId.equals(dept.getTenantId())) {
            throw new AccessDeniedException("Department belongs to a different tenant");
        }

        return manager;
    }

    private KPI resolveDepartmentKpi(UUID kpiId, UUID tenantId, UUID departmentId) {
        KPI kpi = kpiRepository.findByIdAndTenantId(kpiId, tenantId)
                .orElseThrow(() -> new IllegalArgumentException("KPI not found in your organization"));

        if (kpi.getObjective() == null
                || kpi.getObjective().getDepartment() == null
                || !departmentId.equals(kpi.getObjective().getDepartment().getId())) {
            throw new AccessDeniedException("Selected KPI does not belong to your department");
        }
        return kpi;
    }

    private Set<User> resolveDepartmentAssignees(List<UUID> assigneeIds, UUID tenantId, UUID departmentId) {
        if (assigneeIds == null || assigneeIds.isEmpty()) {
            throw new IllegalArgumentException("Select at least one employee");
        }

        Set<User> resolved = new LinkedHashSet<>();
        for (UUID assigneeId : assigneeIds) {
            if (assigneeId == null) continue;
            User user = userRepository.findByIdAndTenantId(assigneeId, tenantId)
                    .orElseThrow(() -> new IllegalArgumentException("Assignee not found in your organization"));

            if (user.getDepartment() == null || !departmentId.equals(user.getDepartment().getId())) {
                throw new AccessDeniedException("Cannot assign tasks to users outside your department");
            }
            resolved.add(user);
        }

        if (resolved.isEmpty()) {
            throw new IllegalArgumentException("Select at least one valid employee");
        }
        return resolved;
    }

    private Task resolveManagedTask(UUID taskId, UUID tenantId, UUID departmentId) {
        Task task = taskRepository.findByIdAndTenantId(taskId, tenantId)
                .orElseThrow(() -> new IllegalArgumentException("Task not found in your organization"));

        boolean belongsToDepartment = task.getAssignedUsers().stream()
                .anyMatch(u -> u.getDepartment() != null && departmentId.equals(u.getDepartment().getId()))
                || (task.getKpi() != null
                && task.getKpi().getObjective() != null
                && task.getKpi().getObjective().getDepartment() != null
                && departmentId.equals(task.getKpi().getObjective().getDepartment().getId()));

        if (!belongsToDepartment) {
            throw new AccessDeniedException("Task does not belong to your department");
        }
        return task;
    }

    @Transactional
    public ManagerTaskDTO assignTask(CreateTaskRequest request) {
        User manager = resolveAuthenticatedManager();
        UUID tenantId = manager.getTenantId();
        UUID departmentId = manager.getDepartment().getId();

        KPI kpi = resolveDepartmentKpi(request.kpiId(), tenantId, departmentId);
        Set<User> assignees = resolveDepartmentAssignees(request.assigneeIds(), tenantId, departmentId);

        Task task = new Task();
        task.setTenantId(tenantId);
        task.setTitle(request.title().trim());
        task.setDescription(request.description() != null ? request.description().trim() : null);
        task.setKpi(kpi);
        task.setAssignedUsers(assignees);
        task.setDueDate(request.dueDate());
        task.setStatus(TaskStatus.TODO);
        task.setCreatedBy(manager);

        Task saved = taskRepository.save(task);
        return toManagerTaskDTO(saved);
    }

    @Transactional
    public ManagerTaskDTO updateTaskStatus(UUID taskId, UpdateTaskStatusRequest request) {
        User manager = resolveAuthenticatedManager();
        Task task = resolveManagedTask(taskId, manager.getTenantId(), manager.getDepartment().getId());
        task.setStatus(request.status());
        Task saved = taskRepository.save(task);
        return toManagerTaskDTO(saved);
    }

    @Transactional
    public ManagerTaskDTO updateTask(UUID taskId, UpdateTaskRequest request) {
        User manager = resolveAuthenticatedManager();
        UUID tenantId = manager.getTenantId();
        UUID departmentId = manager.getDepartment().getId();

        Task task = resolveManagedTask(taskId, tenantId, departmentId);
        KPI kpi = resolveDepartmentKpi(request.kpiId(), tenantId, departmentId);

        task.setTitle(request.title().trim());
        if (request.description() != null) {
            task.setDescription(request.description().trim());
        }
        task.setKpi(kpi);
        task.setDueDate(request.dueDate());
        task.setStatus(request.status());

        if (request.assigneeIds() != null && !request.assigneeIds().isEmpty()) {
            task.setAssignedUsers(resolveDepartmentAssignees(request.assigneeIds(), tenantId, departmentId));
        }

        Task saved = taskRepository.save(task);
        return toManagerTaskDTO(saved);
    }

    public ManagerTaskDTO toManagerTaskDTO(Task task) {
        KPI kpi = task.getKpi();
        List<TaskAssigneeDTO> assignees = task.getAssignedUsers().stream()
                .map(u -> new TaskAssigneeDTO(u.getId(), u.getFirstName(), u.getEmail()))
                .toList();

        String createdByName = task.getCreatedBy() != null ? task.getCreatedBy().getFirstName() : null;

        return new ManagerTaskDTO(
                task.getId(),
                task.getTitle(),
                task.getDescription(),
                task.getStatus(),
                task.getDueDate(),
                kpi != null ? kpi.getId() : null,
                kpi != null ? kpi.getName() : null,
                createdByName,
                assignees
        );
    }
    
    @Transactional
    public void updateEmployeeTaskStatus(
            UUID tenantId,
            UUID employeeId,
            UUID taskId,
            TaskStatus newStatus
    ) {

        // 1. Validate requested status
        if (newStatus == null) {
            throw new IllegalArgumentException(
                    "Task status cannot be null"
            );
        }

        // 2. Fetch task belonging to this tenant
        // and assigned to this employee
        Task task = taskRepository
                .findByIdAndTenantIdAndAssignedUsers_Id(
                        taskId,
                        tenantId,
                        employeeId
                )
                .orElseThrow(() ->
                        new EntityNotFoundException(
                                "Task not found or not assigned to you"
                        )
                );

        // 3. Validate status transition
        TaskStatus currentStatus = task.getStatus();

        boolean validTransition = switch (currentStatus) {

            case TODO ->
                    newStatus == TaskStatus.IN_PROGRESS;

            case IN_PROGRESS ->
                    newStatus == TaskStatus.DONE
                    || newStatus == TaskStatus.BLOCKED;

            case BLOCKED ->
                    newStatus == TaskStatus.IN_PROGRESS;

            case DONE, CANCELLED -> false;
        };

        if (!validTransition) {
            throw new IllegalStateException(
                    "Cannot change task status from "
                    + currentStatus + " to " + newStatus
            );
        }

        // 4. Update and save
        task.setStatus(newStatus);

        taskRepository.save(task);
    }
}