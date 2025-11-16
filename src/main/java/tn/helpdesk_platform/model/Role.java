package tn.helpdesk_platform.model;

import java.util.EnumSet;
import java.util.Set;

public enum Role {
    ADMIN,
    TECH_SUPPORT,
    DEVELOPER,
    CLIENT;

    public Set<Permission> getDefaultPermissions() {
        switch (this) {
            case ADMIN:
                return EnumSet.of(
                        Permission.ADD_USER,
                        Permission.EDIT_USER,
                        Permission.ADD_CATEGORY,
                        Permission.DELETE_CATEGORY,
                        Permission.ADD_ROLE,
                        Permission.DELETE_ROLE,
                        Permission.EDIT_ROLE_PERMISSIONS,
                        Permission.EDIT_USER_PERMISSIONS,
                        Permission.VIEW_ALL_TICKETS,
                        Permission.VIEW_ALL_USERS,
                        Permission.ACTIVATE_USER,
                        Permission.DEACTIVATE_USER
                        );
            case TECH_SUPPORT:
                return EnumSet.of(
                        Permission.ACCEPT_TICKET,
                        Permission.EDIT_TICKET,
                        Permission.VIEW_TICKET_DETAIL
                );
            case DEVELOPER:
                return EnumSet.of(
                        Permission.ACCEPT_TICKET_SUPPORT,
                        Permission.EDIT_TICKET,
                        Permission.VIEW_TICKET_DETAIL

                );
            case CLIENT:
                return EnumSet.of(
                        Permission.CREATE_TICKET,
                        Permission.VIEW_TICKET_DETAIL
                );
            default:
                return EnumSet.noneOf(Permission.class);
        }
    }
}