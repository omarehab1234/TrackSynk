package com.yourapp.repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.yourapp.model.entity.Task;
import com.yourapp.model.enums.TaskStatus;

// @Repository
public interface TaskRepository extends JpaRepository<Task, UUID> {

    @EntityGraph(attributePaths = {"assignedUsers", "createdBy", "kpi"})
    Optional<Task> findByIdAndTenantId(UUID id, UUID tenantId);

    long countByTenantIdAndDueDateBeforeAndStatusNotIn(
            UUID tenantId,
            LocalDate today,
            List<TaskStatus> statuses
    );

    @EntityGraph(attributePaths = {"assignedUsers", "createdBy", "kpi"})
    List<Task> findAllByTenantIdOrderByDueDateAsc(UUID tenantId);

    @EntityGraph(attributePaths = {"assignedUsers", "createdBy", "kpi"})
    List<Task> findByTenantIdAndAssignedUsersIdOrderByDueDateAsc(UUID tenantId, UUID userId);

    List<Task> findAllByTenantIdAndDueDateBeforeAndStatusNotIn(
            UUID tenantId,
            LocalDate today,
            List<TaskStatus> statuses
    );

    List<Task> findByTenantIdAndAssignedUsersIdAndDueDateBeforeAndStatusNot(
            UUID tenantId,
            UUID userId,
            LocalDate today,
            TaskStatus status
    );

    @EntityGraph(attributePaths = {"assignedUsers", "createdBy", "kpi"})
    @Query("""
            select distinct t from Task t
            join t.assignedUsers u
            where t.tenantId = :tenantId
              and u.department.id = :departmentId
            order by t.dueDate asc
            """)
    List<Task> findByDepartment(
            @Param("tenantId") UUID tenantId,
            @Param("departmentId") UUID departmentId
    );

    long countByTenantIdAndStatus(UUID tenantId, TaskStatus status);

    List<Task> findAllByTenantIdAndAssignedUsers_Id(
        UUID tenantId,
        UUID userId
    );

    Optional<Task> findByIdAndTenantIdAndAssignedUsers_Id(
        UUID taskId,
        UUID tenantId,
        UUID userId
    );

    long countByTenantIdAndAssignedUsers_Id(
        UUID tenantId,
        UUID userId
    );

    long countByTenantIdAndAssignedUsers_IdAndStatus(
        UUID tenantId,
        UUID userId,
        TaskStatus status
    );

}