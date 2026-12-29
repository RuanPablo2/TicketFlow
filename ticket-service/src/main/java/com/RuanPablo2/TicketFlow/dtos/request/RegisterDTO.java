package com.RuanPablo2.TicketFlow.dtos.request;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record RegisterDTO(
        @NotBlank(message = "Name is required")
        @Size(max = 255, message = "The name must be at most 255 characters long")
        String name,

        @NotBlank(message = "Email is required")
        @Email(message = "Invalid email format")
        @Size(max = 255, message = "The email must be at most 255 characters long")
        String email,

        @NotBlank(message = "Password is required")
        @Size(min = 6, max = 72, message = "The password must be between 6 and 72 characters long")
        String password
) {}
