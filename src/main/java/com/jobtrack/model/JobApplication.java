package com.jobtrack.model;

import jakarta.persistence.*;
import java.time.LocalDate;

@Entity
@Table(name = "job_applications")
public class JobApplication {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "user_id", nullable = true)
    private User user;

    @Column(nullable = false)
    private String title;

    @Column(nullable = false)
    private String company;

    private String location;

    @Column(nullable = false)
    private String status; // e.g., WISHLIST, APPLIED, ASSESSMENT, INTERVIEWING, OFFER, REJECTED

    private LocalDate appliedDate;

    private LocalDate assessmentDate;

    private LocalDate interviewDate;

    private Double salary;

    @Column(length = 1000)
    private String notes;

    // Default constructor required by JPA
    public JobApplication() {
    }

    // Parameterized constructor
    public JobApplication(Long id, User user, String title, String company, String location, String status,
                          LocalDate appliedDate, LocalDate assessmentDate, LocalDate interviewDate, Double salary, String notes) {
        this.id = id;
        this.user = user;
        this.title = title;
        this.company = company;
        this.location = location;
        this.status = status;
        this.appliedDate = appliedDate;
        this.assessmentDate = assessmentDate;
        this.interviewDate = interviewDate;
        this.salary = salary;
        this.notes = notes;
    }

    // Getters and Setters
    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public User getUser() {
        return user;
    }

    public void setUser(User user) {
        this.user = user;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getCompany() {
        return company;
    }

    public void setCompany(String company) {
        this.company = company;
    }

    public String getLocation() {
        return location;
    }

    public void setLocation(String location) {
        this.location = location;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public LocalDate getAppliedDate() {
        return appliedDate;
    }

    public void setAppliedDate(LocalDate appliedDate) {
        this.appliedDate = appliedDate;
    }

    public LocalDate getAssessmentDate() {
        return assessmentDate;
    }

    public void setAssessmentDate(LocalDate assessmentDate) {
        this.assessmentDate = assessmentDate;
    }

    public LocalDate getInterviewDate() {
        return interviewDate;
    }

    public void setInterviewDate(LocalDate interviewDate) {
        this.interviewDate = interviewDate;
    }

    public Double getSalary() {
        return salary;
    }

    public void setSalary(Double salary) {
        this.salary = salary;
    }

    public String getNotes() {
        return notes;
    }

    public void setNotes(String notes) {
        this.notes = notes;
    }
}
