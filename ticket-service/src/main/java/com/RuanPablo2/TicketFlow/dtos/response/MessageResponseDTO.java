package com.RuanPablo2.TicketFlow.dtos.response;

import java.time.Instant;

public record MessageResponseDTO(
        Long id,
        String content,
        boolean internalNote,
        UserSummaryDTO sender,
        Instant createdAt
) {}