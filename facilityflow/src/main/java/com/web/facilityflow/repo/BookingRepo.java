package com.web.facilityflow.repo;


import com.web.facilityflow.model.Booking;
import com.web.facilityflow.model.User;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.data.mongodb.repository.Query;

import java.time.LocalDateTime;
import java.util.List;

public interface BookingRepo extends MongoRepository<Booking, String> {
    // User object  bookings search
    List<Booking> findByUser(User user);

    List<Booking> findByUserId(String userId);

    // Resource ID and excluded statuses
    @Query("{ 'resourceId': ?0, 'startTime': { $lt: ?2 }, 'endTime': { $gt: ?1 }, 'status': { $nin: ?3 } }")
    List<Booking> findConflictingBookings(String resourceId, LocalDateTime start, LocalDateTime end, List<Booking.Status> excludedStatuses);
}
