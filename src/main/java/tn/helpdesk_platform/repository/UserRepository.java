package tn.helpdesk_platform.repository;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;
import tn.helpdesk_platform.model.Category;
import tn.helpdesk_platform.model.User;

import java.util.List;
import java.util.Optional;
import java.util.Set;

@Repository
public interface UserRepository extends JpaRepository<User, Long> {
        @EntityGraph(attributePaths = {"categories", "permissions"})
        Optional<User> findById(Long id);

        @EntityGraph(attributePaths = {"categories", "permissions"})
        Optional<User> findByEmail(String email);

        @EntityGraph(attributePaths = {"categories", "permissions"})
        List<User> findAll();

        @Query("SELECT u FROM User u JOIN u.categories c WHERE c = :category")
        List<User> findByCategory(Category category);

        boolean existsByEmail(String email);
}