package com.web.facilityflow.services;

import com.web.facilityflow.dto.BookingRequest;
import com.web.facilityflow.dto.BookingResponse;
import com.web.facilityflow.exceptions.BadRequestException;
import com.web.facilityflow.exceptions.ConflictException;
import com.web.facilityflow.exceptions.ResourceNotFoundException;
import com.web.facilityflow.model.*;
import com.web.facilityflow.repo.BookingRepo;
import com.web.facilityflow.repo.ResourceRepo;
import lombok.RequiredArgsConstructor;
import org.modelmapper.ModelMapper;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

@SuppressWarnings("SpringJavaInjectionPointsAutowiringInspection")
@Service
@RequiredArgsConstructor
public class BookingService {
    private final BookingRepo bookingRepository;
    private final ResourceRepo resourceRepository;
    private final NotificationService notificationService;
    private final UserService userService;
    private final ModelMapper modelMapper;

    @Transactional
    public BookingResponse createBooking(BookingRequest request) {
        resourceRepository.findById(request.getResourceId())
                .orElseThrow(() -> new ResourceNotFoundException("Resource not found"));

        // Conflict check
        List<Booking.Status> excluded = List.of(Booking.Status.REJECTED, Booking.Status.CANCELLED);
        List<Booking> conflicts = bookingRepository.findConflictingBookings(
                request.getResourceId(),
                request.getStartTime(),
                request.getEndTime(),
                excluded
        );
        if (!conflicts.isEmpty()) {
            throw new ConflictException("Resource is already booked for the selected time range");
        }

        User currentUser = userService.getCurrentUser();

        Booking booking = new Booking();
        booking.setResourceId(request.getResourceId());
        booking.setStartTime(request.getStartTime());
        booking.setEndTime(request.getEndTime());
        booking.setPurpose(request.getPurpose());
        booking.setAttendees(request.getAttendees());

        booking.setUser(currentUser);
        booking.setStatus(Booking.Status.PENDING);
        booking.setCreatedAt(LocalDateTime.now());
        booking.setUpdatedAt(LocalDateTime.now());

        Booking saved = bookingRepository.save(booking);

        notificationService.createNotificationForAdmins(
                "New booking request from " + currentUser.getName(),
                Notification.Type.BOOKING,
                saved.getId()
        );

        return mapToResponse(saved);
    }

    public List<BookingResponse> getUserBookings() {
        User currentUser = userService.getCurrentUser();
        List<Booking> bookings = bookingRepository.findByUser(currentUser);
        return bookings.stream().map(this::mapToResponse).collect(Collectors.toList());
    }

    @PreAuthorize("hasRole('ADMIN')")
    public List<BookingResponse> getAllBookings(String resourceId, Booking.Status status, LocalDateTime start, LocalDateTime end) {
        List<Booking> bookings = bookingRepository.findAll();
        return bookings.stream().map(this::mapToResponse).collect(Collectors.toList());
    }

    @Transactional
    @PreAuthorize("hasRole('ADMIN')")
    public BookingResponse approveBooking(String bookingId) {
        Booking booking = getBooking(bookingId);
        if (booking.getStatus() != Booking.Status.PENDING) {
            throw new BadRequestException("Only pending bookings can be approved");
        }
        booking.setStatus(Booking.Status.APPROVED);
        booking.setUpdatedAt(LocalDateTime.now());
        Booking updated = bookingRepository.save(booking);

        notificationService.createNotification(
                booking.getUser().getId(),
                "Your booking request has been APPROVED",
                Notification.Type.BOOKING,
                booking.getId()
        );
        return mapToResponse(updated);
    }

    @Transactional
    @PreAuthorize("hasRole('ADMIN')")
    public BookingResponse rejectBooking(String bookingId, String reason) {
        Booking booking = getBooking(bookingId);
        if (booking.getStatus() != Booking.Status.PENDING) {
            throw new BadRequestException("Only pending bookings can be rejected");
        }
        booking.setStatus(Booking.Status.REJECTED);
        booking.setRejectionReason(reason);
        booking.setUpdatedAt(LocalDateTime.now());
        Booking updated = bookingRepository.save(booking);

        notificationService.createNotification(
                booking.getUser().getId(),
                "Your booking request has been REJECTED. Reason: " + reason,
                Notification.Type.BOOKING,
                booking.getId()
        );
        return mapToResponse(updated);
    }

    @Transactional
    public BookingResponse cancelBooking(String bookingId) {
        Booking booking = getBooking(bookingId);
        User currentUser = userService.getCurrentUser();
        if (!booking.getUser().getId().equals(currentUser.getId()) && currentUser.getRoles() != Role.ROLE_ADMIN) {
            throw new BadRequestException("You are not authorized to cancel this booking");
        }
        if (booking.getStatus() != Booking.Status.APPROVED) {
            throw new BadRequestException("Only approved bookings can be cancelled");
        }
        booking.setStatus(Booking.Status.CANCELLED);
        booking.setUpdatedAt(LocalDateTime.now());
        Booking updated = bookingRepository.save(booking);
        return mapToResponse(updated);
    }

    private Booking getBooking(String id) {
        return bookingRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Booking not found"));
    }

    private BookingResponse mapToResponse(Booking booking) {
        BookingResponse response = modelMapper.map(booking, BookingResponse.class);
        if (booking.getUser() != null) {
            response.setUserId(booking.getUser().getId());
        }
        return response;
    }

    // Exposed for internal tool: returns conflicts for a window.
    public List<Booking> findConflicts(String resourceId, LocalDateTime start, LocalDateTime end,
                                       List<Booking.Status> excluded) {
        return bookingRepository.findConflictingBookings(resourceId, start, end, excluded);
    }

    // Used by the Booking Agent tool. Same rules as createBooking, but acting user is explicit.
    @Transactional
    public BookingResponse createBookingForUser(BookingRequest request, User actingUser) {
        resourceRepository.findById(request.getResourceId())
                .orElseThrow(() -> new ResourceNotFoundException("Resource not found"));
        List<Booking.Status> excluded = List.of(Booking.Status.REJECTED, Booking.Status.CANCELLED);
        if (!bookingRepository.findConflictingBookings(
                request.getResourceId(), request.getStartTime(), request.getEndTime(), excluded).isEmpty()) {
            throw new ConflictException("Resource is already booked for the selected time range");
        }
        Booking booking = new Booking();
        booking.setResourceId(request.getResourceId());
        booking.setStartTime(request.getStartTime());
        booking.setEndTime(request.getEndTime());
        booking.setPurpose(request.getPurpose());
        booking.setAttendees(request.getAttendees());
        booking.setUser(actingUser);
        booking.setStatus(Booking.Status.PENDING);
        booking.setCreatedAt(LocalDateTime.now());
        booking.setUpdatedAt(LocalDateTime.now());
        Booking saved = bookingRepository.save(booking);
        notificationService.createNotificationForAdmins(
                "New booking request from " + actingUser.getName(),
                Notification.Type.BOOKING, saved.getId());
        return mapToResponse(saved);
    }
}