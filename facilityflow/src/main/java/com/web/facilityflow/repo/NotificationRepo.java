package com.web.facilityflow.repo;

import com.web.facilityflow.model.Notification;
import com.web.facilityflow.model.User;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.List;

public interface NotificationRepo extends MongoRepository<Notification, String> {
    // User object
    List<Notification> findByUserOrderByCreatedAtDesc(User user);

    // User ID
    List<Notification> findByUserIdOrderByCreatedAtDesc(String userId);

    // Unread count
    long countByUserAndIsReadFalse(User user);
    long countByUserIdAndIsReadFalse(String userId);
}
