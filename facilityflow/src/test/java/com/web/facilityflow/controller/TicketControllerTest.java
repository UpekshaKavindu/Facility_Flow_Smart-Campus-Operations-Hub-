package com.web.facilityflow.controller;

import com.web.facilityflow.dto.CommentRequest;
import com.web.facilityflow.dto.CommentResponse;
import com.web.facilityflow.dto.TicketRequest;
import com.web.facilityflow.dto.TicketResponse;
import com.web.facilityflow.model.Ticket;
import com.web.facilityflow.services.CustomUserDetailService;
import com.web.facilityflow.services.JWTService;
import com.web.facilityflow.services.TicketService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.testcontainers.containers.MongoDBContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import tools.jackson.databind.ObjectMapper;   // ← Jackson 3 (Spring Boot 4 standard)

import java.util.List;

import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;
import java.util.List;

@SpringBootTest
@AutoConfigureMockMvc
@Testcontainers
class TicketControllerTest {

    @Container
    static final MongoDBContainer MONGO = new MongoDBContainer("mongo:7.0");

    @DynamicPropertySource
    static void props(DynamicPropertyRegistry r) {
        r.add("spring.mongodb.uri", MONGO::getReplicaSetUrl);
        r.add("spring.mongodb.database", () -> "ff-test");
    }

    @Autowired MockMvc mockMvc;

    @Autowired ObjectMapper objectMapper;

    @MockitoBean
    TicketService ticketService;
    @MockitoBean
    JWTService jwtService;
    @MockitoBean
    CustomUserDetailService userDetailsService;

    private TicketResponse sampleResponse() {
        TicketResponse r = new TicketResponse();
        r.setId("t1");
        r.setCategory("Electrical");
        r.setDescription("Light broken in Lab 3");
        r.setPriority(Ticket.Priority.HIGH);
        r.setStatus(Ticket.Status.OPEN);
        r.setContactDetails("u@test.com");
        return r;
    }

    // ============================================================
    // CREATE TICKET (MULTIPART)
    // ============================================================

    @Test
    void createTicket_withJsonPart_returns201() throws Exception {
        TicketRequest req = new TicketRequest();
        req.setCategory("Electrical");
        req.setDescription("Light broken");
        req.setPriority(Ticket.Priority.HIGH);
        req.setContactDetails("u@test.com");

        when(ticketService.createTicket(any(TicketRequest.class), isNull()))
                .thenReturn(sampleResponse());

        MockMultipartFile ticketPart = new MockMultipartFile(
                "ticket",
                "",
                MediaType.APPLICATION_JSON_VALUE,
                objectMapper.writeValueAsBytes(req)
        );

        mockMvc.perform(multipart("/api/tickets")
                        .file(ticketPart)
                        .with(user("user@test.com").roles("USER")))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value("t1"));

        verify(ticketService).createTicket(any(TicketRequest.class), isNull());
    }

    @Test
    void createTicket_withFiles_returns201() throws Exception {
        TicketRequest req = new TicketRequest();
        req.setCategory("Electrical");
        req.setDescription("Light broken");
        req.setPriority(Ticket.Priority.HIGH);
        req.setContactDetails("u@test.com");

        when(ticketService.createTicket(any(TicketRequest.class), anyList()))
                .thenReturn(sampleResponse());

        MockMultipartFile ticketPart = new MockMultipartFile(
                "ticket", "", MediaType.APPLICATION_JSON_VALUE,
                objectMapper.writeValueAsBytes(req)
        );
        MockMultipartFile file1 = new MockMultipartFile(
                "files", "a.png", "image/png", "fake".getBytes()
        );
        MockMultipartFile file2 = new MockMultipartFile(
                "files", "b.png", "image/png", "fake".getBytes()
        );

        mockMvc.perform(multipart("/api/tickets")
                        .file(ticketPart)
                        .file(file1)
                        .file(file2)
                        .with(user("user@test.com").roles("USER")))
                .andExpect(status().isCreated());

        verify(ticketService).createTicket(any(TicketRequest.class), anyList());
    }

    @Test
    void createTicket_invalidBody_returns400() throws Exception {
        TicketRequest bad = new TicketRequest(); // all blank

        MockMultipartFile ticketPart = new MockMultipartFile(
                "ticket", "", MediaType.APPLICATION_JSON_VALUE,
                objectMapper.writeValueAsBytes(bad)
        );

        mockMvc.perform(multipart("/api/tickets")
                        .file(ticketPart)
                        .with(user("user@test.com").roles("USER")))
                .andExpect(status().isBadRequest());
    }

    @Test
    void createTicket_unauthenticated_returns401() throws Exception {
        TicketRequest req = new TicketRequest();
        req.setCategory("Electrical");
        req.setDescription("Light broken");
        req.setPriority(Ticket.Priority.HIGH);
        req.setContactDetails("u@test.com");

        MockMultipartFile ticketPart = new MockMultipartFile(
                "ticket", "", MediaType.APPLICATION_JSON_VALUE,
                objectMapper.writeValueAsBytes(req)
        );

        // No .with(user(...)) → anonymous
        mockMvc.perform(multipart("/api/tickets").file(ticketPart))
                .andExpect(status().isUnauthorized());
    }

    // ============================================================
    // GET TICKETS (ROLE-AWARE)
    // ============================================================

    @Test
    void getTickets_asUser_returnsOk() throws Exception {
        when(ticketService.getTicketsBasedOnRole())
                .thenReturn(List.of(sampleResponse()));

        mockMvc.perform(get("/api/tickets")
                        .with(user("user@test.com").roles("USER")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value("t1"));
    }

    @Test
    void getTickets_asAdmin_returnsAll() throws Exception {
        when(ticketService.getTicketsBasedOnRole())
                .thenReturn(List.of(sampleResponse()));

        mockMvc.perform(get("/api/tickets")
                        .with(user("admin@test.com").roles("ADMIN")))
                .andExpect(status().isOk());
    }

    @Test
    void getTickets_unauthenticated_returns401() throws Exception {
        mockMvc.perform(get("/api/tickets"))
                .andExpect(status().isUnauthorized());
    }

    // ============================================================
    // GET TICKET BY ID
    // ============================================================

    @Test
    void getTicketById_ok() throws Exception {
        when(ticketService.getTicketById("t1")).thenReturn(sampleResponse());

        mockMvc.perform(get("/api/tickets/t1")
                        .with(user("user@test.com").roles("USER")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value("t1"));
    }

    // ============================================================
    // COMMENTS
    // ============================================================

    @Test
    void getComments_ok() throws Exception {
        CommentResponse cr = new CommentResponse();
        cr.setId("c1");
        cr.setContent("looks good");
        when(ticketService.getCommentsForTicket("t1"))
                .thenReturn(List.of(cr));

        mockMvc.perform(get("/api/tickets/t1/comments")
                        .with(user("user@test.com").roles("USER")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].content").value("looks good"));
    }

    @Test
    void addComment_returns201() throws Exception {
        CommentRequest req = new CommentRequest();
        req.setContent("any update?");
        CommentResponse res = new CommentResponse();
        res.setId("c2");
        res.setContent("any update?");

        when(ticketService.addComment(eq("t1"), any(CommentRequest.class)))
                .thenReturn(res);

        mockMvc.perform(post("/api/tickets/t1/comments")
                        .with(user("user@test.com").roles("USER"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value("c2"));
    }

    @Test
    void addComment_blank_returns400() throws Exception {
        CommentRequest req = new CommentRequest(); // content null

        mockMvc.perform(post("/api/tickets/t1/comments")
                        .with(user("user@test.com").roles("USER"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isBadRequest());
    }

    // ============================================================
    // UPDATE STATUS (TECHNICIAN / ADMIN ONLY)
    // ============================================================

//    @Test
//    void updateStatus_asTechnician_ok() throws Exception {
//        TicketResponse updated = sampleResponse();
//        updated.setStatus(Ticket.Status.IN_PROGRESS);
//        when(ticketService.updateTicketStatus("t1", Ticket.Status.IN_PROGRESS))
//                .thenReturn(updated);
//
//        // ✅ authentication post-processor
//        var auth = new UsernamePasswordAuthenticationToken(
//                "tech@test.com",
//                null,
//                List.of(new SimpleGrantedAuthority("ROLE_TECHNICIAN"))
//        );
//
//        mockMvc.perform(put("/api/tickets/t1/status")
//                        .with(authentication(auth))
//                        .param("status", "IN_PROGRESS"))
//                .andExpect(status().isOk())
//                .andExpect(jsonPath("$.status").value("IN_PROGRESS"));
//    }

    @Test
    void updateStatus_asAdmin_ok() throws Exception {
        when(ticketService.updateTicketStatus("t1", Ticket.Status.RESOLVED))
                .thenReturn(sampleResponse());

        mockMvc.perform(put("/api/tickets/t1/status")
                        .with(user("admin@test.com").roles("ADMIN"))
                        .param("status", "RESOLVED"))
                .andExpect(status().isOk());
    }

    @Test
    void updateStatus_asUser_forbidden() throws Exception {
        mockMvc.perform(put("/api/tickets/t1/status")
                        .with(user("user@test.com").roles("USER"))
                        .param("status", "RESOLVED"))
                .andExpect(status().isForbidden());

        verify(ticketService, never()).updateTicketStatus(anyString(), any());
    }

    // ============================================================
    // ASSIGN TECHNICIAN (ADMIN ONLY)
    // ============================================================

    @Test
    void assignTechnician_asAdmin_ok() throws Exception {
        when(ticketService.assignTechnician("t1", "tech1"))
                .thenReturn(sampleResponse());

        mockMvc.perform(put("/api/tickets/t1/assign")
                        .with(user("admin@test.com").roles("ADMIN"))
                        .param("technicianId", "tech1"))
                .andExpect(status().isOk());
    }

    @Test
    void assignTechnician_asTechnician_forbidden() throws Exception {
        mockMvc.perform(put("/api/tickets/t1/assign")
                        .with(user("tech@test.com").roles("TECHNICIAN"))
                        .param("technicianId", "tech1"))
                .andExpect(status().isForbidden());
    }

    // ============================================================
    // DELETE COMMENT
    // ============================================================

    @Test
    void deleteComment_returns204() throws Exception {
        doNothing().when(ticketService).deleteComment("c1");

        mockMvc.perform(delete("/api/tickets/comments/c1")
                        .with(user("user@test.com").roles("USER")))
                .andExpect(status().isNoContent());

        verify(ticketService).deleteComment("c1");
    }
}