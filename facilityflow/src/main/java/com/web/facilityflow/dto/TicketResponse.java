package com.web.facilityflow.dto;

import com.web.facilityflow.model.Ticket;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;

@Data
public class TicketResponse {
    private String id;
    private String resourceId;
    private String userId;
    private String userName;
    private String userEmail;
    private String category;
    private String description;
    private String assignedToId;
    private String assignedToName;
    private Ticket.Priority priority;
    private String contactDetails;
    private Ticket.Status status;
    private String assignedTo;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    private List<AttachmentDTO> attachments;
    private List<CommentResponse> comments;
}
