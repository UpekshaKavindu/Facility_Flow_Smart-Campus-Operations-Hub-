package com.web.facilityflow.model;

import lombok.Data;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;
import java.time.LocalDateTime;

@Document(collection = "attachments")
@Data
public class Attachment {
    @Id
    private String id;
    private String ticketId;
    private String fileName;
    private String filePath; // stored on server or cloud URL
    private LocalDateTime uploadedAt;
}
