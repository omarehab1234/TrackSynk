package com.yourapp.dto.objective;
import java.time.LocalDate;
import java.util.UUID;

import com.yourapp.model.enums.ObjectiveStatus;
public record ObjectiveDTO(

    UUID id,
    String title,
    String description,

    LocalDate startDate,
    LocalDate endDate,

    ObjectiveStatus status,
    UUID parentObjectiveId,
    String parentObjectiveTitle
) {}


