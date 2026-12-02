package com.yourapp.dto.employee;

import java.math.BigDecimal;
import java.util.List;

public record  EmployeeDashboardResponse (

    String employeeName,
    String departmentName,

    BigDecimal kpiPerformance,

    long totalTasks,
    long completedTasks,
    long inProgressTasks,

    List<EmployeeKpiDTO> kpis,

    List<EmployeeObjectiveDTO> departmentObjectives,

    List<EmployeeTaskDTO> tasks
    
){
}