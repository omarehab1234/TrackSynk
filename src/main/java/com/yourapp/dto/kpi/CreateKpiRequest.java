package com.yourapp.dto.kpi;

import java.math.BigDecimal;
import java.util.UUID;

import com.fasterxml.jackson.annotation.JsonAlias;
import com.yourapp.model.enums.KpiDirection;
import com.yourapp.model.enums.KpiFrequency;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record CreateKpiRequest(
    @NotBlank(message = "KPI name is required")
    @Size(max = 200, message = "KPI name must be at most 200 characters")
    String name,

    @Size(max = 2000, message = "Description must be at most 2000 characters")
    String description,

    @NotNull(message = "Target value is required")
    @DecimalMin(value = "0.0", inclusive = true, message = "Target value must be zero or positive")
    BigDecimal targetValue,

    @NotBlank(message = "Unit is required")
    @Size(max = 50, message = "Unit must be at most 50 characters")
    @JsonAlias("measurementUnit")
    String unit,

    KpiFrequency frequency,

    @NotNull(message = "Direction is required")
    KpiDirection direction,

    @NotNull(message = "Department objective is required")
    UUID objectiveId,

    UUID ownerId
) {}