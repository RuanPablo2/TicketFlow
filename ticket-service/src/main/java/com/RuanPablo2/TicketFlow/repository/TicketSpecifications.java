package com.RuanPablo2.TicketFlow.repository;

import com.RuanPablo2.TicketFlow.entity.Ticket;
import com.RuanPablo2.TicketFlow.entity.enums.TicketCategory;
import com.RuanPablo2.TicketFlow.entity.enums.TicketPriority;
import com.RuanPablo2.TicketFlow.entity.enums.TicketStatus;
import org.springframework.data.jpa.domain.Specification;

public final class TicketSpecifications {

    private TicketSpecifications() {
    }

    public static Specification<Ticket> matches(TicketCategory category, TicketPriority priority, boolean includeResolved) {
        return hasValue("category", category)
                .and(hasValue("priority", priority))
                .and(includeResolved ? all() : isNotResolved());
    }

    public static Specification<Ticket> openedBy(Long clientId) {
        return (root, query, builder) -> builder.equal(root.get("client").get("id"), clientId);
    }

    public static Specification<Ticket> assignedTo(Long supportId) {
        return (root, query, builder) -> builder.equal(root.get("assignedSupport").get("id"), supportId);
    }

    private static Specification<Ticket> hasValue(String attribute, Object value) {
        return value == null ? all() : (root, query, builder) -> builder.equal(root.get(attribute), value);
    }

    private static Specification<Ticket> isNotResolved() {
        return (root, query, builder) -> builder.notEqual(root.get("status"), TicketStatus.RESOLVED);
    }

    private static Specification<Ticket> all() {
        return (root, query, builder) -> builder.conjunction();
    }
}
