package tn.helpdesk_platform.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import tn.helpdesk_platform.model.Category;

import java.util.Optional;

public interface CategoryRepository extends JpaRepository<Category, Long> {
    Optional<Category> findByName(String name);
    boolean existsByName(String name);
}