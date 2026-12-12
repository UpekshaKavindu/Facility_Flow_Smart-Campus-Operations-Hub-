package com.web.facilityflow.services;

import com.web.facilityflow.dto.BookingRequest;
import com.web.facilityflow.dto.BookingResponse;
import com.web.facilityflow.exceptions.BadRequestException;
import com.web.facilityflow.exceptions.ConflictException;
import com.web.facilityflow.exceptions.ResourceNotFoundException;
import com.web.facilityflow.model.*;
import com.web.facilityflow.repo.BookingRepo;
import com.web.facilityflow.repo.ResourceRepo;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.modelmapper.ModelMapper;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class BookingServiceTest {

    @Mock private BookingRepo bookingRepository;
    @Mock private ResourceRepo resourceRepository;
    @Mock private NotificationService notificationService;
    @Mock private UserService userService;
    @Mock private ModelMapper modelMapper;

    @InjectMocks private BookingService bookingService;

    private User testUser;
    private Resource testResource;
    private BookingRequest validRequest;

    @BeforeEach
    void setUp() {
        testUser = User.builder()
                .id("user1").email("u@test.com").name("Test User")
                .roles(Role.ROLE_USER).build();

        testResource = new Resource();
        testResource.setId("res1");
        testResource.setStatus(Resource.Status.ACTIVE);

        validRequest = new BookingRequest();
        validRequest.setResourceId("res1");
        validRequest.setStartTime(LocalDateTime.now().plusDays(1));
        validRequest.setEndTime(LocalDateTime.now().plusDays(1).plusHours(2));
        validRequest.setPurpose("Study session");
        validRequest.setAttendees(10);
    }

    // ---------- CREATE BOOKING ----------

    @Test
    void createBooking_shouldSucceed_whenNoConflict() {
        when(resourceRepository.findById("res1")).thenReturn(Optional.of(testResource));
        when(bookingRepository.findConflictingBookings(any(), any(), any(), any()))
                .thenReturn(List.of());
        when(userService.getCurrentUser()).thenReturn(testUser);

        Booking mapped = new Booking();
        when(modelMapper.map(validRequest, Booking.class)).thenReturn(mapped);

        Booking saved = new Booking();
        saved.setId("b1");
        saved.setUser(testUser);
        saved.setStatus(Booking.Status.PENDING);
        when(bookingRepository.save(any(Booking.class))).thenReturn(saved);
        when(modelMapper.map(any(Booking.class), eq(BookingResponse.class)))
                .thenReturn(new BookingResponse());

        BookingResponse result = bookingService.createBooking(validRequest);

        assertNotNull(result);
        verify(bookingRepository).save(any(Booking.class));
        verify(notificationService).createNotificationForAdmins(anyString(), eq(Notification.Type.BOOKING), anyString());
    }

    @Test
    void createBooking_shouldThrow_whenResourceNotFound() {
        when(resourceRepository.findById("res1")).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class,
                () -> bookingService.createBooking(validRequest));
    }

    @Test
    void createBooking_shouldThrowConflict_whenOverlapping() {
        when(resourceRepository.findById("res1")).thenReturn(Optional.of(testResource));
        when(bookingRepository.findConflictingBookings(any(), any(), any(), any()))
                .thenReturn(List.of(new Booking())); // simulate conflict

        ConflictException ex = assertThrows(ConflictException.class,
                () -> bookingService.createBooking(validRequest));
        assertTrue(ex.getMessage().contains("already booked"));
        verify(bookingRepository, never()).save(any());
    }

    // ---------- APPROVE ----------

    @Test
    void approveBooking_shouldSucceed_whenPending() {
        Booking booking = new Booking();
        booking.setId("b1");
        booking.setUser(testUser);
        booking.setStatus(Booking.Status.PENDING);

        when(bookingRepository.findById("b1")).thenReturn(Optional.of(booking));
        when(bookingRepository.save(any())).thenReturn(booking);
        when(modelMapper.map(any(Booking.class), eq(BookingResponse.class)))
                .thenReturn(new BookingResponse());

        bookingService.approveBooking("b1");

        assertEquals(Booking.Status.APPROVED, booking.getStatus());
        verify(notificationService).createNotification(eq("user1"), anyString(),
                eq(Notification.Type.BOOKING), eq("b1"));
    }

    @Test
    void approveBooking_shouldThrow_whenNotPending() {
        Booking booking = new Booking();
        booking.setStatus(Booking.Status.APPROVED);
        when(bookingRepository.findById("b1")).thenReturn(Optional.of(booking));

        assertThrows(BadRequestException.class,
                () -> bookingService.approveBooking("b1"));
    }

    // ---------- REJECT ----------

    @Test
    void rejectBooking_shouldSetReasonAndNotify() {
        Booking booking = new Booking();
        booking.setId("b1");
        booking.setUser(testUser);
        booking.setStatus(Booking.Status.PENDING);

        when(bookingRepository.findById("b1")).thenReturn(Optional.of(booking));
        when(bookingRepository.save(any())).thenReturn(booking);
        when(modelMapper.map(any(Booking.class), eq(BookingResponse.class)))
                .thenReturn(new BookingResponse());

        bookingService.rejectBooking("b1", "Room under maintenance");

        assertEquals(Booking.Status.REJECTED, booking.getStatus());
        assertEquals("Room under maintenance", booking.getRejectionReason());
        verify(notificationService).createNotification(eq("user1"),
                contains("Room under maintenance"), eq(Notification.Type.BOOKING), eq("b1"));
    }

    // ---------- CANCEL ----------

    @Test
    void cancelBooking_shouldSucceed_forOwnerOnApproved() {
        Booking booking = new Booking();
        booking.setId("b1");
        booking.setUser(testUser);
        booking.setStatus(Booking.Status.APPROVED);

        when(bookingRepository.findById("b1")).thenReturn(Optional.of(booking));
        when(userService.getCurrentUser()).thenReturn(testUser);
        when(bookingRepository.save(any())).thenReturn(booking);
        when(modelMapper.map(any(Booking.class), eq(BookingResponse.class)))
                .thenReturn(new BookingResponse());

        bookingService.cancelBooking("b1");

        assertEquals(Booking.Status.CANCELLED, booking.getStatus());
    }

    @Test
    void cancelBooking_shouldThrow_forNonOwnerNonAdmin() {
        Booking booking = new Booking();
        booking.setUser(User.builder().id("other").build());
        booking.setStatus(Booking.Status.APPROVED);
        when(bookingRepository.findById("b1")).thenReturn(Optional.of(booking));
        when(userService.getCurrentUser()).thenReturn(testUser); // different user

        assertThrows(BadRequestException.class,
                () -> bookingService.cancelBooking("b1"));
    }

    @Test
    void cancelBooking_shouldThrow_whenNotApproved() {
        Booking booking = new Booking();
        booking.setUser(testUser);
        booking.setStatus(Booking.Status.PENDING);
        when(bookingRepository.findById("b1")).thenReturn(Optional.of(booking));
        when(userService.getCurrentUser()).thenReturn(testUser);

        assertThrows(BadRequestException.class,
                () -> bookingService.cancelBooking("b1"));
    }
}