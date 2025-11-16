package tn.helpdesk_platform.model;

public enum Permission {
    // Admin permissions
    ADD_USER,
    EDIT_USER,
    ADD_CATEGORY,
    DELETE_CATEGORY,
    ADD_ROLE,
    DELETE_ROLE,
    EDIT_ROLE_PERMISSIONS,
    EDIT_USER_PERMISSIONS,
    VIEW_ALL_TICKETS,
    VIEW_ALL_USERS,
    ACTIVATE_USER,
    DEACTIVATE_USER,

    // Client permissions
    CREATE_TICKET,
    VIEW_TICKET_DETAIL,

    // Support permissions
    ACCEPT_TICKET,
    EDIT_TICKET,

    // Developer permissions
    ACCEPT_TICKET_SUPPORT
}