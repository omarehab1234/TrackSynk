
package com.yourapp.controller;

import java.util.UUID;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import com.yourapp.model.enums.TaskStatus;
import com.yourapp.security.CustomUserDetails;
import com.yourapp.service.TaskService;

@Controller
@RequestMapping("/employee")
public class EmployeeTaskController {

    private final TaskService taskService;

    public EmployeeTaskController(TaskService taskService) {
        this.taskService = taskService;
    }

    @PostMapping("/tasks/{id}/status")
    public String updateTaskStatus(
            @PathVariable UUID id,
            @RequestParam TaskStatus status,
            @AuthenticationPrincipal CustomUserDetails userDetails,
            RedirectAttributes redirectAttributes
    ) {

        try {

            taskService.updateEmployeeTaskStatus(
                    userDetails.getTenantId(),
                    userDetails.getUserId(),
                    id,
                    status
            );

            redirectAttributes.addFlashAttribute(
                    "successMessage",
                    "Task status updated successfully."
            );

        } catch (IllegalStateException | IllegalArgumentException ex) {

            redirectAttributes.addFlashAttribute(
                    "errorMessage",
                    ex.getMessage()
            );

        } catch (jakarta.persistence.EntityNotFoundException ex) {

            redirectAttributes.addFlashAttribute(
                    "errorMessage",
                    "Task not found or you are not authorized to update it."
            );
        }

        return "redirect:/employee/dashboard";
    }
}
