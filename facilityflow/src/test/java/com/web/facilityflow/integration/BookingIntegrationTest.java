package com.web.facilityflow.integration;

import com.web.facilityflow.dto.BookingRequest;
import com.web.facilityflow.model.Booking;
import com.web.facilityflow.model.Resource;
import com.web.facilityflow.model.Role;
import com.web.facilityflow.model.User;
import com.web.facilityflow.repo.BookingRepo;
import com.web.facilityflow.repo.ResourceRepo;
import com.web.facilityflow.repo.UserRepo;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.testcontainers.containers.MongoDBContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import tools.jackson.databind.ObjectMapper;

import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@Testcontainers
class BookingIntegrationTest {

    // ---------- Testcontainers MongoDB ----------
    @Container
    static final MongoDBContainer MONGO = new MongoDBContainer("mongo:7.0");

    @DynamicPropertySource
    static void props(DynamicPropertyRegistry r) {
        r.add("spring.mongodb.uri", MONGO::getReplicaSetUrl);
        r.add("spring.mongodb.database", () -> "ff-integration-test");
    }

    @Autowired MockMvc mockMvc;
    @Autowired ObjectMapper objectMapper;
    @Autowired BookingRepo bookingRepo;
    @Autowired ResourceRepo resourceRepo;
    @Autowired UserRepo userRepo;

    private User testUser;
    private Resource testResource;
    private User adminUser;

    @BeforeEach
    void setUp() {
        // Clean database before each test
        bookingRepo.deleteAll();
        resourceRepo.deleteAll();
        userRepo.deleteAll();

        // Seed a user
        testUser = userRepo.save(User.builder()
                .email("student@test.edu")
                .name("Test Student")
                .password("irrelevant")
                .roles(Role.ROLE_USER)
                .build());

        adminUser = userRepo.save(User.builder()
                .email("admin@test.edu")
                .name("Admin")
                .password("irrelevant")
                .roles(Role.ROLE_ADMIN)
                .build());

        // Seed a resource
        testResource = new Resource();
        testResource.setName("Lab 1");
        testResource.setType("Lab");
        testResource.setCapacity(30);
        testResource.setLocation("Block C");
        testResource.setStatus(Resource.Status.ACTIVE);
        testResource = resourceRepo.save(testResource);
    }

    // Helper: build Authentication token
    private UsernamePasswordAuthenticationToken asUser() {
        return new UsernamePasswordAuthenticationToken(
                testUser
                , null,
                List.of(new SimpleGrantedAuthority("ROLE_USER")));
    }

    private UsernamePasswordAuthenticationToken asAdmin() {
        return new UsernamePasswordAuthenticationToken(
                adminUser, null,
                List.of(new SimpleGrantedAuthority("ROLE_ADMIN")));
    }

    // ================================================================
    // TEST 1: First booking succeeds
    // ================================================================
    @Test
    void createBooking_persistsSuccessfully() throws Exception {
        LocalDateTime start = LocalDateTime.now().plusDays(2).withNano(0);
        LocalDateTime end = start.plusHours(2);

        BookingRequest req = new BookingRequest();
        req.setResourceId(testResource.getId());
        req.setStartTime(start);
        req.setEndTime(end);
        req.setPurpose("Study");
        req.setAttendees(5);

        mockMvc.perform(post("/api/bookings")
                        .with(authentication(asUser()))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").exists())
                .andExpect(jsonPath("$.status").value("PENDING"));

        // Verify DB
        assertEquals(1, bookingRepo.count());
        Booking saved = bookingRepo.findAll().get(0);
        assertEquals(Booking.Status.PENDING, saved.getStatus());
        assertEquals(testUser.getId(), saved.getUser().getId());
    }

    // ================================================================
    // TEST 2: Overlapping booking is rejected with 409
    // ================================================================
    @Test
    void createBooking_overlapping_returns409() throws Exception {
        LocalDateTime start = LocalDateTime.now().plusDays(2).withNano(0);
        LocalDateTime end = start.plusHours(2);

        // First booking
        BookingRequest first = new BookingRequest();
        first.setResourceId(testResource.getId());
        first.setStartTime(start);
        first.setEndTime(end);
        first.setPurpose("First");
        first.setAttendees(5);

        mockMvc.perform(post("/api/bookings")
                        .with(authentication(asUser()))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(first)))
                .andExpect(status().isCreated());

        // Overlapping booking (30 min into first, extends 30 min past)
        BookingRequest overlapping = new BookingRequest();
        overlapping.setResourceId(testResource.getId());
        overlapping.setStartTime(start.plusMinutes(30));
        overlapping.setEndTime(end.plusMinutes(30));
        overlapping.setPurpose("Overlap");
        overlapping.setAttendees(3);

        mockMvc.perform(post("/api/bookings")
                        .with(authentication(asUser()))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(overlapping)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value(
                        org.hamcrest.Matchers.containsString("already booked")));

        // Still only 1 booking in DB
        assertEquals(1, bookingRepo.count());
    }

    // ================================================================
    // TEST 3: Adjacent (touching) slots do NOT conflict
    // ================================================================
    @Test
    void createBooking_adjacentSlots_noConflict() throws Exception {
        LocalDateTime start = LocalDateTime.now().plusDays(2).withNano(0);
        LocalDateTime mid = start.plusHours(2);

        // First booking: 10:00-12:00
        BookingRequest first = new BookingRequest();
        first.setResourceId(testResource.getId());
        first.setStartTime(start);
        first.setEndTime(mid);
        first.setPurpose("First");
        first.setAttendees(5);

        mockMvc.perform(post("/api/bookings")
                        .with(authentication(asUser()))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(first)))
                .andExpect(status().isCreated());

        // Second booking starts exactly when first ends: 12:00-13:00
        BookingRequest second = new BookingRequest();
        second.setResourceId(testResource.getId());
        second.setStartTime(mid);
        second.setEndTime(mid.plusHours(1));
        second.setPurpose("Second");
        second.setAttendees(5);

        mockMvc.perform(post("/api/bookings")
                        .with(authentication(asUser()))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(second)))
                .andExpect(status().isCreated());

        assertEquals(2, bookingRepo.count());
    }

    // ================================================================
    // TEST 4: Cancelled booking does NOT block new ones
    // ================================================================
    @Test
    void cancelledBooking_doesNotBlockNewBooking() throws Exception {
        LocalDateTime start = LocalDateTime.now().plusDays(2).withNano(0);
        LocalDateTime end = start.plusHours(2);

        // Seed a CANCELLED booking directly (bypasses service)
        Booking cancelled = new Booking();
        cancelled.setResourceId(testResource.getId());
        cancelled.setUser(testUser);
        cancelled.setStartTime(start);
        cancelled.setEndTime(end);
        cancelled.setStatus(Booking.Status.CANCELLED);
        cancelled.setCreatedAt(LocalDateTime.now());
        cancelled.setUpdatedAt(LocalDateTime.now());
        bookingRepo.save(cancelled);

        // Same slot should now be bookable
        BookingRequest req = new BookingRequest();
        req.setResourceId(testResource.getId());
        req.setStartTime(start);
        req.setEndTime(end);
        req.setPurpose("New");
        req.setAttendees(5);

        mockMvc.perform(post("/api/bookings")
                        .with(authentication(asUser()))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isCreated());

        assertEquals(2, bookingRepo.count());
    }

    // ================================================================
    // TEST 5: Rejected booking does NOT block new ones
    // ================================================================
    @Test
    void rejectedBooking_doesNotBlockNewBooking() throws Exception {
        LocalDateTime start = LocalDateTime.now().plusDays(2).withNano(0);
        LocalDateTime end = start.plusHours(2);

        Booking rejected = new Booking();
        rejected.setResourceId(testResource.getId());
        rejected.setUser(testUser);
        rejected.setStartTime(start);
        rejected.setEndTime(end);
        rejected.setStatus(Booking.Status.REJECTED);
        rejected.setCreatedAt(LocalDateTime.now());
        rejected.setUpdatedAt(LocalDateTime.now());
        bookingRepo.save(rejected);

        BookingRequest req = new BookingRequest();
        req.setResourceId(testResource.getId());
        req.setStartTime(start);
        req.setEndTime(end);
        req.setPurpose("New");
        req.setAttendees(5);

        mockMvc.perform(post("/api/bookings")
                        .with(authentication(asUser()))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isCreated());
    }

    // ================================================================
    // TEST 6: Full lifecycle: create → approve → cancel
    // ================================================================
    @Test
    void fullBookingLifecycle_createApproveCancel() throws Exception {
        LocalDateTime start = LocalDateTime.now().plusDays(3).withNano(0);
        LocalDateTime end = start.plusHours(1);

        BookingRequest req = new BookingRequest();
        req.setResourceId(testResource.getId());
        req.setStartTime(start);
        req.setEndTime(end);
        req.setPurpose("Demo");
        req.setAttendees(4);

        // 1. Create as USER
        String body = mockMvc.perform(post("/api/bookings")
                        .with(authentication(asUser()))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();

        String bookingId = objectMapper.readTree(body).get("id").asText();
        assertEquals(Booking.Status.PENDING,
                bookingRepo.findById(bookingId).orElseThrow().getStatus());

        // 2. Approve as ADMIN
        mockMvc.perform(put("/api/bookings/" + bookingId + "/approve")
                        .with(authentication(asAdmin())))
                .andExpect(status().isOk());

        assertEquals(Booking.Status.APPROVED,
                bookingRepo.findById(bookingId).orElseThrow().getStatus());

        // 3. Cancel as USER (owner)
        mockMvc.perform(put("/api/bookings/" + bookingId + "/cancel")
                        .with(authentication(asUser())))
                .andExpect(status().isOk());

        assertEquals(Booking.Status.CANCELLED,
                bookingRepo.findById(bookingId).orElseThrow().getStatus());
    }

    // ================================================================
    // TEST 7: Reject workflow with reason
    // ================================================================
    @Test
    void rejectBooking_setsReasonAndStatus() throws Exception {
        LocalDateTime start = LocalDateTime.now().plusDays(3).withNano(0);
        LocalDateTime end = start.plusHours(1);

        BookingRequest req = new BookingRequest();
        req.setResourceId(testResource.getId());
        req.setStartTime(start);
        req.setEndTime(end);
        req.setPurpose("Demo");
        req.setAttendees(4);

        String body = mockMvc.perform(post("/api/bookings")
                        .with(authentication(asUser()))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();

        String bookingId = objectMapper.readTree(body).get("id").asText();

        mockMvc.perform(put("/api/bookings/" + bookingId + "/reject")
                        .with(authentication(asAdmin()))
                        .param("reason", "Room under maintenance"))
                .andExpect(status().isOk());

        Booking updated = bookingRepo.findById(bookingId).orElseThrow();
        assertEquals(Booking.Status.REJECTED, updated.getStatus());
        assertEquals("Room under maintenance", updated.getRejectionReason());
    }

    // ================================================================
    // TEST 8: Unauthenticated request → 401
    // ================================================================
    @Test
    void createBooking_unauthenticated_returns401() throws Exception {
        BookingRequest req = new BookingRequest();
        req.setResourceId(testResource.getId());
        req.setStartTime(LocalDateTime.now().plusDays(2));
        req.setEndTime(LocalDateTime.now().plusDays(2).plusHours(1));
        req.setPurpose("Test");
        req.setAttendees(5);

        mockMvc.perform(post("/api/bookings")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isUnauthorized());
    }

    // ================================================================
    // TEST 9: USER cannot access admin-only endpoint → 403
    // ================================================================
    @Test
    void getAllBookings_asUser_returns403() throws Exception {
        mockMvc.perform(get("/api/bookings")
                        .with(authentication(asUser())))
                .andExpect(status().isForbidden());
    }

    // ================================================================
    // TEST 10: Validation — past startTime → 400
    // ================================================================
    @Test
    void createBooking_pastStartTime_returns400() throws Exception {
        BookingRequest req = new BookingRequest();
        req.setResourceId(testResource.getId());
        req.setStartTime(LocalDateTime.now().minusDays(1)); // past!
        req.setEndTime(LocalDateTime.now().plusHours(1));
        req.setPurpose("Invalid");
        req.setAttendees(5);

        mockMvc.perform(post("/api/bookings")
                        .with(authentication(asUser()))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isBadRequest());
    }
}