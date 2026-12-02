package com.yourapp.dto.employee;

import java.time.LocalDate;
import java.util.UUID;

import com.yourapp.model.enums.TaskStatus;
public record EmployeeTaskDTO (

    UUID id,
    String title,
    String description,

    LocalDate dueDate,

    TaskStatus status
){}
