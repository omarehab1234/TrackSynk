package com.yourapp.dto.employee;

import java.time.LocalDate;
import java.util.UUID;

import com.yourapp.model.enums.TaskStatus;
public class EmployeeTaskDTO {

    private UUID id;
    private String title;
    private String description;

    private LocalDate dueDate;

    private TaskStatus status;
}
