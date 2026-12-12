package com.web.facilityflow.services;

import com.web.facilityflow.model.Notification;
import com.web.facilityflow.model.Role;
import com.web.facilityflow.model.User;
import com.web.facilityflow.repo.NotificationRepo;
import com.web.facilityflow.repo.UserRepo;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.*;
import org.mockito.junit.jupiter.MockitoExtension;
import org.modelmapper.ModelMapper;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class NotificationServiceTest {

    @Mock private NotificationRepo notificationRepository;
    @Mock private UserRepo userRepository;
    @Mock private UserService userService;
    @Mock private ModelMapper modelMapper;
    @InjectMocks private NotificationService notificationService;

    @Test
    void createNotification_shouldSaveForUser() {
        User u = User.builder().id("u1").build();
        when(userRepository.findById("u1")).thenReturn(Optional.of(u));

        notificationService.createNotification("u1", "msg",
                Notification.Type.BOOKING, "rel");

        ArgumentCaptor<Notification> cap = ArgumentCaptor.forClass(Notification.class);
        verify(notificationRepository).save(cap.capture());
        assertFalse(cap.getValue().isRead());
        assertEquals("msg", cap.getValue().getMessage());
    }

    @Test
    void createNotification_shouldThrow_whenUserMissing() {
        when(userRepository.findById("x")).thenReturn(Optional.empty());
        assertThrows(RuntimeException.class, () ->
                notificationService.createNotification("x", "m", Notification.Type.BOOKING, "r"));
    }

    @Test
    void createNotificationForAdmins_shouldFanOutToAdminsOnly() {
        User admin = User.builder().id("a1").roles(Role.ROLE_ADMIN).build();
        User normal = User.builder().id("u1").roles(Role.ROLE_USER).build();
        when(userRepository.findAll()).thenReturn(List.of(admin, normal));
        when(userRepository.findById("a1")).thenReturn(Optional.of(admin));

        notificationService.createNotificationForAdmins("hi",
                Notification.Type.TICKET, "t1");

        verify(notificationRepository, times(1)).save(any());
        verify(userRepository, never()).findById("u1");
    }

    @Test
    void markAsRead_shouldThrow_whenNotOwned() {
        User owner = User.builder().id("owner").build();
        User other = User.builder().id("other").build();
        Notification n = new Notification();
        n.setUser(owner);

        when(notificationRepository.findById("n1")).thenReturn(Optional.of(n));
        when(userService.getCurrentUser()).thenReturn(other);

        assertThrows(RuntimeException.class,
                () -> notificationService.markAsRead("n1"));
    }
}