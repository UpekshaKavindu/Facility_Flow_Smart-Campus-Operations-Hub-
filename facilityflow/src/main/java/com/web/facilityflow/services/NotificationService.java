package com.web.facilityflow.services;

import com.web.facilityflow.dto.NotificationResponse;
import com.web.facilityflow.model.Notification;
import com.web.facilityflow.model.Role;
import com.web.facilityflow.model.User;
import com.web.facilityflow.repo.NotificationRepo;
import com.web.facilityflow.repo.UserRepo;
import lombok.RequiredArgsConstructor;
import org.modelmapper.ModelMapper;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class NotificationService {
    private final NotificationRepo notificationRepository;
    private final UserRepo userRepository;
    private final UserService userService;
    private final ModelMapper modelMapper;

    public void createNotification(String userId, String message, Notification.Type type, String relatedId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new RuntimeException("User not found"));
        Notification notification = new Notification();
        notification.setUser(user);
        notification.setMessage(message);
        notification.setType(type);
        notification.setRelatedId(relatedId);
        notification.setRead(false);
        notification.setCreatedAt(LocalDateTime.now());
        notificationRepository.save(notification);
    }

    public void createNotificationForAdmins(String message, Notification.Type type, String relatedId) {
        List<User> admins = userRepository.findAll().stream()
                .filter(u -> u.getRoles()== Role.ROLE_ADMIN)
                .collect(Collectors.toList());
        for (User admin : admins) {
            createNotification(admin.getId(), message, type, relatedId);
        }
    }

    public List<NotificationResponse> getCurrentUserNotifications() {
        User currentUser = userService.getCurrentUser();
        List<Notification> notifications = notificationRepository.findByUserOrderByCreatedAtDesc(currentUser);
        return notifications.stream()
                .map(n -> {
                    NotificationResponse response = modelMapper.map(n, NotificationResponse.class);
                    response.setUserId(n.getUser().getId());
                    response.setUserName(n.getUser().getName());
                    response.setUserEmail(n.getUser().getEmail());
                    response.setRead(n.isRead());
                    return response;
                })
                .collect(Collectors.toList());
    }

    public long getUnreadCount() {
        User currentUser = userService.getCurrentUser();
        return notificationRepository.countByUserAndIsReadFalse(currentUser);
    }

    public void markAsRead(String notificationId) {
        Notification notification = notificationRepository.findById(notificationId)
                .orElseThrow(() -> new RuntimeException("Notification not found"));
        User currentUser = userService.getCurrentUser();
        if (!notification.getUser().getId().equals(currentUser.getId())) {
            throw new RuntimeException("You are not authorized to mark this notification as read");
        }
        notification.setRead(true);
        notificationRepository.save(notification);
    }
}