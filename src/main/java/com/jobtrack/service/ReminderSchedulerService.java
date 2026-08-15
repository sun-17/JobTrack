package com.jobtrack.service;

import com.jobtrack.model.JobApplication;
import com.jobtrack.model.User;
import com.jobtrack.repository.JobApplicationRepository;
import com.jobtrack.repository.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.Collections;
import java.util.List;

@Service
public class ReminderSchedulerService {

    private static final Logger logger = LoggerFactory.getLogger(ReminderSchedulerService.class);

    private final JobApplicationRepository jobApplicationRepository;
    private final UserRepository userRepository;
    private final NotificationService notificationService;

    @Autowired
    public ReminderSchedulerService(JobApplicationRepository jobApplicationRepository,
                                   UserRepository userRepository,
                                   NotificationService notificationService) {
        this.jobApplicationRepository = jobApplicationRepository;
        this.userRepository = userRepository;
        this.notificationService = notificationService;
    }

    // Run automatically on application startup and every hour
    @EventListener(ApplicationReadyEvent.class)
    @Scheduled(cron = "0 0 * * * *")
    public void checkUpcomingReminders() {
        logger.info("Executing automated check for upcoming Assessment and Interview dates...");

        List<JobApplication> allApps = jobApplicationRepository.findAll();
        List<User> allUsers = userRepository.findAll();
        LocalDate today = LocalDate.now();

        int generatedCount = 0;

        for (JobApplication app : allApps) {
            List<User> targetUsers = (app.getUser() != null) ? List.of(app.getUser()) : allUsers;
            if (targetUsers.isEmpty()) {
                continue;
            }

            for (User targetUser : targetUsers) {
                // 1. Check Assessment Date
                if (app.getAssessmentDate() != null) {
                    LocalDate eventDate = app.getAssessmentDate();
                    long days = ChronoUnit.DAYS.between(today, eventDate);
                    if (days == 7 || days == 3 || days == 1 || days == 0) {
                        int offset = (int) days;
                        String message = buildEventMessage(app.getCompany(), app.getTitle(), "Assessment", offset);
                        String title = (offset == 0) ? "Assessment Today!" : "Upcoming Assessment Alert";
                        boolean created = notificationService.createNotificationIfAbsent(
                                targetUser, app, title, message, "ASSESSMENT", eventDate, offset
                        );
                        if (created) generatedCount++;
                    }
                }

                // 2. Check Interview Date
                if (app.getInterviewDate() != null) {
                    LocalDate eventDate = app.getInterviewDate();
                    long days = ChronoUnit.DAYS.between(today, eventDate);
                    if (days == 7 || days == 3 || days == 1 || days == 0) {
                        int offset = (int) days;
                        String message = buildEventMessage(app.getCompany(), app.getTitle(), "Interview", offset);
                        String title = (offset == 0) ? "Interview Today!" : "Upcoming Interview Alert";
                        boolean created = notificationService.createNotificationIfAbsent(
                                targetUser, app, title, message, "INTERVIEW", eventDate, offset
                        );
                        if (created) generatedCount++;
                    }
                }
            }
        }

        logger.info("Automated reminder check finished. Newly generated reminders: {}", generatedCount);
    }

    private String buildEventMessage(String company, String title, String eventType, int offsetDays) {
        String fullName = (company != null ? company : "Job") + " " + (title != null ? title : "Role") + " " + eventType;
        if (offsetDays == 0) {
            return fullName + " is today!";
        } else if (offsetDays == 1) {
            return fullName + " is tomorrow!";
        } else {
            return fullName + " is in " + offsetDays + " days.";
        }
    }
}
