package tn.helpdesk_platform.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import tn.helpdesk_platform.model.TicketHistory;

import java.util.List;

public interface TicketHistoryRepository extends JpaRepository<TicketHistory, Long> {
    List<TicketHistory> findByTicketIdOrderByTimestampDesc(Long ticketId);
    @Modifying
    @Query("DELETE FROM TicketHistory th WHERE th.ticket.id = :ticketId")
    void deleteByTicketId(@Param("ticketId") Long ticketId);
}