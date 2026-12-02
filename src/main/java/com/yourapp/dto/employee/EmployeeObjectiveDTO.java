package com.yourapp.dto.employee;

import java.math.BigDecimal;
import java.util.UUID;
public record EmployeeObjectiveDTO(
    UUID id,
    String title,
    String description,
    String status,
    BigDecimal progress
) {}