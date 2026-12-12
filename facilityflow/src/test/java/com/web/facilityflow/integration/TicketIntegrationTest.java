package com.web.facilityflow.integration;

import com.web.facilityflow.dto.CommentRequest;
import com.web.facilityflow.dto.TicketRequest;
import com.web.facilityflow.model.*;
import com.web.facilityflow.repo.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.testcontainers.containers.MongoDBContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import tools.jackson.databind.ObjectMapper;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@Testcontainers
class TicketIntegrationTest {

    @Container
    static final MongoDBContainer MONGO = new MongoDBContainer("mongo:7.0");

    @DynamicPropertySource
    static void props(DynamicPropertyRegistry r) {
        r.add("spring.mongodb.uri", MONGO::getReplicaSetUrl);
        r.add("spring.mongodb.database", () -> "ff-ticket-test");
    }

    @Autowired MockMvc mockMvc;
    @Autowired ObjectMapper objectMapper;
    @Autowired TicketRepo ticketRepo;
    @Autowired CommentRepo commentRepo;
    @Autowired AttachmentRepo attachmentRepo;
    @Autowired UserRepo userRepo;
    @Autowired ResourceRepo resourceRepo;

    private User testUser;
    private User adminUser;
    private User technicianUser;
    private Resource testResource;

    @BeforeEach
    void setUp() {
        ticketRepo.deleteAll();
        commentRepo.deleteAll();
        attachmentRepo.deleteAll();
        resourceRepo.deleteAll();
        userRepo.deleteAll();

        testUser = userRepo.save(User.builder()
                .email("student@test.edu").name("Test Student")
                .password("x").roles(Role.ROLE_USER).build());

        adminUser = userRepo.save(User.builder()
                .email("admin@test.edu").name("Admin")
                .password("x").roles(Role.ROLE_ADMIN).build());

        technicianUser = userRepo.save(User.builder()
                .email("tech@test.edu").name("Tech")
                .password("x").roles(Role.ROLE_TECHNICIAN).build());

        testResource = new Resource();
        testResource.setName("Lab 1");
        testResource.setType("Lab");
        testResource.setCapacity(30);
        testResource.setLocation("Block C");
        testResource.setStatus(Resource.Status.ACTIVE);
        testResource = resourceRepo.save(testResource);
    }

    private UsernamePasswordAuthenticationToken asUser() {
        return new UsernamePasswordAuthenticationToken(
                testUser, null,
                List.of(new SimpleGrantedAuthority("ROLE_USER")));
    }

    private UsernamePasswordAuthenticationToken asAdmin() {
        return new UsernamePasswordAuthenticationToken(
                adminUser, null,
                List.of(new SimpleGrantedAuthority("ROLE_ADMIN")));
    }

    private UsernamePasswordAuthenticationToken asTechnician() {
        return new UsernamePasswordAuthenticationToken(
                technicianUser, null,
                List.of(new SimpleGrantedAuthority("ROLE_TECHNICIAN")));
    }

    private TicketRequest validTicketRequest() {
        TicketRequest req = new TicketRequest();
        req.setCategory("Electrical");
        req.setDescription("Light broken in Lab 3");
        req.setPriority(Ticket.Priority.HIGH);
        req.setContactDetails("student@test.edu");
        return req;
    }

    private MockMultipartFile ticketPart(TicketRequest req) {
        return new MockMultipartFile(
                "ticket", "", MediaType.APPLICATION_JSON_VALUE,
                objectMapper.writeValueAsBytes(req));
    }

    // ================================================================
    // TEST 1: Create ticket persists correctly
    // ================================================================
    @Test
    void createTicket_persistsSuccessfully() throws Exception {
        TicketRequest req = validTicketRequest();

        mockMvc.perform(multipart("/api/tickets")
                        .file(ticketPart(req))
                        .with(authentication(asUser())))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").exists())
                .andExpect(jsonPath("$.status").value("OPEN"))
                .andExpect(jsonPath("$.category").value("Electrical"));

        assertEquals(1, ticketRepo.count());
        Ticket saved = ticketRepo.findAll().get(0);
        assertEquals(Ticket.Status.OPEN, saved.getStatus());
        assertEquals(testUser.getId(), saved.getUser().getId());
        assertEquals("Electrical", saved.getCategory());
    }

    // ================================================================
    // TEST 2: Create ticket with attachments (max 3)
    // ================================================================
    @Test
    void createTicket_withAttachments_persistsUpTo3Files() throws Exception {
        TicketRequest req = validTicketRequest();

        MockMultipartFile f1 = new MockMultipartFile("files", "a.png", "image/png", "fake1".getBytes());
        MockMultipartFile f2 = new MockMultipartFile("files", "b.png", "image/png", "fake2".getBytes());
        MockMultipartFile f3 = new MockMultipartFile("files", "c.png", "image/png", "fake3".getBytes());
        MockMultipartFile f4 = new MockMultipartFile("files", "d.png", "image/png", "fake4".getBytes());

        mockMvc.perform(multipart("/api/tickets")
                        .file(ticketPart(req))
                        .file(f1).file(f2).file(f3).file(f4)
                        .with(authentication(asUser())))
                .andExpect(status().isCreated());

        assertEquals(1, ticketRepo.count());
        String ticketId = ticketRepo.findAll().get(0).getId();
        // Only 3 attachments should be saved (max 3 rule)
        assertEquals(3, attachmentRepo.countByTicketId(ticketId));
    }

    // ================================================================
    // TEST 3: Get tickets — user sees own
    // ================================================================
    @Test
    void getTickets_asUser_seesOwnTickets() throws Exception {
        // Create a ticket as user
        mockMvc.perform(multipart("/api/tickets")
                        .file(ticketPart(validTicketRequest()))
                        .with(authentication(asUser())))
                .andExpect(status().isCreated());

        mockMvc.perform(get("/api/tickets").with(authentication(asUser())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1));
    }

    // ================================================================
    // TEST 4: Get tickets — admin sees all
    // ================================================================
    @Test
    void getTickets_asAdmin_seesAll() throws Exception {
        // Create ticket as user
        mockMvc.perform(multipart("/api/tickets")
                        .file(ticketPart(validTicketRequest()))
                        .with(authentication(asUser())))
                .andExpect(status().isCreated());

        // Admin sees all
        mockMvc.perform(get("/api/tickets").with(authentication(asAdmin())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1));
    }

    // ================================================================
    // TEST 5: Assign technician — admin only
    // ================================================================
    @Test
    void assignTechnician_asAdmin_ok() throws Exception {
        String ticketId = createTicketAndGetId();

        mockMvc.perform(put("/api/tickets/" + ticketId + "/assign")
                        .with(authentication(asAdmin()))
                        .param("technicianId", technicianUser.getId()))
                .andExpect(status().isOk());

        Ticket updated = ticketRepo.findById(ticketId).orElseThrow();
        assertNotNull(updated.getAssignedTo());
        assertEquals(technicianUser.getId(), updated.getAssignedTo().getId());
    }

    @Test
    void assignTechnician_asTechnician_forbidden() throws Exception {
        String ticketId = createTicketAndGetId();

        mockMvc.perform(put("/api/tickets/" + ticketId + "/assign")
                        .with(authentication(asTechnician()))
                        .param("technicianId", technicianUser.getId()))
                .andExpect(status().isForbidden());
    }

    // ================================================================
    // TEST 6: Update status — technician/admin only
    // ================================================================
    @Test
    void updateStatus_asTechnician_ok() throws Exception {
        String ticketId = createTicketAndGetId();

        mockMvc.perform(put("/api/tickets/" + ticketId + "/status")
                        .with(authentication(asTechnician()))
                        .param("status", "IN_PROGRESS"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("IN_PROGRESS"));

        assertEquals(Ticket.Status.IN_PROGRESS,
                ticketRepo.findById(ticketId).orElseThrow().getStatus());
    }

    @Test
    void updateStatus_asUser_forbidden() throws Exception {
        String ticketId = createTicketAndGetId();

        mockMvc.perform(put("/api/tickets/" + ticketId + "/status")
                        .with(authentication(asUser()))
                        .param("status", "RESOLVED"))
                .andExpect(status().isForbidden());

        // Verify status unchanged
        assertEquals(Ticket.Status.OPEN,
                ticketRepo.findById(ticketId).orElseThrow().getStatus());
    }

    // ================================================================
    // TEST 7: Full ticket lifecycle
    // ================================================================
    @Test
    void fullTicketLifecycle_createAssignResolve() throws Exception {
        String ticketId = createTicketAndGetId();
        assertEquals(Ticket.Status.OPEN, ticketRepo.findById(ticketId).orElseThrow().getStatus());

        // Admin assigns technician
        mockMvc.perform(put("/api/tickets/" + ticketId + "/assign")
                        .with(authentication(asAdmin()))
                        .param("technicianId", technicianUser.getId()))
                .andExpect(status().isOk());

        // Technician moves to IN_PROGRESS
        mockMvc.perform(put("/api/tickets/" + ticketId + "/status")
                        .with(authentication(asTechnician()))
                        .param("status", "IN_PROGRESS"))
                .andExpect(status().isOk());

        // Technician resolves
        mockMvc.perform(put("/api/tickets/" + ticketId + "/status")
                        .with(authentication(asTechnician()))
                        .param("status", "RESOLVED"))
                .andExpect(status().isOk());

        Ticket finalState = ticketRepo.findById(ticketId).orElseThrow();
        assertEquals(Ticket.Status.RESOLVED, finalState.getStatus());
        assertEquals(technicianUser.getId(), finalState.getAssignedTo().getId());
    }

    // ================================================================
    // TEST 8: Comments — owner can add
    // ================================================================
    @Test
    void addComment_asOwner_ok() throws Exception {
        String ticketId = createTicketAndGetId();

        CommentRequest req = new CommentRequest();
        req.setContent("Any update?");

        mockMvc.perform(post("/api/tickets/" + ticketId + "/comments")
                        .with(authentication(asUser()))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.content").value("Any update?"));

        assertEquals(1, commentRepo.findByTicketIdOrderByCreatedAtAsc(ticketId).size());
    }

    // ================================================================
    // TEST 9: Comment by stranger — 400/403
    // ================================================================
    @Test
    void addComment_byUnrelatedUser_denied() throws Exception {
        String ticketId = createTicketAndGetId();

        // Create a stranger user
        User stranger = userRepo.save(User.builder()
                .email("stranger@test.edu").name("Stranger")
                .password("x").roles(Role.ROLE_USER).build());

        UsernamePasswordAuthenticationToken strangerAuth =
                new UsernamePasswordAuthenticationToken(
                        stranger, null,
                        List.of(new SimpleGrantedAuthority("ROLE_USER")));

        CommentRequest req = new CommentRequest();
        req.setContent("Spam");

        // The service throws BadRequestException → GlobalExceptionHandler → 400
        mockMvc.perform(post("/api/tickets/" + ticketId + "/comments")
                        .with(authentication(strangerAuth))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isBadRequest());
    }

    // ================================================================
    // TEST 10: Unauthenticated — 401
    // ================================================================
    @Test
    void createTicket_unauthenticated_returns401() throws Exception {
        mockMvc.perform(multipart("/api/tickets")
                        .file(ticketPart(validTicketRequest())))
                .andExpect(status().isUnauthorized());
    }

    // ================================================================
    // Helper: create ticket and return its ID
    // ================================================================
    private String createTicketAndGetId() throws Exception {
        String body = mockMvc.perform(multipart("/api/tickets")
                        .file(ticketPart(validTicketRequest()))
                        .with(authentication(asUser())))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return objectMapper.readTree(body).get("id").asText();
    }
}