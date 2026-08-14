package com.web.facilityflow.dto;

import com.web.facilityflow.model.Notification;
import lombok.Data;

import java.time.LocalDateTime;

@Data
public class NotificationResponse {
    private String id;
    private String userId;
    private String userName;
    private String userEmail;
    private String message;
    private Notification.Type type;
    private String relatedId;
    private Boolean isRead;
    private LocalDateTime createdAt;
}
