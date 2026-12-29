package com.RuanPablo2.TicketFlow.dtos.request;

import com.RuanPablo2.TicketFlow.entity.enums.TicketCategory;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record TicketRequestDTO(
        @NotBlank(message = "Title is required")
        @Size(max = 255, message = "The title must be at most 255 characters long")
        String title,

        @NotBlank(message = "Description is required")
        String description,

        @NotNull(message = "Category is required")
        TicketCategory category
) {}