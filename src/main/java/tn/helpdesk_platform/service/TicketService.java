package tn.helpdesk_platform.service;

import lombok.RequiredArgsConstructor;
import org.springframework.mail.javamail.JavaMailSenderImpl;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import org.thymeleaf.spring6.SpringTemplateEngine;
import tn.helpdesk_platform.dto.TicketRequest;
import tn.helpdesk_platform.dto.TicketResponse;
import tn.helpdesk_platform.exceptions.FileStorageException;
import tn.helpdesk_platform.exceptions.InvalidRequestException;
import tn.helpdesk_platform.exceptions.TicketNotFoundException;
import tn.helpdesk_platform.exceptions.UserNotFoundException;
import tn.helpdesk_platform.model.*;
import tn.helpdesk_platform.repository.CategoryRepository;
import tn.helpdesk_platform.repository.TicketHistoryRepository;
import tn.helpdesk_platform.repository.TicketRepository;
import tn.helpdesk_platform.repository.UserRepository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import lombok.extern.slf4j.Slf4j;
import org.thymeleaf.TemplateEngine;
import org.thymeleaf.context.Context;
import jakarta.mail.internet.MimeMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import java.time.Year;
@Slf4j
@Service
@RequiredArgsConstructor
public class TicketService {
private final EmailService  emailService;
    private final TicketRepository ticketRepository;
    private final UserRepository userRepository;
    private final FileStorageService fileStorageService;
    private final TicketHistoryRepository ticketHistoryRepository;
    private final CategoryRepository categoryRepository;
    private final SpringTemplateEngine templateEngine;
    private final JavaMailSenderImpl mailSender;

    @Transactional
    public TicketResponse createTicket(TicketRequest request, String creatorEmail) {
        // 1. Validate required fields
        if (request.getTitle() == null || request.getTitle().isEmpty()) {
            throw new InvalidRequestException("Title is required");
        }
        if (request.getDescription() == null || request.getDescription().isEmpty()) {
            throw new InvalidRequestException("Description is required");
        }
        if (request.getType() == null) {
            throw new InvalidRequestException("Ticket type is required");
        }
        if (request.getCategory() == null) {
            throw new InvalidRequestException("Category is required");
        }
        if (request.getPriority() == null) {
            throw new InvalidRequestException("Priority is required");
        }

        // 2. Get the creator (client)
        User creator = userRepository.findByEmail(creatorEmail)
                .orElseThrow(() -> new UserNotFoundException(creatorEmail));

        // 3. Handle file upload if provided
        String attachmentPath = null;
        if (request.getAttachment() != null && !request.getAttachment().isEmpty()) {
            try {
                attachmentPath = fileStorageService.storeFile(request.getAttachment());
            } catch (FileStorageException e) {
                log.error("Failed to store attachment for ticket", e);
                // Continue without attachment if storage fails
            }
        }

        // 4. Create and save the ticket
        Ticket ticket = Ticket.builder()
                .title(request.getTitle())
                .description(request.getDescription())
                .status(TicketStatus.UNDER_REVIEW)
                .type(request.getType())
                .priority(request.getPriority())
                .category(request.getCategory())
                .creator(creator)
                .attachmentPath(attachmentPath)
                .createdAt(LocalDateTime.now())
                .build();

        Ticket savedTicket = ticketRepository.save(ticket);
        // Automatically assign to users in this category
        assignTicketToCategoryUsers(savedTicket);
        // 5. Create and return response
        return mapToResponse(savedTicket);
    }
    private void assignTicketToCategoryUsers(Ticket ticket) {
        Category category = ticket.getCategory();
        Set<User> usersInCategory = category.getUsers();

        if (!usersInCategory.isEmpty()) {
            // For simplicity, assign to the first user in the category
            // You might want to implement more sophisticated assignment logic
            User assignee = usersInCategory.iterator().next();

            // Create assignment history
            TicketHistory history = TicketHistory.builder()
                    .ticket(ticket)
                    .user(assignee)
                    .oldStatus(ticket.getStatus())
                    .newStatus(ticket.getStatus())
                    .action("Ticket auto-assigned to " + assignee.getName())
                    .comment("Auto-assigned based on category")
                    .build();

            ticketHistoryRepository.save(history);

            // You might want to add actual assignment to the ticket entity
            // For now, we're just logging it
            log.info("Ticket {} auto-assigned to user {} based on category {}",
                    ticket.getId(), assignee.getEmail(), category.getName());
        }
    }

    // Add methods for users to get their assigned tickets
    public List<TicketResponse> getAssignedTickets(String userEmail) {
        User user = userRepository.findByEmail(userEmail)
                .orElseThrow(() -> new UserNotFoundException(userEmail));

        // Get all categories this user is associated with
        Set<Category> userCategories = user.getCategories();

        // Get tickets from these categories
        List<Ticket> tickets = ticketRepository.findByCategoryIn(userCategories);

        return tickets.stream()
                .map(ticket -> {
                    TicketResponse response = mapToResponse(ticket);
                    // Add transfer history if available
                    if (ticket.getTransferredBy() != null) {
                        response.setTransferredBy(ticket.getTransferredBy().getName());
                        response.setTransferredFromCategory(ticket.getTransferredFromCategory());
                    }
                    return response;
                })
                .collect(Collectors.toList());
    }

    public List<TicketResponse> getAssignedTicketsByStatus(String userEmail, TicketStatus status) {
        User user = userRepository.findByEmail(userEmail)
                .orElseThrow(() -> new UserNotFoundException(userEmail));

        Set<Category> userCategories = user.getCategories();

        List<Ticket> tickets = ticketRepository.findByCategoryInAndStatus(userCategories, status);

        return tickets.stream()
                .map(this::mapToResponse)
                .collect(Collectors.toList());
    }
    public List<TicketResponse> getAllTickets() {
        return ticketRepository.findAll().stream()
                .map(this::mapToResponse)
                .collect(Collectors.toList());
    }
    public TicketResponse getTicketById(Long id) {
        Ticket ticket = ticketRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Ticket not found"));
        return mapToResponse(ticket);
    }

    @Transactional
    public TicketResponse updateTicketStatus(Long id, TicketStatus newStatus, String updaterEmail, String comment) {
        Ticket ticket = ticketRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Ticket not found"));

        User updater = userRepository.findByEmail(updaterEmail)
                .orElseThrow(() -> new RuntimeException("User not found"));

        TicketStatus oldStatus = ticket.getStatus();
        ticket.setStatus(newStatus);
        ticket.setUpdatedAt(LocalDateTime.now());

        if (newStatus == TicketStatus.RESOLVED) {
            ticket.setResolvedAt(LocalDateTime.now());
        }


        // Create history record
        TicketHistory history = TicketHistory.builder()
                .ticket(ticket)
                .user(updater)
                .oldStatus(oldStatus)
                .newStatus(newStatus)
                .action("Status changed")
                .comment(comment)
                .build();

        // You would need to save the history if you have a TicketHistoryRepository
        // ticketHistoryRepository.save(history);

        Ticket updatedTicket = ticketRepository.save(ticket);
        return mapToResponse(updatedTicket);
    }

    @Transactional
    public TicketResponse assignTicket(Long ticketId, String assigneeEmail, String assignerEmail) {
        Ticket ticket = ticketRepository.findById(ticketId)
                .orElseThrow(() -> new RuntimeException("Ticket not found"));

        User assignee = userRepository.findByEmail(assigneeEmail)
                .orElseThrow(() -> new RuntimeException("Assignee not found"));

        User assigner = userRepository.findByEmail(assignerEmail)
                .orElseThrow(() -> new RuntimeException("Assigner not found"));


        ticket.setUpdatedAt(LocalDateTime.now());

        // Create history record
        TicketHistory history = TicketHistory.builder()
                .ticket(ticket)
                .user(assigner)
                .oldStatus(ticket.getStatus())
                .newStatus(ticket.getStatus())
                .action("Ticket assigned to " + assignee.getName())
                .comment("Ticket reassigned")
                .build();

        // You would need to save the history if you have a TicketHistoryRepository
        // ticketHistoryRepository.save(history);

        Ticket updatedTicket = ticketRepository.save(ticket);
        return mapToResponse(updatedTicket);
    }

    private TicketResponse mapToResponse(Ticket ticket) {
        return TicketResponse.builder()
                .id(ticket.getId())
                .title(ticket.getTitle())
                .description(ticket.getDescription())
                .status(ticket.getStatus())
                .priority(ticket.getPriority())
                .type(ticket.getType())
                .solutionName(ticket.getSolutionPath() != null ?
                        ticket.getSolutionPath().substring(ticket.getSolutionPath().lastIndexOf("/") + 1) :
                        null)
                .solutionUploadedAt(ticket.getSolutionUploadedAt())
                .hasSolution(ticket.getSolutionPath() != null)
                .category(ticket.getCategory())
                .createdAt(ticket.getCreatedAt())
                .feedback(ticket.getFeedback())
                .transferredBy(ticket.getTransferredBy() != null ?
                        ticket.getTransferredBy().getName() : null)
                .transferredFromCategory(ticket.getTransferredFromCategory())
                .creatorName(ticket.getCreator().getName())
                .creatorEmail(ticket.getCreator().getEmail())
                .updatedAt(ticket.getUpdatedAt())
                .resolvedAt(ticket.getResolvedAt())
                .attachmentName(ticket.getAttachmentPath() != null ?
                        ticket.getAttachmentPath().substring(ticket.getAttachmentPath().lastIndexOf("/") + 1) :
                        null)
                .hasAttachment(ticket.getAttachmentPath() != null)
                .build();
    }
    @Transactional
    public TicketResponse updateTicket(Long id, TicketRequest request, String updaterEmail) {
        // 1. Find the existing ticket
        Ticket ticket = ticketRepository.findById(id)
                .orElseThrow(() -> new TicketNotFoundException(id));

        // 2. Find the user making the update
        User updater = userRepository.findByEmail(updaterEmail)
                .orElseThrow(() -> new UserNotFoundException(updaterEmail));

        // Save old status for comparison
        TicketStatus oldStatus = ticket.getStatus();

        // 3. Update fields if they are provided in the request
        if (request.getTitle() != null && !request.getTitle().isEmpty()) {
            ticket.setTitle(request.getTitle());
        }
        if (request.getDescription() != null && !request.getDescription().isEmpty()) {
            ticket.setDescription(request.getDescription());
        }
        if (request.getType() != null) {
            ticket.setType(request.getType());
        }
        if (request.getCategory() != null) {
            ticket.setCategory(request.getCategory());
        }
        if (request.getPriority() != null) {
            ticket.setPriority(request.getPriority());
        }

        // Handle status update
        if (request.getStatus() != null) {
            TicketStatus newStatus = request.getStatus();

            // Validate status transition
            if (newStatus == TicketStatus.CLOSED && ticket.getStatus() != TicketStatus.RESOLVED) {
                throw new InvalidRequestException("Ticket must be RESOLVED before being CLOSED");
            }

            ticket.setStatus(newStatus);
            ticket.setUpdatedAt(LocalDateTime.now());

            if (newStatus == TicketStatus.RESOLVED) {
                ticket.setResolvedAt(LocalDateTime.now());
            }
        }

        // 4. Handle file upload if provided
        if (request.getAttachment() != null && !request.getAttachment().isEmpty()) {
            // Remove old file if exists
            if (ticket.getAttachmentPath() != null) {
                fileStorageService.deleteFile(ticket.getAttachmentPath());
            }
            // Store new file
            String attachmentPath = fileStorageService.storeFile(request.getAttachment());
            ticket.setAttachmentPath(attachmentPath);
        }

        // 5. Update the timestamp
        ticket.setUpdatedAt(LocalDateTime.now());

        // 6. Create history record for general update
        TicketHistory history = TicketHistory.builder()
                .ticket(ticket)
                .user(updater)
                .oldStatus(oldStatus)
                .newStatus(ticket.getStatus())
                .action("Ticket updated")
                .comment("Ticket details were modified")
                .build();

        ticketHistoryRepository.save(history);

        // 7. Save the updated ticket
        Ticket updatedTicket = ticketRepository.save(ticket);

        // 8. Send email notification if status changed to CLOSED or IN_PROGRESS
        if (request.getStatus() != null && request.getStatus() != oldStatus &&
                (request.getStatus() == TicketStatus.CLOSED || request.getStatus() == TicketStatus.IN_PROGRESS)) {
            sendStatusUpdateEmail(updatedTicket, oldStatus, request.getStatus(), updater);
        }

        return mapToResponse(updatedTicket);
    }

    private void sendStatusUpdateEmail(Ticket ticket, TicketStatus oldStatus, TicketStatus newStatus, User updater) {
        try {
            User recipient = ticket.getAssignedUser(); // or ticket.getAssignedUser() depending on your logic

            // Prepare email content
            Context context = new Context();
            context.setVariable("name", recipient.getName());
            context.setVariable("ticketTitle", ticket.getTitle());
            context.setVariable("ticketId", ticket.getId());
            context.setVariable("oldStatus", oldStatus.toString());
            context.setVariable("newStatus", newStatus.toString());
            context.setVariable("updaterName", updater.getName());
            context.setVariable("ticketUrl", "http://localhost:4200/" + ticket.getId());
            context.setVariable("currentYear", Year.now().getValue());

            // Create and send email
            MimeMessage message = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(message, true, "UTF-8");

            helper.setFrom("noreply@helpdesk.com");
            helper.setTo(recipient.getEmail());
            helper.setSubject("Ticket Status Update: " + ticket.getTitle());

            String htmlContent = templateEngine.process("ticket-status-update-email", context);
            helper.setText(htmlContent, true);

            mailSender.send(message);
        } catch (Exception e) {
            log.error("Failed to send status update email for ticket {}", ticket.getId(), e);
            // Don't throw exception - email failure shouldn't fail the whole operation
        }
    }


    public List<TicketHistory> getTicketHistory(Long ticketId) {
        return ticketHistoryRepository.findByTicketIdOrderByTimestampDesc(ticketId);
    }
    public List<TicketResponse> getTicketsByCurrentUser(String userEmail, TicketStatus status) {
        List<Ticket> tickets = ticketRepository.findByCreatorAndStatus(userEmail, status);
        return tickets.stream()
                .map(this::mapToResponse)
                .collect(Collectors.toList());
    }
    @Transactional
    public void deleteTicket(Long id, String requesterEmail) {
        // 1. Find the ticket
        Ticket ticket = ticketRepository.findById(id)
                .orElseThrow(() -> new TicketNotFoundException(id));

        // 2. Find the user making the request
        User requester = userRepository.findByEmail(requesterEmail)
                .orElseThrow(() -> new UserNotFoundException(requesterEmail));

        // 3. Check permissions (only creator or admin should be able to delete)
        if (!requester.getEmail().equals(ticket.getCreator().getEmail()) ){
            throw new InvalidRequestException("Only the ticket creator can delete this ticket");
        }

        // 4. Delete associated file if exists
        if (ticket.getAttachmentPath() != null) {
            try {
                fileStorageService.deleteFile(ticket.getAttachmentPath());
            } catch (FileStorageException e) {
                log.error("Failed to delete attachment file: " + ticket.getAttachmentPath(), e);
            }
        }

        // 5. Delete ticket history first to maintain referential integrity
        ticketHistoryRepository.deleteByTicketId(id);

        // 6. Delete the ticket
        ticketRepository.delete(ticket);
    }
    // In your TicketService.java

    @Transactional
    public TicketResponse reviewTicket(Long id, boolean accept, String comment, String reviewerEmail) {
        try {
            // 1. Find the ticket
            Ticket ticket = ticketRepository.findById(id)
                    .orElseThrow(() -> new TicketNotFoundException(id));

            // 2. Find the reviewer user
            User reviewer = userRepository.findByEmail(reviewerEmail)
                    .orElseThrow(() -> new UserNotFoundException(reviewerEmail));

            // 3. Validate that the reviewer is assigned to this ticket
            if (!isUserAssignedToTicket(reviewer, ticket)) {
                throw new InvalidRequestException("You are not assigned to this ticket");
            }

            // 4. Validate ticket status
            if (ticket.getStatus() != TicketStatus.UNDER_REVIEW) {
                throw new InvalidRequestException("Ticket must be in UNDER_REVIEW status for review");
            }

            // 5. Validate comment for rejection
            if (!accept && (comment == null || comment.isEmpty())) {
                throw new InvalidRequestException("Comment is required when rejecting a ticket");
            }

            // 6. Save old status for history
            TicketStatus oldStatus = ticket.getStatus();

            // 7. Determine new status
            TicketStatus newStatus = accept ? TicketStatus.IN_PROGRESS : TicketStatus.REJECTED;

            // 8. Update ticket
            ticket.setStatus(newStatus);
            ticket.setUpdatedAt(LocalDateTime.now());

            // 9. Store feedback if rejecting
            if (!accept) {
                ticket.setFeedback(comment);
            }

            // 10. Create history record
            TicketHistory history = TicketHistory.builder()
                    .ticket(ticket)
                    .user(reviewer)
                    .oldStatus(oldStatus)
                    .newStatus(newStatus)
                    .action(accept ? "Ticket accepted" : "Ticket rejected")
                    .comment(comment)
                    .build();

            ticketHistoryRepository.save(history);

            // 11. Save the updated ticket
            Ticket updatedTicket = ticketRepository.save(ticket);

            // 12. Return response
            return mapToResponse(updatedTicket);

        } catch (TicketNotFoundException | UserNotFoundException | InvalidRequestException e) {
            // Re-throw these known exceptions
            throw e;
        } catch (Exception e) {
            // Log unexpected errors
            log.error("Unexpected error during ticket review", e);
            throw new RuntimeException("Failed to process ticket review", e);
        }
    }

    private boolean isUserAssignedToTicket(User user, Ticket ticket) {
        // Check if user is in the same category as the ticket
        return user.getCategories().contains(ticket.getCategory());
    }

    @Transactional
    public TicketResponse resubmitTicket(Long id, TicketRequest request, String clientEmail) {
        Ticket ticket = ticketRepository.findById(id)
                .orElseThrow(() -> new TicketNotFoundException(id));

        User client = userRepository.findByEmail(clientEmail)
                .orElseThrow(() -> new UserNotFoundException(clientEmail));

        // Validate that the requester is the ticket creator
        if (!ticket.getCreator().getEmail().equals(clientEmail)) {
            throw new InvalidRequestException("Only the ticket creator can resubmit this ticket");
        }

        if (ticket.getStatus() != TicketStatus.REJECTED &&
                ticket.getStatus() != TicketStatus.AWAITING_CLIENT) {
            throw new InvalidRequestException("Ticket must be in REJECTED or AWAITING_CLIENT status for resubmission");
        }

        // Update ticket fields
        if (request.getTitle() != null) ticket.setTitle(request.getTitle());
        if (request.getDescription() != null) ticket.setDescription(request.getDescription());
        if (request.getPriority() != null) ticket.setPriority(request.getPriority());
        if (request.getCategory() != null) ticket.setCategory(request.getCategory());

        // Handle file upload if provided
        if (request.getAttachment() != null && !request.getAttachment().isEmpty()) {
            String attachmentPath = fileStorageService.storeFile(request.getAttachment());
            ticket.setAttachmentPath(attachmentPath);
        }

        TicketStatus oldStatus = ticket.getStatus();
        TicketStatus newStatus = TicketStatus.UNDER_REVIEW;

        ticket.setStatus(newStatus);
        ticket.setUpdatedAt(LocalDateTime.now());

        // Create history record
        TicketHistory history = TicketHistory.builder()
                .ticket(ticket)
                .user(client)
                .oldStatus(oldStatus)
                .newStatus(newStatus)
                .action("Ticket resubmitted by client")
                .comment("Client made updates after rejection")
                .build();

        ticketHistoryRepository.save(history);

        Ticket updatedTicket = ticketRepository.save(ticket);
        return mapToResponse(updatedTicket);
    }
    @Transactional
    public TicketResponse transferTicket(Long ticketId, String newAssigneeEmail, String transferrerEmail) {
        try {
            // 1. Find the ticket
            Ticket ticket = ticketRepository.findById(ticketId)
                    .orElseThrow(() -> new TicketNotFoundException(ticketId));

            // 2. Find the transferrer (current user performing the transfer)
            User transferrer = userRepository.findByEmail(transferrerEmail)
                    .orElseThrow(() -> new UserNotFoundException(transferrerEmail));

            // 3. Find the new assignee
            User newAssignee = userRepository.findByEmail(newAssigneeEmail)
                    .orElseThrow(() -> new UserNotFoundException(newAssigneeEmail));

            // 4. Get the new category from the user's categories (take the first one)
            Category newCategory = newAssignee.getCategories().stream()
                    .findFirst()
                    .orElseThrow(() -> new InvalidRequestException("Assignee must belong to at least one category"));

            // 5. Save old values for history
            User oldAssignee = ticket.getAssignedUser();
            Category oldCategory = ticket.getCategory();
            TicketStatus oldStatus = ticket.getStatus();

            // 6. Update ticket
            ticket.setAssignedUser(newAssignee);
            ticket.setCategory(newCategory);
            ticket.setTransferredBy(transferrer);
            ticket.setTransferredFromCategory(oldCategory.getName());
            ticket.setUpdatedAt(LocalDateTime.now());

            // 7. Create history record
            String action = "Ticket transferred";
            String comment = String.format("Transferred from %s (category: %s) to %s (category: %s)",
                    oldAssignee != null ? oldAssignee.getName() : "unassigned",
                    oldCategory.getName(),
                    newAssignee.getName(),
                    newCategory.getName());

            TicketHistory history = TicketHistory.builder()
                    .ticket(ticket)
                    .user(transferrer)
                    .oldStatus(oldStatus)
                    .newStatus(ticket.getStatus())
                    .action(action)
                    .comment(comment)
                    .build();

            ticketHistoryRepository.save(history);

            // 8. Save the updated ticket
            Ticket updatedTicket = ticketRepository.save(ticket);

            return mapToResponse(updatedTicket);
        } catch (TicketNotFoundException | UserNotFoundException | InvalidRequestException e) {
            throw e;
        } catch (Exception e) {
            log.error("Unexpected error during ticket transfer", e);
            throw new RuntimeException("Failed to process ticket transfer", e);
        }
    }
    @Transactional
    public TicketResponse uploadSolution(Long ticketId, MultipartFile file, String userEmail) {
        // 1. Find the ticket
        Ticket ticket = ticketRepository.findById(ticketId)
                .orElseThrow(() -> new TicketNotFoundException(ticketId));

        // 2. Find the user
        User user = userRepository.findByEmail(userEmail)
                .orElseThrow(() -> new UserNotFoundException(userEmail));

        // 3. Validate ticket status
        if (ticket.getStatus() != TicketStatus.REJECTED && ticket.getStatus() != TicketStatus.IN_PROGRESS) {
            throw new InvalidRequestException("Solution can only be uploaded for tickets in IN_PROGRESS status or rejected");
        }

        // 4. Validate user is assigned to this ticket
        if (!isUserAssignedToTicket(user, ticket)) {
            throw new InvalidRequestException("You are not assigned to this ticket");
        }

        // 5. Store the solution file
        String solutionPath = fileStorageService.storeFile(file);

        // 6. Delete old solution if exists
        if (ticket.getSolutionPath() != null) {
            try {
                fileStorageService.deleteFile(ticket.getSolutionPath());
            } catch (FileStorageException e) {
                log.error("Failed to delete old solution file", e);
            }
        }

        // 7. Update ticket and change status to RESOLVED
        TicketStatus oldStatus = ticket.getStatus();
        ticket.setSolutionPath(solutionPath);
        ticket.setSolutionUploadedAt(LocalDateTime.now());
        ticket.setStatus(TicketStatus.RESOLVED); // Change status here
        ticket.setResolvedAt(LocalDateTime.now()); // Set resolution timestamp
        ticket.setUpdatedAt(LocalDateTime.now());

        // 8. Create history record
        TicketHistory history = TicketHistory.builder()
                .ticket(ticket)
                .user(user)
                .oldStatus(oldStatus)
                .newStatus(TicketStatus.RESOLVED) // New status is RESOLVED
                .action("Solution file uploaded and ticket resolved")
                .comment("Solution file added and ticket marked as resolved")
                .build();

        ticketHistoryRepository.save(history);

        // 9. Save the updated ticket
        Ticket updatedTicket = ticketRepository.save(ticket);

        return mapToResponse(updatedTicket);
    }
}