package com.yourapp.repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.yourapp.model.entity.Objective;
import com.yourapp.model.enums.ObjectiveStatus;
import com.yourapp.model.enums.Role;

// @Repository
public interface ObjectiveRepository extends JpaRepository<Objective, UUID> {
    // Get all top-level company objectives
    @EntityGraph(attributePaths = {"department", "createdBy"})
    List<Objective> findAllByTenantIdAndParentObjectiveIsNull(UUID tenantId);

    // Get all sub-objectives of a parent objective
    @EntityGraph(attributePaths = {"department", "createdBy"})
    List<Objective> findAllByTenantIdAndParentObjective_Id(UUID tenantId, UUID parentId);

    // Check whether an objective has sub-objectives
    boolean existsByTenantIdAndParentObjective_Id(UUID tenantId, UUID parentId);

    List<Objective> findByTenantId(UUID tenantId);

    boolean existsByTenantIdAndDepartment_Id(UUID tenantId, UUID departmentId);

    // Safe single lookup (edit, archive, delete): only within the tenant
    Optional<Objective> findByIdAndTenantId(UUID id, UUID tenantId);

    long countByTenantIdAndStatus(UUID tenantId, ObjectiveStatus status);

    // Yes/no check that an objective belongs to the tenant, without loading it
    boolean existsByIdAndTenantId(UUID id, UUID tenantId);

    // All objectives of the company. department and createdBy are LAZY, so load them here.
    @EntityGraph(attributePaths = {"department", "createdBy"})
    List<Objective> findAllByTenantIdOrderByStartDateAsc(UUID tenantId);

    // Company-wide objectives (department is null) plus one department's own objectives
    @Query("""
            select o from Objective o
            where o.tenantId = :tenantId
              and (o.department is null or o.department.id = :departmentId)
            order by o.startDate asc
            """)
    List<Objective> findVisibleToDepartment(@Param("tenantId") UUID tenantId,
                                            @Param("departmentId") UUID departmentId);

    List<Objective> findByTenantIdAndDepartmentIdAndParentObjectiveIsNotNull(UUID tenantId, UUID departmentId);

    List<Objective> findByTenantIdAndParentObjectiveIsNull(UUID tenantId);

    @Query("""
    SELECT DISTINCT o
    FROM Objective o
    JOIN Objective child ON child.parentObjective = o
    WHERE o.tenantId = :tenantId
      AND o.parentObjective IS NULL
      AND child.department.id = :departmentId
    """)
    List<Objective> findAssignedCompanyObjectivesByDepartment(
            @Param("tenantId") UUID tenantId,
            @Param("departmentId") UUID departmentId
    );
    @Query("""
    SELECT o
    FROM Objective o
    WHERE o.tenantId = :tenantId
      AND o.department.id = :departmentId
      AND o.createdBy.role = :role
    """)
    List<Objective> findDepartmentObjectivesByRole(
            @Param("tenantId") UUID tenantId,
            @Param("departmentId") UUID departmentId,
            @Param("role") Role role
    );
}