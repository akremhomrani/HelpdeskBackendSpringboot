package tn.helpdesk_platform.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import tn.helpdesk_platform.model.*;

import java.util.List;
import java.util.Set;

@Repository
public interface TicketRepository extends JpaRepository<Ticket, Long> {
    @Query("SELECT t FROM Ticket t WHERE t.creator.email = :email " +
            "AND (:status IS NULL OR t.status = :status) " +
            "ORDER BY t.createdAt DESC")
    List<Ticket> findByCreatorAndStatus(@Param("email") String email,
                                        @Param("status") TicketStatus status);
    void deleteByCreator(User user);
    List<Ticket> findByCategoryIn(Set<Category> categories);

    List<Ticket> findByCategoryInAndStatus(Set<Category> categories, TicketStatus status);

    List<Ticket> findByAssignedUser(User user);

    List<Ticket> findByAssignedUserAndStatus(User user, TicketStatus status);
}