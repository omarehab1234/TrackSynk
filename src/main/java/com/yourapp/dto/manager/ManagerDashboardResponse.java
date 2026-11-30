package com.yourapp.dto.manager;
import java.util.List;

import com.yourapp.dto.objective.ObjectiveDTO;
import com.yourapp.dto.team.TeamMemberDTO;

public record ManagerDashboardResponse(

    String managerName,
    String departmentName,

    List<ObjectiveDTO> companyObjectives,
    List<ObjectiveDTO> departmentObjectives,

    // Add the list of KPIs and team members
    List<ManagerKpiDTO> kpis,
    List<TeamMemberDTO> teamMembers,

    int teamMembersCount,
    int departmentObjectivesCount,
    long activeKpisCount,
    long needsAttentionCount
) {}