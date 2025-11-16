package tn.helpdesk_platform.exceptions;

public class TicketNotFoundException extends HelpdeskException {
    public TicketNotFoundException(Long id) {
        super("Ticket not found with id: " + id);
    }
}