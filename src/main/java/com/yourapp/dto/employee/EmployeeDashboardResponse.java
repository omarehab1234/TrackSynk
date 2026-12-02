package com.yourapp.dto.employee;

import java.math.BigDecimal;
import java.util.List;
public class EmployeeDashboardResponse {

    private String employeeName;
    private String departmentName;

    private BigDecimal kpiPerformance;

    private long totalTasks;
    private long completedTasks;
    private long inProgressTasks;

    private List<EmployeeKpiDTO> kpis;

    private List<EmployeeObjectiveDTO> departmentObjectives;

    private List<EmployeeTaskDTO> tasks;

    // private EmployeeFeedbackDTO latestFeedback;
}