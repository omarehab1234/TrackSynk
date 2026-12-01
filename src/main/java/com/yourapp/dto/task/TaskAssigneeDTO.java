package com.yourapp.dto.task;

import java.util.UUID;

public record TaskAssigneeDTO(
        UUID id,
        String name,
        String email
) {}