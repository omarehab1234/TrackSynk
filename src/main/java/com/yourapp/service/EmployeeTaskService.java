package com.yourapp.service;

import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.yourapp.model.entity.Task;
import com.yourapp.model.enums.TaskStatus;
import com.yourapp.repository.TaskRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class EmployeeTaskService {

    private final TaskRepository taskRepository;

    @Transactional
    public void updateTaskStatus(
            UUID taskId,
            UUID tenantId,
            UUID userId,
            TaskStatus newStatus) {

        Task task = taskRepository
            .findByIdAndTenantIdAndAssignedUsers_Id(
                taskId,
                tenantId,
                userId
            )
            .orElseThrow(() ->
                new RuntimeException(
                    "Task not found or you are not assigned to it."
                )
            );

        TaskStatus currentStatus = task.getStatus();

        boolean validTransition =
            (currentStatus == TaskStatus.TODO
                && newStatus == TaskStatus.IN_PROGRESS)

            || (currentStatus == TaskStatus.IN_PROGRESS
                && newStatus == TaskStatus.DONE)

            || (currentStatus == TaskStatus.IN_PROGRESS
                && newStatus == TaskStatus.BLOCKED)

            || (currentStatus == TaskStatus.BLOCKED
                && newStatus == TaskStatus.IN_PROGRESS);

        if (!validTransition) {
            throw new IllegalArgumentException(
                "Invalid task status transition."
            );
        }

        task.setStatus(newStatus);

        taskRepository.save(task);
    }
}