package com.itservicemanagement.dto;

import jakarta.validation.constraints.NotBlank;

public record ProfileVerifyOtpRequest(

        @NotBlank(message = "OTP cannot be empty")
        String otp

) {}