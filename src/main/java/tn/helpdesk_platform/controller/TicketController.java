package tn.helpdesk_platform.controller;

import lombok.RequiredArgsConstructor;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Paths;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;
import tn.helpdesk_platform.dto.ErrorResponse;
import tn.helpdesk_platform.dto.TicketRequest;
import tn.helpdesk_platform.dto.TicketResponse;
import tn.helpdesk_platform.exceptions.FileStorageException;
import tn.helpdesk_platform.exceptions.InvalidRequestException;
import tn.helpdesk_platform.exceptions.TicketNotFoundException;
import tn.helpdesk_platform.exceptions.UserNotFoundException;
import tn.helpdesk_platform.model.*;
import tn.helpdesk_platform.repository.CategoryRepository;
import tn.helpdesk_platform.service.FileStorageService;
import tn.helpdesk_platform.service.TicketService;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/tickets")
@RequiredArgsConstructor
public class TicketController {

    private final TicketService ticketService;
    private final FileStorageService fileStorageService;
    private final CategoryRepository categoryRepository;
    private static final Logger log = LoggerFactory.getLogger(TicketController.class);
    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<?> createTicket(
            @RequestParam String title,
            @RequestParam String description,
            @RequestParam TicketType type,
            @RequestParam Long categoryId, // Assuming you send category ID from frontend
            @RequestParam TicketPriority priority,
            @RequestParam(required = false) MultipartFile attachment,
            @AuthenticationPrincipal User creator) {

        try {
            // Get category from ID
            Category category = categoryRepository.findById(categoryId)
                    .orElseThrow(() -> new InvalidRequestException("Invalid category ID"));

            TicketRequest request = new TicketRequest();
            request.setTitle(title);
            request.setDescription(description);
            request.setType(type);
            request.setCategory(category);
            request.setPriority(priority);
            request.setAttachment(attachment);

            TicketResponse response = ticketService.createTicket(request, creator.getEmail());
            return ResponseEntity.ok(response);
        } catch (InvalidRequestException e) {
            return ResponseEntity.badRequest().body(new ErrorResponse(e.getMessage()));
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(new ErrorResponse("Failed to create ticket"));
        }
    }

    @GetMapping
    public ResponseEntity<?> getAllTickets() {
        try {
            List<TicketResponse> tickets = ticketService.getAllTickets();
            return ResponseEntity.ok(tickets);
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(new ErrorResponse("Failed to retrieve tickets"));
        }
    }
    @PutMapping(value = "/{id}", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<?> updateTicket(
            @PathVariable Long id,
            @RequestParam(required = false) String title,
            @RequestParam(required = false) String description,
            @RequestParam(required = false) TicketType type,
            @RequestParam(required = false) Long categoryId,
            @RequestParam(required = false) TicketPriority priority,
            @RequestParam(required = false) TicketStatus status, // Add this line
            @RequestParam(required = false) MultipartFile attachment,
            @AuthenticationPrincipal User updater) {

        try {
            // Get category from ID if provided
            Category category = null;
            if (categoryId != null) {
                category = categoryRepository.findById(categoryId)
                        .orElseThrow(() -> new InvalidRequestException("Invalid category ID"));
            }

            TicketRequest request = new TicketRequest();
            request.setTitle(title);
            request.setDescription(description);
            request.setType(type);
            request.setCategory(category);
            request.setPriority(priority);
            request.setStatus(status); // Add this line
            request.setAttachment(attachment);

            TicketResponse response = ticketService.updateTicket(id, request, updater.getEmail());
            return ResponseEntity.ok(response);

        } catch (TicketNotFoundException e) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(new ErrorResponse(e.getMessage()));
        } catch (UserNotFoundException | InvalidRequestException e) {
            return ResponseEntity.badRequest().body(new ErrorResponse(e.getMessage()));
        } catch (FileStorageException e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(new ErrorResponse("Failed to store file: " + e.getMessage()));
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(new ErrorResponse("Failed to update ticket"));
        }
    }


    @GetMapping("/{id}")
    public ResponseEntity<?> getTicketById(@PathVariable Long id) {
        try {
            TicketResponse ticket = ticketService.getTicketById(id);
            return ResponseEntity.ok(ticket);
        } catch (TicketNotFoundException e) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(new ErrorResponse(e.getMessage()));
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(new ErrorResponse("Failed to retrieve ticket"));
        }
    }

    @PatchMapping("/{id}/status")
    public ResponseEntity<?> updateTicketStatus(
            @PathVariable Long id,
            @RequestParam TicketStatus status,
            @RequestParam(required = false) String comment,
            @AuthenticationPrincipal User updater) {
        try {
            if (status == null) {
                throw new InvalidRequestException("Status is required");
            }

            TicketResponse ticket = ticketService.updateTicketStatus(id, status, updater.getEmail(), comment);
            return ResponseEntity.ok(ticket);
        } catch (InvalidRequestException e) {
            return ResponseEntity.badRequest().body(new ErrorResponse(e.getMessage()));
        } catch (TicketNotFoundException e) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(new ErrorResponse(e.getMessage()));
        } catch (UserNotFoundException e) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(new ErrorResponse(e.getMessage()));
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(new ErrorResponse("Failed to update ticket status"));
        }
    }

    @PatchMapping("/{id}/assign")
    public ResponseEntity<?> assignTicket(
            @PathVariable Long id,
            @RequestParam String assigneeEmail,
            @AuthenticationPrincipal User assigner) {
        try {
            if (assigneeEmail == null || assigneeEmail.isEmpty()) {
                throw new InvalidRequestException("Assignee email is required");
            }

            TicketResponse ticket = ticketService.assignTicket(id, assigneeEmail, assigner.getEmail());
            return ResponseEntity.ok(ticket);
        } catch (InvalidRequestException e) {
            return ResponseEntity.badRequest().body(new ErrorResponse(e.getMessage()));
        } catch (TicketNotFoundException e) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(new ErrorResponse(e.getMessage()));
        } catch (UserNotFoundException e) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(new ErrorResponse(e.getMessage()));
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(new ErrorResponse("Failed to assign ticket"));
        }
    }
    @PostMapping("/{id}/review")
    public ResponseEntity<?> reviewTicket(
            @PathVariable Long id,
            @RequestParam boolean accept,
            @RequestParam(required = false) String comment,
            @AuthenticationPrincipal User reviewer) {
        try {
            if (!accept && (comment == null || comment.isEmpty())) {
                throw new InvalidRequestException("Comment is required when rejecting a ticket");
            }

            TicketResponse response = ticketService.reviewTicket(id, accept, comment, reviewer.getEmail());
            return ResponseEntity.ok(response);
        } catch (InvalidRequestException e) {
            return ResponseEntity.badRequest().body(new ErrorResponse(e.getMessage()));
        } catch (TicketNotFoundException e) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(new ErrorResponse(e.getMessage()));
        } catch (UserNotFoundException e) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(new ErrorResponse(e.getMessage()));
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(new ErrorResponse("Failed to process ticket review"));
        }
    }

    @PostMapping("/{id}/resubmit")
    public ResponseEntity<?> resubmitTicket(
            @PathVariable Long id,
            @RequestParam(required = false) String title,
            @RequestParam(required = false) String description,
            @RequestParam(required = false) Long categoryId,
            @RequestParam(required = false) TicketPriority priority,
            @RequestParam(required = false) MultipartFile attachment,
            @AuthenticationPrincipal User client) {
        try {
            // Get category from ID if provided
            Category category = null;
            if (categoryId != null) {
                category = categoryRepository.findById(categoryId)
                        .orElseThrow(() -> new InvalidRequestException("Invalid category ID"));
            }

            TicketRequest request = new TicketRequest();
            request.setTitle(title);
            request.setDescription(description);
            request.setCategory(category);
            request.setPriority(priority);
            request.setAttachment(attachment);

            TicketResponse response = ticketService.resubmitTicket(id, request, client.getEmail());
            return ResponseEntity.ok(response);
        } catch (InvalidRequestException e) {
            return ResponseEntity.badRequest().body(new ErrorResponse(e.getMessage()));
        } catch (TicketNotFoundException e) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(new ErrorResponse(e.getMessage()));
        } catch (UserNotFoundException e) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(new ErrorResponse(e.getMessage()));
        } catch (FileStorageException e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(new ErrorResponse("Failed to store file: " + e.getMessage()));
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(new ErrorResponse("Failed to resubmit ticket"));
        }
    }
    @GetMapping("/{id}/history")
    public ResponseEntity<?> getTicketHistory(@PathVariable Long id) {
        try {
            List<TicketHistory> history = ticketService.getTicketHistory(id);
            return ResponseEntity.ok(history);
        } catch (TicketNotFoundException e) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(new ErrorResponse(e.getMessage()));
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(new ErrorResponse("Failed to retrieve ticket history"));
        }
    }
    @GetMapping("/my-tickets")
    public ResponseEntity<?> getCurrentUserTickets(
            @AuthenticationPrincipal User user,
            @RequestParam(required = false) TicketStatus status) {
        try {
            List<TicketResponse> tickets = ticketService.getTicketsByCurrentUser(user.getEmail(), status);
            return ResponseEntity.ok(tickets);
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(new ErrorResponse("Failed to retrieve user tickets"));
        }
    }
    @DeleteMapping("/{id}")
    public ResponseEntity<?> deleteTicket(
            @PathVariable Long id,
            @AuthenticationPrincipal User requester) {
        try {
            ticketService.deleteTicket(id, requester.getEmail());
            return ResponseEntity.noContent().build();
        } catch (TicketNotFoundException e) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(new ErrorResponse(e.getMessage()));
        } catch (UserNotFoundException | InvalidRequestException e) {
            return ResponseEntity.badRequest().body(new ErrorResponse(e.getMessage()));
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(new ErrorResponse("Failed to delete ticket"));
        }
    }

    @GetMapping("/assigned")
    public ResponseEntity<?> getAssignedTickets(@AuthenticationPrincipal User user) {
        try {
            List<TicketResponse> tickets = ticketService.getAssignedTickets(user.getEmail());
            return ResponseEntity.ok(tickets);
        } catch (UserNotFoundException e) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(new ErrorResponse(e.getMessage()));
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(new ErrorResponse("Failed to retrieve assigned tickets"));
        }
    }

    @GetMapping("/assigned/{status}")
    public ResponseEntity<?> getAssignedTicketsByStatus(
            @AuthenticationPrincipal User user,
            @PathVariable TicketStatus status) {
        try {
            List<TicketResponse> tickets = ticketService.getAssignedTicketsByStatus(user.getEmail(), status);
            return ResponseEntity.ok(tickets);
        } catch (UserNotFoundException e) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(new ErrorResponse(e.getMessage()));
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(new ErrorResponse("Failed to retrieve assigned tickets by status"));
        }
    }
    @GetMapping("/{id}/attachment")
    public ResponseEntity<Resource> downloadAttachment(@PathVariable Long id) {
        try {
            // Get the ticket
            TicketResponse ticket = ticketService.getTicketById(id);

            // Check if ticket has an attachment
            if (!ticket.isHasAttachment() || ticket.getAttachmentName() == null) {
                throw new InvalidRequestException("Ticket has no attachment");
            }

            // Load the file
            Resource resource = fileStorageService.loadFileAsResource(ticket.getAttachmentName());

            // Determine content type
            String contentType = "application/octet-stream";
            try {
                contentType = Files.probeContentType(Paths.get(resource.getURI()));
            } catch (IOException ex) {
                log.info("Could not determine file type, using default");
            }

            // Return the file
            return ResponseEntity.ok()
                    .contentType(MediaType.parseMediaType(contentType))
                    .header(HttpHeaders.CONTENT_DISPOSITION,
                            "attachment; filename=\"" + resource.getFilename() + "\"")
                    .body(resource);

        } catch (TicketNotFoundException | InvalidRequestException e) {
            throw e;
        } catch (Exception e) {
            log.error("Failed to download attachment", e);
            throw new RuntimeException("Failed to download attachment", e);
        }
    }
    @PatchMapping("/{id}/transfer")
    public ResponseEntity<?> transferTicket(
            @PathVariable Long id,
            @RequestParam String newAssigneeEmail,
            @AuthenticationPrincipal User transferrer) {
        try {
            if (newAssigneeEmail == null || newAssigneeEmail.isEmpty()) {
                throw new InvalidRequestException("New assignee email is required");
            }

            TicketResponse ticket = ticketService.transferTicket(
                    id,
                    newAssigneeEmail,
                    transferrer.getEmail());

            return ResponseEntity.ok(ticket);
        } catch (InvalidRequestException e) {
            return ResponseEntity.badRequest().body(new ErrorResponse(e.getMessage()));
        } catch (TicketNotFoundException e) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(new ErrorResponse(e.getMessage()));
        } catch (UserNotFoundException e) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(new ErrorResponse(e.getMessage()));
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(new ErrorResponse("Failed to transfer ticket"));
        }
    }
    @PostMapping("/{id}/solution")
    public ResponseEntity<?> uploadSolution(
            @PathVariable Long id,
            @RequestParam("file") MultipartFile file,
            @AuthenticationPrincipal User user) {
        try {
            if (file.isEmpty()) {
                throw new InvalidRequestException("Solution file cannot be empty");
            }

            TicketResponse response = ticketService.uploadSolution(id, file, user.getEmail());
            return ResponseEntity.ok(response);
        } catch (InvalidRequestException e) {
            return ResponseEntity.badRequest().body(new ErrorResponse(e.getMessage()));
        } catch (TicketNotFoundException e) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(new ErrorResponse(e.getMessage()));
        } catch (UserNotFoundException e) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(new ErrorResponse(e.getMessage()));
        } catch (FileStorageException e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(new ErrorResponse("Failed to store solution file: " + e.getMessage()));
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(new ErrorResponse("Failed to upload solution"));
        }
    }

    @GetMapping("/{id}/solution")
    public ResponseEntity<Resource> downloadSolution(@PathVariable Long id) {
        try {
            TicketResponse ticket = ticketService.getTicketById(id);

            if (ticket.getSolutionName() == null) {
                throw new InvalidRequestException("No solution file available for this ticket");
            }

            Resource resource = fileStorageService.loadFileAsResource(ticket.getSolutionName());

            String contentType = "application/octet-stream";
            try {
                contentType = Files.probeContentType(Paths.get(resource.getURI()));
            } catch (IOException ex) {
                log.info("Could not determine file type, using default");
            }

            return ResponseEntity.ok()
                    .contentType(MediaType.parseMediaType(contentType))
                    .header(HttpHeaders.CONTENT_DISPOSITION,
                            "attachment; filename=\"" + resource.getFilename() + "\"")
                    .body(resource);
        } catch (InvalidRequestException e) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, e.getMessage());
        } catch (Exception e) {
            throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "Failed to download solution");
        }
    }
}