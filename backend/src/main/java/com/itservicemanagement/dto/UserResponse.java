package com.itservicemanagement.dto;

import java.time.LocalDateTime;

public record UserResponse(

        Long id,

        String name,

        String email,

        String mobileNumber,

        String role,

        LocalDateTime createdAt
) {
}