package com.web.facilityflow.dto;

import lombok.Data;
import java.time.LocalDateTime;

@Data
public class CommentResponse {
    private String id;
    private String ticketId;
    private String userId;
    private String userName;
    private String userEmail;
    private String content;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
