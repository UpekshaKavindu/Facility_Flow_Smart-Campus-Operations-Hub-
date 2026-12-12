package com.web.facilityflow.services;

import com.web.facilityflow.dto.CommentRequest;
import com.web.facilityflow.exceptions.BadRequestException;
import com.web.facilityflow.exceptions.ResourceNotFoundException;
import com.web.facilityflow.model.*;
import com.web.facilityflow.repo.*;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.modelmapper.ModelMapper;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class TicketServiceTest {

    @Mock private TicketRepo ticketRepository;
    @Mock private AttachmentRepo attachmentRepository;
    @Mock private CommentRepo commentRepository;
    @Mock private NotificationService notificationService;
    @Mock private UserService userService;
    @Mock private ModelMapper modelMapper;

    @InjectMocks private TicketService ticketService;

    @Test
    void updateStatus_shouldNotifyRequester() {
        Ticket t = new Ticket();
        t.setId("t1");
        t.setUser(User.builder().id("u1").build());
        t.setCategory("Electrical");

        when(ticketRepository.findById("t1")).thenReturn(Optional.of(t));
        when(ticketRepository.save(any())).thenReturn(t);
        when(ticketRepository.findById("t1")).thenReturn(Optional.of(t));
        when(modelMapper.map(any(Ticket.class), eq(com.web.facilityflow.dto.TicketResponse.class)))
                .thenReturn(new com.web.facilityflow.dto.TicketResponse());
        when(attachmentRepository.findByTicketId("t1")).thenReturn(java.util.List.of());
        when(commentRepository.findByTicketIdOrderByCreatedAtAsc("t1")).thenReturn(java.util.List.of());

        ticketService.updateTicketStatus("t1", Ticket.Status.IN_PROGRESS);

        assertEquals(Ticket.Status.IN_PROGRESS, t.getStatus());
        verify(notificationService).createNotification(eq("u1"),
                contains("IN_PROGRESS"), eq(Notification.Type.TICKET), eq("t1"));
    }

    @Test
    void addComment_shouldThrow_whenUnauthorized() {
        Ticket t = new Ticket();
        t.setUser(User.builder().id("owner").build());
        when(ticketRepository.findById("t1")).thenReturn(Optional.of(t));

        User stranger = User.builder().id("stranger").roles(Role.ROLE_USER).build();
        when(userService.getCurrentUser()).thenReturn(stranger);

        CommentRequest req = new CommentRequest();
        req.setContent("hi");

        assertThrows(BadRequestException.class,
                () -> ticketService.addComment("t1", req));
    }

    @Test
    void deleteComment_shouldThrow_whenNotOwnerOrAdmin() {
        User commentOwner = User.builder().id("owner").build();
        Comment c = new Comment();
        c.setUser(commentOwner);
        when(commentRepository.findById("c1")).thenReturn(Optional.of(c));

        User other = User.builder().id("other").roles(Role.ROLE_USER).build();
        when(userService.getCurrentUser()).thenReturn(other);

        assertThrows(BadRequestException.class,
                () -> ticketService.deleteComment("c1"));
    }

    @Test
    void assignTechnician_shouldPersistAndNotify() {
        Ticket t = new Ticket();
        t.setId("t1");
        t.setUser(User.builder().id("u1").build());
        t.setCategory("HVAC");

        User tech = User.builder().id("tech1").build();

        when(ticketRepository.findById("t1")).thenReturn(Optional.of(t));
        when(userService.getUserById("tech1")).thenReturn(tech);
        when(ticketRepository.save(any())).thenReturn(t);
        when(attachmentRepository.findByTicketId("t1")).thenReturn(java.util.List.of());
        when(commentRepository.findByTicketIdOrderByCreatedAtAsc("t1")).thenReturn(java.util.List.of());
        when(modelMapper.map(any(Ticket.class), eq(com.web.facilityflow.dto.TicketResponse.class)))
                .thenReturn(new com.web.facilityflow.dto.TicketResponse());

        ticketService.assignTechnician("t1", "tech1");

        assertEquals(tech, t.getAssignedTo());
        verify(notificationService).createNotification(eq("tech1"),
                anyString(), eq(Notification.Type.TICKET), eq("t1"));
    }
}