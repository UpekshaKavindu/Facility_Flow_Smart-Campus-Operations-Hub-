package com.web.facilityflow.services;

import com.web.facilityflow.dto.*;
import com.web.facilityflow.exceptions.BadRequestException;
import com.web.facilityflow.exceptions.ResourceNotFoundException;
import com.web.facilityflow.model.*;
import com.web.facilityflow.repo.AttachmentRepo;
import com.web.facilityflow.repo.CommentRepo;
import com.web.facilityflow.repo.TicketRepo;
import com.web.facilityflow.util.FileUploadUtil;
import lombok.RequiredArgsConstructor;
import org.modelmapper.ModelMapper;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class TicketService {
    private final TicketRepo ticketRepository;
    private final AttachmentRepo attachmentRepository;
    private final CommentRepo commentRepository;
    private final NotificationService notificationService;
    private final UserService userService;
    private final ModelMapper modelMapper;

    @Transactional
    public TicketResponse createTicket(TicketRequest request, List<MultipartFile> files) {
        User currentUser = userService.getCurrentUser();

        Ticket ticket = new Ticket();
        ticket.setResourceId(request.getResourceId());
        ticket.setCategory(request.getCategory());
        ticket.setDescription(request.getDescription());
        ticket.setPriority(request.getPriority());
        ticket.setContactDetails(request.getContactDetails());
        ticket.setUser(currentUser);
        ticket.setStatus(Ticket.Status.OPEN);
        ticket.setCreatedAt(LocalDateTime.now());
        ticket.setUpdatedAt(LocalDateTime.now());

        Ticket saved = ticketRepository.save(ticket);

        // Attachments (max 3)
        if (files != null && !files.isEmpty()) {
            int count = 0;
            for (MultipartFile file : files) {
                if (count >= 3) break;
                if (!file.isEmpty()) {
                    try {
                        String filePath = FileUploadUtil.saveFile(file, "tickets/" + saved.getId());
                        Attachment attachment = new Attachment();
                        attachment.setTicketId(saved.getId());
                        attachment.setFileName(file.getOriginalFilename());
                        attachment.setFilePath(filePath);
                        attachment.setUploadedAt(LocalDateTime.now());
                        attachmentRepository.save(attachment);
                        count++;
                    } catch (IOException e) {
                        throw new BadRequestException("Failed to upload file: " + e.getMessage());
                    }
                }
            }
        }

        notificationService.createNotificationForAdmins(
                "New ticket created: " + ticket.getCategory(),
                Notification.Type.TICKET,
                saved.getId()
        );

        return getTicketResponse(saved.getId());
    }

    public List<TicketResponse> getTicketsForUser() {
        User currentUser = userService.getCurrentUser();
        List<Ticket> tickets;
        if (currentUser.getRoles() == Role.ROLE_ADMIN) {
            tickets = ticketRepository.findAll();
        } else if (currentUser.getRoles() ==  Role.ROLE_TECHNICIAN) {
            tickets = ticketRepository.findByAssignedTo(currentUser);
        } else {
            tickets = ticketRepository.findByUser(currentUser);
        }
        return tickets.stream()
                .map(ticket -> getTicketResponse(ticket.getId()))
                .collect(Collectors.toList());
    }

    public TicketResponse getTicketById(String ticketId) {
        return getTicketResponse(ticketId);
    }

    private TicketResponse getTicketResponse(String ticketId) {
        Ticket ticket = ticketRepository.findById(ticketId)
                .orElseThrow(() -> new ResourceNotFoundException("Ticket not found"));
        TicketResponse response = modelMapper.map(ticket, TicketResponse.class);

        // User details
        if (ticket.getUser() != null) {
            response.setUserId(ticket.getUser().getId());
            response.setUserName(ticket.getUser().getName());
            response.setUserEmail(ticket.getUser().getEmail());
        }

        // Assigned technician
        if (ticket.getAssignedTo() != null) {
            response.setAssignedToId(ticket.getAssignedTo().getId());
            response.setAssignedToName(ticket.getAssignedTo().getName());
        }

        // Attachments
        List<Attachment> attachments = attachmentRepository.findByTicketId(ticketId);
        response.setAttachments(attachments.stream()
                .map(a -> modelMapper.map(a, AttachmentDTO.class))
                .collect(Collectors.toList()));

        // Comments
        List<Comment> comments = commentRepository.findByTicketIdOrderByCreatedAtAsc(ticketId);
        response.setComments(comments.stream()
                .map(c -> {
                    CommentResponse cr = modelMapper.map(c, CommentResponse.class);
                    if (c.getUser() != null) {
                        cr.setUserId(c.getUser().getId());
                        cr.setUserName(c.getUser().getName());
                        cr.setUserEmail(c.getUser().getEmail());
                    }
                    return cr;
                })
                .collect(Collectors.toList()));

        return response;
    }

    public List<CommentResponse> getCommentsForTicket(String ticketId) {

        ticketRepository.findById(ticketId)
                .orElseThrow(() -> new ResourceNotFoundException("Ticket not found"));

        List<Comment> comments = commentRepository.findByTicketIdOrderByCreatedAtAsc(ticketId);

        return comments.stream()
                .map(comment -> {
                    CommentResponse response = modelMapper.map(comment, CommentResponse.class);

                    if (comment.getUser() != null) {
                        response.setUserId(comment.getUser().getId());
                        response.setUserName(comment.getUser().getName());
                        response.setUserEmail(comment.getUser().getEmail());
                    }

                    return response;
                })
                .collect(Collectors.toList());
    }

    @Transactional
    public CommentResponse addComment(String ticketId, CommentRequest request) {
        Ticket ticket = ticketRepository.findById(ticketId)
                .orElseThrow(() -> new ResourceNotFoundException("Ticket not found"));
        User currentUser = userService.getCurrentUser();

        boolean isAuthorized = currentUser.getId().equals(ticket.getUser().getId())
                || (ticket.getAssignedTo() != null && currentUser.getId().equals(ticket.getAssignedTo().getId()))
                || currentUser.getRoles() == Role.ROLE_ADMIN;
        if (!isAuthorized) {
            throw new BadRequestException("You are not authorized to comment on this ticket");
        }

        Comment comment = new Comment();
        comment.setTicketId(ticketId);
        comment.setUser(currentUser);
        comment.setContent(request.getContent());
        comment.setCreatedAt(LocalDateTime.now());
        comment.setUpdatedAt(LocalDateTime.now());
        Comment saved = commentRepository.save(comment);

        notificationService.createNotification(
                ticket.getUser().getId(),
                "New comment on your ticket: " + ticket.getCategory(),
                Notification.Type.COMMENT,
                ticketId
        );

        CommentResponse response = modelMapper.map(saved, CommentResponse.class);
        response.setUserId(currentUser.getId());
        response.setUserName(currentUser.getName());
        response.setUserEmail(currentUser.getEmail());
        return response;
    }

    @Transactional
    @PreAuthorize("hasAnyRole('ADMIN', 'TECHNICIAN')")
    public TicketResponse updateTicketStatus(String ticketId, Ticket.Status newStatus) {
        Ticket ticket = ticketRepository.findById(ticketId)
                .orElseThrow(() -> new ResourceNotFoundException("Ticket not found"));
        ticket.setStatus(newStatus);
        ticket.setUpdatedAt(LocalDateTime.now());
        Ticket updated = ticketRepository.save(ticket);

        notificationService.createNotification(
                ticket.getUser().getId(),
                "Your ticket status changed to: " + newStatus,
                Notification.Type.TICKET,
                ticketId
        );
        return getTicketResponse(ticketId);
    }

    @Transactional
    @PreAuthorize("hasRole('ADMIN')")
    public TicketResponse assignTechnician(String ticketId, String technicianId) {
        Ticket ticket = ticketRepository.findById(ticketId)
                .orElseThrow(() -> new ResourceNotFoundException("Ticket not found"));
        User technician = userService.getUserById(technicianId);
        ticket.setAssignedTo(technician);
        ticket.setUpdatedAt(LocalDateTime.now());
        Ticket updated = ticketRepository.save(ticket);

        notificationService.createNotification(
                technicianId,
                "You have been assigned to ticket: " + ticket.getCategory(),
                Notification.Type.TICKET,
                ticketId
        );
        return getTicketResponse(ticketId);
    }

    @Transactional
    public void deleteComment(String commentId) {
        Comment comment = commentRepository.findById(commentId)
                .orElseThrow(() -> new ResourceNotFoundException("Comment not found"));
        User currentUser = userService.getCurrentUser();
        if (!comment.getUser().getId().equals(currentUser.getId()) && currentUser.getRoles() != Role.ROLE_ADMIN ) {
            throw new BadRequestException("You are not authorized to delete this comment");
        }
        commentRepository.deleteById(commentId);
    }

    public List<TicketResponse> getTicketsBasedOnRole() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        boolean isAdmin = auth.getAuthorities().stream()
                .anyMatch(granted -> granted.getAuthority().equals("ROLE_ADMIN"));

        if (isAdmin) {
            // admin නම් සියලු tickets ගන්න
            return ticketRepository.findAll().stream()
                    .map(ticket -> getTicketResponse(ticket.getId()))
                    .collect(Collectors.toList());
        } else {
            // අනෙක් users (technician, student) තමන්ගේ tickets විතරක් බලන්න
            return getTicketsForUser(); // existing method
        }
    }
}