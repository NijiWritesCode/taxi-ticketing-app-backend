package com.busgo.ticket.dto;

import java.util.UUID;

public record TicketValidationResult(
    boolean isValid,
    UUID ticketId,
    String message
) {
    public static TicketValidationResult valid(com.busgo.ticket.domain.Ticket ticket, com.busgo.booking.domain.Booking booking) {
        return new TicketValidationResult(true, ticket.getId(), "Valid");
    }
    public static TicketValidationResult invalid(String message) {
        return new TicketValidationResult(false, null, message);
    }
}
