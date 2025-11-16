package tn.helpdesk_platform.controller;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import tn.helpdesk_platform.dto.UserCreationDto;
import tn.helpdesk_platform.dto.UserResponseDto;
import tn.helpdesk_platform.dto.UserUpdateDto;
import tn.helpdesk_platform.model.User;
import tn.helpdesk_platform.service.PasswordResetService;
import tn.helpdesk_platform.service.UserService;
import tn.helpdesk_platform.model.Category;
import java.util.List;

@RestController
@RequestMapping("/api/users")
public class UserController {
    private final UserService userService;
    private final PasswordResetService passwordResetService;

    @Value("${application.frontend-url}")
    private String frontendUrl;

    public UserController(UserService userService,
                          PasswordResetService passwordResetService) {
        this.userService = userService;
        this.passwordResetService = passwordResetService;
    }

    @PostMapping
    public ResponseEntity<User> createUser(@RequestBody UserCreationDto userDto) {
        try {
            // Create basic user first (with empty password)
            User user = userService.createBasicUser(userDto);

            // Generate and send password setup link
            String setupLink = frontendUrl + "/reset-password";
            passwordResetService.createPasswordResetTokenForUser(user, setupLink);

            return ResponseEntity.ok(user);
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest().build();
        }
    }

    @GetMapping
    public ResponseEntity<List<UserResponseDto>> getAllUsers() {
        return ResponseEntity.ok(userService.getAllUsers());
    }

    @GetMapping("/{id}")
    public ResponseEntity<UserResponseDto> getUserById(@PathVariable Long id) {
        return userService.getUserById(id)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }
    @GetMapping("/by-email/{email}")
    public ResponseEntity<UserResponseDto> getUserByEmail(@PathVariable String email) {
        return userService.getUserByEmail(email)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }
    @GetMapping("/by-category/{category}")
    public ResponseEntity<List<User>> getUsersByCategory(@PathVariable Category category) {
        return ResponseEntity.ok(userService.getUsersByCategory(category));
    }

    @PutMapping("/{id}")
    public ResponseEntity<User> updateUser(@PathVariable Long id, @RequestBody UserUpdateDto userDetails) {
        try {
            // Convert DTO to entity without password
            User user = new User();
            user.setName(userDetails.getName());
            user.setEmail(userDetails.getEmail());
            user.setContact(userDetails.getContact());
            // Don't set password here
            user.setActive(userDetails.isActive());
            user.setDisabled(userDetails.isDisabled());
            user.setPending(userDetails.isPending());
            user.setRole(userDetails.getRole());
            user.setPermissions(userDetails.getPermissions());
            user.setCategories(userDetails.getCategories());

            return ResponseEntity.ok(userService.updateUser(id, user));
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest().build();
        }
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteUser(@PathVariable Long id) {
        userService.deleteUser(id);
        return ResponseEntity.noContent().build();
    }

    @PatchMapping("/{id}/toggle-active")
    public ResponseEntity<User> toggleActiveStatus(@PathVariable Long id) {
        return ResponseEntity.ok(userService.toggleActiveStatus(id));
    }
    @PostMapping("/create-with-setup")
    public ResponseEntity<User> createUserWithPasswordSetup(@RequestBody UserCreationDto userDto,
                                                            @RequestParam String applicationUrl) {
        try {
            // 1. Create the basic user first
            User user = userService.createBasicUser(userDto);

            // 2. Generate and send password setup link
            passwordResetService.createPasswordResetTokenForUser(user, applicationUrl);

            return ResponseEntity.ok(user);
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest().build();
        }
    }
    @GetMapping("/validate-reset-token")
    public ResponseEntity<Boolean> validateResetToken(@RequestParam String token) {
        try {
            return ResponseEntity.ok(passwordResetService.validatePasswordResetToken(token));
        } catch (RuntimeException e) {
            return ResponseEntity.ok(false);
        }
    }

    @PostMapping("/reset-password")
    public ResponseEntity<Void> resetPassword(@RequestParam String token,
                                              @RequestBody String newPassword) {
        try {
            passwordResetService.resetPassword(token, newPassword);
            return ResponseEntity.ok().build();
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest().build();
        }
    }
}