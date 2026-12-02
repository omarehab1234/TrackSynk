package com.yourapp.dto.employee;

import java.math.BigDecimal;
import java.util.UUID;
public record EmployeeKpiDTO(
    UUID id,
    String kpiName,
    BigDecimal actualValue,
    BigDecimal targetValue,
    String unit,
    BigDecimal progress
) {}