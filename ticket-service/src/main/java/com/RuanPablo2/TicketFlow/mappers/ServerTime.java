package com.RuanPablo2.TicketFlow.mappers;

import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;

final class ServerTime {

    private ServerTime() {
    }

    static Instant toInstant(LocalDateTime dateTime) {
        return dateTime == null ? null : dateTime.atZone(ZoneId.systemDefault()).toInstant();
    }
}
