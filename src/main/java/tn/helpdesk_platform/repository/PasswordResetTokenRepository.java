package tn.helpdesk_platform.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import tn.helpdesk_platform.model.PasswordResetToken;
import tn.helpdesk_platform.model.User;

import java.util.Optional;

public interface PasswordResetTokenRepository extends JpaRepository<PasswordResetToken, Long> {
    Optional<PasswordResetToken> findByToken(String token);
    void deleteByUser(User user);

}