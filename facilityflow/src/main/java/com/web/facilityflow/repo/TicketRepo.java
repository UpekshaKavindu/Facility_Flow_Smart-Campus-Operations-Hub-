package com.web.facilityflow.repo;

import com.web.facilityflow.model.Ticket;
import com.web.facilityflow.model.User;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.List;

public interface TicketRepo extends MongoRepository<Ticket, String> {
    // User object
    List<Ticket> findByUser(User user);

    // User ID
    List<Ticket> findByUserId(String userId);

    // Assigned technician (User object)
    List<Ticket> findByAssignedTo(User assignedTo);

    // Status
    List<Ticket> findByStatus(Ticket.Status status);
}
