package com.itservicemanagement.dto;

import com.itservicemanagement.enums.Role;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record ProfileRoleChangeRequest(

        @NotNull(message = "Role is required")
        Role role,

        @NotBlank(message = "Admin code is required")
        String adminCode
) {
}