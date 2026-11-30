package com.yourapp.dto.manager;
import java.math.BigDecimal;
import java.util.UUID;
public record ManagerKpiDTO(

    UUID id,
    String name,
    String objectiveName,
    String ownerName,


    BigDecimal targetValue,
    // BigDecimal actualValue,

    // String measurementUnit,
    String direction,
    String reportingFrequency,
    String status
) {}
