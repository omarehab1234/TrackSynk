package com.yourapp.dto.employee;

import java.math.BigDecimal;
import java.util.UUID;
public class EmployeeKpiDTO {

    private UUID id;
    private String kpiName;

    private BigDecimal actualValue;
    private BigDecimal targetValue;
    private String unit;

    private BigDecimal progress;
}