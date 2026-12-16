package com.web.facilityflow.model;


import lombok.Data;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.DBRef;
import org.springframework.data.mongodb.core.mapping.Document;
import java.time.LocalDateTime;
import java.util.List;

@Document(collection = "tickets")
@Data
public class Ticket {
    @Id
    private String id;
    private String resourceId;// optional

    @DBRef
    private User user;
    private String category;
    private String description;
    private Priority priority;
    private String contactDetails;
    private Status status;// OPEN, IN_PROGRESS, RESOLVED, CLOSED, REJECTED
    @DBRef
    private User assignedTo; // userId of technician
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    public enum Priority {
        LOW, MEDIUM, HIGH
    }

    public enum Status {
        OPEN, IN_PROGRESS, RESOLVED, CLOSED, REJECTED
    }
}
