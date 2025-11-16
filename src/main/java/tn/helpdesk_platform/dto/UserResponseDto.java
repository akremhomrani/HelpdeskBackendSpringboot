package tn.helpdesk_platform.dto;

import lombok.Getter;
import lombok.Setter;
import tn.helpdesk_platform.model.Category;
import tn.helpdesk_platform.model.Permission;
import tn.helpdesk_platform.model.Role;
import tn.helpdesk_platform.model.User;

import java.util.Set;
import java.util.stream.Collectors;

@Getter
@Setter
public class UserResponseDto {
    private Long id;
    private String email;
    private String name;
    private String contact;
    private boolean active;
    private boolean disabled;
    private boolean pending;
    private Role role;
    private Set<CategoryDto> categories;
    private Set<Permission> permissions;

    // Constructor, getters, and setters
    public UserResponseDto(User user) {
        this.id = user.getId();
        this.email = user.getEmail();
        this.name = user.getName();
        this.contact = user.getContact();
        this.active = user.isActive();
        this.disabled = user.isDisabled();
        this.pending = user.isPending();
        this.role = user.getRole();
        this.categories = user.getCategories().stream()
                .map(CategoryDto::new)
                .collect(Collectors.toSet());
        this.permissions = user.getPermissions();
    }

    // Getters and setters...
}