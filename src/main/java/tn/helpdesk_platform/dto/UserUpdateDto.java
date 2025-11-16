package tn.helpdesk_platform.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import tn.helpdesk_platform.model.Category;
import tn.helpdesk_platform.model.Permission;
import tn.helpdesk_platform.model.Role;

import java.util.Set;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class UserUpdateDto {
    private String name;
    private String email;
    private String contact;
    private String password;
    private boolean active;
    private boolean disabled;
    private boolean pending;
    private Role role;
    private Set<Permission> permissions;
    private Set<Category> categories;
}