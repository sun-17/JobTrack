package com.jobtrack.repository;

import com.jobtrack.model.JobApplication;
import com.jobtrack.model.Notification;
import com.jobtrack.model.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface NotificationRepository extends JpaRepository<Notification, Long> {
    List<Notification> findByUserOrderByCreatedAtDesc(User user);
    long countByUserAndIsReadFalse(User user);
    boolean existsByUserAndApplicationAndTypeAndReminderOffsetDays(User user, JobApplication application, String type, int reminderOffsetDays);
}
