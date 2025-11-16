package tn.helpdesk_platform.dto;

import lombok.Data;
import org.springframework.web.multipart.MultipartFile;
import tn.helpdesk_platform.model.Category;
import tn.helpdesk_platform.model.TicketPriority;
import tn.helpdesk_platform.model.TicketStatus;
import tn.helpdesk_platform.model.TicketType;


@Data
public class TicketRequest {
    private String title;
    private String description;
    private TicketType type;
    private Category category;
    private TicketPriority priority;
    private MultipartFile attachment;
    private TicketStatus status;
}