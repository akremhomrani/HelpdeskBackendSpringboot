package tn.helpdesk_platform.exceptions;

public class UserNotFoundException extends HelpdeskException {
    public UserNotFoundException(String email) {
        super("User not found with email: " + email);
    }
}