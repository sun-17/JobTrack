package com.jobtrack.controller;

import com.jobtrack.model.JobApplication;
import com.jobtrack.model.User;
import com.jobtrack.service.JobApplicationService;
import jakarta.servlet.http.HttpSession;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/applications")
@CrossOrigin(origins = "*")
public class JobApplicationController {

    private final JobApplicationService service;

    @Autowired
    public JobApplicationController(JobApplicationService service) {
        this.service = service;
    }

    // 1. CREATE a new job application
    @PostMapping
    public ResponseEntity<JobApplication> createApplication(
            @RequestBody JobApplication application,
            HttpSession session) {
        User user = (User) session.getAttribute("user");
        JobApplication created = service.createApplication(application, user);
        return new ResponseEntity<>(created, HttpStatus.CREATED);
    }

    // 2. GET all job applications for user
    @GetMapping
    public ResponseEntity<List<JobApplication>> getAllApplications(
            @RequestParam(required = false) String status,
            HttpSession session) {
        User user = (User) session.getAttribute("user");
        if (status != null && !status.trim().isEmpty()) {
            return ResponseEntity.ok(service.getApplicationsByStatusForUser(status, user));
        }
        return ResponseEntity.ok(service.getAllApplicationsForUser(user));
    }

    // 3. GET a single job application by ID
    @GetMapping("/{id}")
    public ResponseEntity<JobApplication> getApplicationById(@PathVariable Long id) {
        return service.getApplicationById(id)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    // 4. UPDATE an existing job application
    @PutMapping("/{id}")
    public ResponseEntity<JobApplication> updateApplication(
            @PathVariable Long id,
            @RequestBody JobApplication applicationDetails) {
        return service.updateApplication(id, applicationDetails)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    // 5. DELETE a job application by ID
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteApplication(@PathVariable Long id) {
        boolean deleted = service.deleteApplication(id);
        if (deleted) {
            return ResponseEntity.noContent().build();
        }
        return ResponseEntity.notFound().build();
    }
}
