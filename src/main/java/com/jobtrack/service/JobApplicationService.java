package com.jobtrack.service;

import com.jobtrack.model.JobApplication;
import com.jobtrack.model.User;
import com.jobtrack.repository.JobApplicationRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;

@Service
public class JobApplicationService {

    private final JobApplicationRepository repository;
    private final ReminderSchedulerService reminderSchedulerService;

    @Autowired
    public JobApplicationService(JobApplicationRepository repository, ReminderSchedulerService reminderSchedulerService) {
        this.repository = repository;
        this.reminderSchedulerService = reminderSchedulerService;
    }

    public List<JobApplication> getAllApplicationsForUser(User user) {
        if (user != null) {
            return repository.findByUserOrUserIsNull(user);
        }
        return repository.findAll();
    }

    public List<JobApplication> getApplicationsByStatusForUser(String status, User user) {
        if (user != null) {
            return repository.findByUserAndStatus(user, status);
        }
        return repository.findByStatus(status);
    }

    public Optional<JobApplication> getApplicationById(Long id) {
        return repository.findById(id);
    }

    public JobApplication createApplication(JobApplication application, User user) {
        if (application.getStatus() == null || application.getStatus().trim().isEmpty()) {
            application.setStatus("WISHLIST");
        }
        if (user != null) {
            application.setUser(user);
        }
        JobApplication saved = repository.save(application);
        reminderSchedulerService.checkUpcomingReminders();
        return saved;
    }

    public Optional<JobApplication> updateApplication(Long id, JobApplication updatedApplication) {
        return repository.findById(id).map(existing -> {
            if (updatedApplication.getTitle() != null) existing.setTitle(updatedApplication.getTitle());
            if (updatedApplication.getCompany() != null) existing.setCompany(updatedApplication.getCompany());
            if (updatedApplication.getLocation() != null) existing.setLocation(updatedApplication.getLocation());
            if (updatedApplication.getStatus() != null) existing.setStatus(updatedApplication.getStatus());
            if (updatedApplication.getAppliedDate() != null) existing.setAppliedDate(updatedApplication.getAppliedDate());
            if (updatedApplication.getAssessmentDate() != null) existing.setAssessmentDate(updatedApplication.getAssessmentDate());
            if (updatedApplication.getInterviewDate() != null) existing.setInterviewDate(updatedApplication.getInterviewDate());
            if (updatedApplication.getSalary() != null) existing.setSalary(updatedApplication.getSalary());
            if (updatedApplication.getNotes() != null) existing.setNotes(updatedApplication.getNotes());
            JobApplication saved = repository.save(existing);
            reminderSchedulerService.checkUpcomingReminders();
            return saved;
        });
    }

    public boolean deleteApplication(Long id) {
        if (repository.existsById(id)) {
            repository.deleteById(id);
            return true;
        }
        return false;
    }
}
