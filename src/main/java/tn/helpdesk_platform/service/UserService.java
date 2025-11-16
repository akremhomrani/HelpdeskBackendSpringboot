package tn.helpdesk_platform.service;

import jakarta.transaction.Transactional;

import org.apache.commons.lang3.RandomStringUtils;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import tn.helpdesk_platform.dto.UserCreationDto;
import tn.helpdesk_platform.dto.UserResponseDto;
import tn.helpdesk_platform.model.Category;
import tn.helpdesk_platform.model.Ticket;
import tn.helpdesk_platform.model.User;
import tn.helpdesk_platform.repository.PasswordResetTokenRepository;
import tn.helpdesk_platform.repository.TicketRepository;
import tn.helpdesk_platform.repository.UserRepository;

import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

@Service
@Transactional
public class UserService {
    private final UserRepository userRepository;
    private final PasswordResetTokenRepository passwordResetTokenRepository;
    private final TicketRepository ticketRepository;

    public UserService(UserRepository userRepository,
                       PasswordResetTokenRepository passwordResetTokenRepository,
                       TicketRepository ticketRepository) {
        this.userRepository = userRepository;
        this.passwordResetTokenRepository = passwordResetTokenRepository;
        this.ticketRepository = ticketRepository;
    }
    // Create
    public User createBasicUser(UserCreationDto userDto) {
        if (emailExists(userDto.getEmail())) {
            throw new RuntimeException("Email already exists");
        }

        User user = User.builder()
                .name(userDto.getName())
                .email(userDto.getEmail())
                .contact(userDto.getContact())
                .password("") // Empty password initially
                .active(true)
                .disabled(false)
                .pending(false)
                .role(userDto.getRole())
                .permissions(userDto.getPermissions())
                .categories(userDto.getCategories())
                .build();

        return userRepository.save(user);
    }

    // Read
    public Optional<UserResponseDto> getUserById(Long id) {
        return userRepository.findById(id)
                .map(user -> {
                    // Force initialization of categories
                    user.getCategories().size(); // This triggers loading
                    return new UserResponseDto(user);
                });
    }

    public Optional<UserResponseDto> getUserByEmail(String email) {
        return userRepository.findByEmail(email)
                .map(UserResponseDto::new);
    }

    public List<UserResponseDto> getAllUsers() {
        return userRepository.findAll().stream()
                .map(UserResponseDto::new)
                .collect(Collectors.toList());
    }

    // Change this method in UserService
    public List<User> getUsersByCategory(Category category) {
        return userRepository.findByCategory(category);
    }

    // Update
    public User updateUser(Long id, User userDetails) {
        return userRepository.findById(id)
                .map(user -> {
                    user.setName(userDetails.getName());
                    user.setEmail(userDetails.getEmail());
                    user.setContact(userDetails.getContact());
                    // Don't update password here
                    user.setActive(userDetails.isActive());
                    user.setDisabled(userDetails.isDisabled());
                    user.setPending(userDetails.isPending());
                    user.setRole(userDetails.getRole());
                    user.setPermissions(userDetails.getPermissions());
                    user.setCategories(userDetails.getCategories());
                    return userRepository.save(user);
                })
                .orElseThrow(() -> new RuntimeException("User not found with id: " + id));
    }
    // Delete
    @Transactional
    public void deleteUser(Long id) {
        User user = userRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("User not found with id: " + id));

        passwordResetTokenRepository.deleteByUser(user);
        ticketRepository.deleteByCreator(user);
        user.getCategories().clear();
        userRepository.save(user);


        userRepository.delete(user);
    }


    // Toggle status methods
    public User toggleActiveStatus(Long id) {
        User user = userRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("User not found"));
        user.setActive(!user.isActive());
        return userRepository.save(user);
    }

    public boolean emailExists(String email) {
        return userRepository.existsByEmail(email);
    }



}