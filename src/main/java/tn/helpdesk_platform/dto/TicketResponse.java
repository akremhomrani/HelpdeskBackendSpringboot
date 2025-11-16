package tn.helpdesk_platform.dto;

import lombok.Builder;
import lombok.Data;
import tn.helpdesk_platform.model.*;

import java.time.LocalDateTime;

@Data
@Builder
public class TicketResponse {
    private Long id;
    private String title;
    private String description;
    private TicketStatus status;
    private TicketPriority priority;
    private Category category;
    private TicketType type;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    private LocalDateTime resolvedAt;
    private Integer estimatedResolutionTime;
    private String feedback;
    private boolean hasAttachment;
    private String transferredBy;
    private String transferredFromCategory;
    private String attachmentName;
    private String creatorName;
    private String creatorEmail;
    private String solutionName;
    private LocalDateTime solutionUploadedAt;
    private boolean hasSolution;
}