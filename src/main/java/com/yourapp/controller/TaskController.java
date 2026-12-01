package com.yourapp.controller;

import java.util.UUID;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;

import com.yourapp.dto.task.CreateTaskRequest;
import com.yourapp.dto.task.ManagerTaskDTO;
import com.yourapp.dto.task.UpdateTaskRequest;
import com.yourapp.dto.task.UpdateTaskStatusRequest;
import com.yourapp.service.TaskService;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@Controller
@RequestMapping("/manager/tasks/api")
@PreAuthorize("hasRole('DEPARTMENT_MANAGER')")
@RequiredArgsConstructor
public class TaskController {

    private final TaskService taskService;

    @PostMapping("/assign")
    public ResponseEntity<ManagerTaskDTO> assignTask(
            @Valid @RequestBody CreateTaskRequest request) {
        ManagerTaskDTO created = taskService.assignTask(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }

    @PatchMapping("/{taskId}/status")
    public ResponseEntity<ManagerTaskDTO> updateTaskStatus(
            @PathVariable UUID taskId,
            @Valid @RequestBody UpdateTaskStatusRequest request) {
        ManagerTaskDTO updated = taskService.updateTaskStatus(taskId, request);
        return ResponseEntity.ok(updated);
    }

    @PutMapping("/{taskId}")
    public ResponseEntity<ManagerTaskDTO> updateTask(
            @PathVariable UUID taskId,
            @Valid @RequestBody UpdateTaskRequest request) {
        ManagerTaskDTO updated = taskService.updateTask(taskId, request);
        return ResponseEntity.ok(updated);
    }
}