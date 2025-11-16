package tn.helpdesk_platform.model;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Builder
@Table(name = "tickets")
public class Ticket {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(nullable = false)
    private String title;
    @Column(nullable = false, columnDefinition = "TEXT")
    private String description;
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private TicketStatus status = TicketStatus.PENDING;
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private TicketPriority priority = TicketPriority.MEDIUM;
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private TicketType type;
    @ManyToOne
    @JoinColumn(name = "assigned_user_id")
    private User assignedUser;
    @ManyToOne
    @JoinColumn(name = "category_id")
    private Category category;
    @ManyToOne
    @JoinColumn(name = "creator_id", nullable = false)
    private User creator;
    @Column(name = "created_at")
    private LocalDateTime createdAt = LocalDateTime.now();
    private LocalDateTime updatedAt;
    private LocalDateTime resolvedAt;
    @Column(name = "attachment_path")
    private String attachmentPath;
    private Integer estimatedResolutionTime;
    @ManyToOne
    @JoinColumn(name = "transferred_by")
    private User transferredBy;  // Who transferred this ticket

    @Column(name = "transferred_from_category")
    private String transferredFromCategory;
    private String feedback;
    @Column(name = "solution_path")
    private String solutionPath;

    @Column(name = "solution_uploaded_at")
    private LocalDateTime solutionUploadedAt;

}