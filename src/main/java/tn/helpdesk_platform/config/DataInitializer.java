package tn.helpdesk_platform.config;

import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import tn.helpdesk_platform.model.Category;
import tn.helpdesk_platform.model.Role;
import tn.helpdesk_platform.model.User;
import tn.helpdesk_platform.repository.CategoryRepository;
import tn.helpdesk_platform.repository.UserRepository;

import java.util.EnumSet;

@Component
@RequiredArgsConstructor
public class DataInitializer {


    private final UserRepository userRepository;
    private final CategoryRepository categoryRepository;
    private final PasswordEncoder passwordEncoder;

    @PostConstruct
    public void init() {
        createSindibadSupportUsers();
        createSindibadDeveloperUsers();
        createClientUser();
    }
    private void createCategories() {
        // Create categories if they don't exist
        createCategoryIfNotExists("PAP Tunisia");
        createCategoryIfNotExists("PAP Serbia");
        createCategoryIfNotExists("SPI");
        createCategoryIfNotExists("CIP");
        createCategoryIfNotExists("TakwinLand");
        createCategoryIfNotExists("Transport");
    }

    private void createCategoryIfNotExists(String name) {
        if (!categoryRepository.existsByName(name)) {
            categoryRepository.save(new Category(name));
        }
    }

    private void createSindibadSupportUsers() {
        // First TECH_SUPPORT user
        if (!userRepository.existsByEmail("islem.dhouib@sindibadgroup.com")) {
            User support1 = User.builder()
                    .name("Islem Dhouib")
                    .email("islem.dhouib@sindibadgroup.com")
                    .password(passwordEncoder.encode("Sindibad@1234"))
                    .contact("+216 20 000 004")
                    .active(true)
                    .disabled(false)
                    .pending(false)
                    .role(Role.TECH_SUPPORT)
                    .permissions(Role.TECH_SUPPORT.getDefaultPermissions())
                    .build();

            userRepository.save(support1);
        }

        // Second TECH_SUPPORT user
        if (!userRepository.existsByEmail("nermine.chebbah@sindibadgroup.com")) {
            User support2 = User.builder()
                    .name("Nermine Chebbah")
                    .email("nermine.chebbah@sindibadgroup.com")
                    .password(passwordEncoder.encode("Sindibad@1234"))
                    .contact("+216 20 000 005")
                    .active(true)
                    .disabled(false)
                    .pending(false)
                    .role(Role.TECH_SUPPORT)
                    .permissions(Role.TECH_SUPPORT.getDefaultPermissions())
                    .build();

            userRepository.save(support2);
        }
    }

    private void createSindibadDeveloperUsers() {
        // First DEVELOPER user
        if (!userRepository.existsByEmail("iheb.baoueb@sindibadgroup.com")) {
            User dev1 = User.builder()
                    .name("Iheb Baoueb")
                    .email("iheb.baoueb@sindibadgroup.com")
                    .password(passwordEncoder.encode("Sindibad@1234"))
                    .contact("+216 20 000 006")
                    .active(true)
                    .disabled(false)
                    .pending(false)
                    .role(Role.DEVELOPER)
                    .permissions(Role.DEVELOPER.getDefaultPermissions())
                    .build();

            userRepository.save(dev1);
        }

        // Second DEVELOPER user with both DEVELOPER and ADMIN roles
        if (!userRepository.existsByEmail("brahim.jaouad@sindibadgroup.com")) {
            User devAdmin = User.builder()
                    .name("Brahim Jaouad")
                    .email("brahim.jaouad@sindibadgroup.com")
                    .password(passwordEncoder.encode("Sindibad@1234"))
                    .contact("+216 20 000 007")
                    .active(true)
                    .disabled(false)
                    .pending(false)
                    .role(Role.ADMIN)
                    .permissions(Role.ADMIN.getDefaultPermissions())
                    .build();

            // Add ADMIN permissions to the existing DEVELOPER permissions
            devAdmin.getPermissions().addAll(Role.ADMIN.getDefaultPermissions());
            userRepository.save(devAdmin);
        }
    }

    private void createClientUser() {
        if (!userRepository.existsByEmail("akr3m.homrani@gmail.com")) {
            User client = User.builder()
                    .name("Akrem Homrani")
                    .email("akr3m.homrani@gmail.com")
                    .password(passwordEncoder.encode("akrem123"))
                    .contact("+216 20 000 008")
                    .active(true)
                    .disabled(false)
                    .pending(false)
                    .role(Role.CLIENT)
                    .permissions(Role.CLIENT.getDefaultPermissions())
                    .build();

            userRepository.save(client);
        }
    }
}