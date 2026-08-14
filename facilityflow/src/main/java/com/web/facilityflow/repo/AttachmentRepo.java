package com.web.facilityflow.repo;

import com.web.facilityflow.model.Attachment;
import org.springframework.data.mongodb.repository.MongoRepository;
import java.util.List;

public interface AttachmentRepo extends MongoRepository<Attachment, String> {
    List<Attachment> findByTicketId(String ticketId);
    long countByTicketId(String ticketId);
}
