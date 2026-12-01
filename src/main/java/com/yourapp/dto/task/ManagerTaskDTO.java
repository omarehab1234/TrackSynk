package com.yourapp.dto.task;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import com.yourapp.model.enums.TaskStatus;

public record ManagerTaskDTO(
        UUID id,
        String title,
        String description,
        TaskStatus status,
        LocalDate dueDate,
        UUID kpiId,
        String kpiName,
        String createdByName,
        List<TaskAssigneeDTO> assignees
) {}