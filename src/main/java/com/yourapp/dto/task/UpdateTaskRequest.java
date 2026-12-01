package com.yourapp.dto.task;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import com.yourapp.model.enums.TaskStatus;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record UpdateTaskRequest(
        @NotBlank(message = "Task title is required")
        @Size(max = 200, message = "Task title must be at most 200 characters")
        String title,

        @Size(max = 2000, message = "Description must be at most 2000 characters")
        String description,

        @NotNull(message = "A department KPI is required")
        UUID kpiId,

        List<UUID> assigneeIds,

        LocalDate dueDate,

        @NotNull(message = "Task status is required")
        TaskStatus status
) {}