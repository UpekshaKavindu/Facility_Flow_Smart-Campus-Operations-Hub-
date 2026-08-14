package com.web.facilityflow.model;

import lombok.Data;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.DBRef;
import org.springframework.data.mongodb.core.mapping.Document;
import java.time.LocalDateTime;

@Document(collection = "notifications")
@Data
public class Notification {
    @Id
    private String id;
    @DBRef
    private User user;
    private String message;
    private Type type; // "BOOKING", "TICKET", "COMMENT"
    private String relatedId; // bookingId or ticketId
    private boolean isRead;
    private LocalDateTime createdAt;

    public enum Type {
        BOOKING,
        TICKET,
        COMMENT
    }
}
