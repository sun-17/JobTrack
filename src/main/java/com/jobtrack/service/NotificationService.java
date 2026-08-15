package com.jobtrack.service;

import com.jobtrack.model.JobApplication;
import com.jobtrack.model.Notification;
import com.jobtrack.model.User;
import com.jobtrack.repository.NotificationRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.List;

@Service
public class NotificationService {

    private static final Logger logger = LoggerFactory.getLogger(NotificationService.class);

    private final NotificationRepository notificationRepository;

    @Autowired
    public NotificationService(NotificationRepository notificationRepository) {
        this.notificationRepository = notificationRepository;
    }

    public List<Notification> getUserNotifications(User user) {
        return notificationRepository.findByUserOrderByCreatedAtDesc(user);
    }

    public long getUnreadCount(User user) {
        return notificationRepository.countByUserAndIsReadFalse(user);
    }

    public boolean markAsRead(Long notificationId, User user) {
        return notificationRepository.findById(notificationId).map(n -> {
            if (n.getUser().getId().equals(user.getId())) {
                n.setRead(true);
                notificationRepository.save(n);
                return true;
            }
            return false;
        }).orElse(false);
    }

    public void markAllAsRead(User user) {
        List<Notification> unreadList = notificationRepository.findByUserOrderByCreatedAtDesc(user);
        for (Notification n : unreadList) {
            if (!n.isRead()) {
                n.setRead(true);
            }
        }
        notificationRepository.saveAll(unreadList);
    }

    public boolean createNotificationIfAbsent(User user, JobApplication app, String title, String message,
                                               String type, LocalDate eventDate, int offsetDays) {
        if (notificationRepository.existsByUserAndApplicationAndTypeAndReminderOffsetDays(user, app, type, offsetDays)) {
            return false;
        }

        try {
            Notification notification = new Notification(user, app, title, message, type, eventDate, offsetDays);
            notificationRepository.save(notification);
            logger.info("Generated reminder notification for User [{}] -> {}", user.getEmail(), message);
            return true;
        } catch (Exception e) {
            logger.warn("Could not save notification (duplicate composite constraint hit): {}", e.getMessage());
            return false;
        }
    }
}
