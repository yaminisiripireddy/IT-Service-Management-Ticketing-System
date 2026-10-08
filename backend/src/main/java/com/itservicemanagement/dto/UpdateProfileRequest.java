package com.itservicemanagement.dto;

import jakarta.validation.constraints.NotBlank;

public record UpdateProfileRequest(

        @NotBlank(message = "Name cannot be empty")
        String name,

        @NotBlank(message = "Mobile number cannot be empty")
        String mobileNumber,

        @NotBlank(message = "Email cannot be empty")
        String email

) {}