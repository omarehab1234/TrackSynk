package com.yourapp.dto.team;
import java.util.UUID;
public record TeamMemberDTO (

    UUID id,
    String name,
    String email,
    String role
) {
}