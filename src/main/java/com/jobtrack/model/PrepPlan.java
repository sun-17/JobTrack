package com.jobtrack.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "prep_plans")
public class PrepPlan {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @OneToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "application_id", nullable = false, unique = true)
    private JobApplication application;

    @Column(columnDefinition = "TEXT", nullable = false)
    private String summary;

    @Column(columnDefinition = "TEXT")
    private String focusAreasJson;

    @OneToMany(mappedBy = "prepPlan", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.LAZY)
    private List<PrepTask> tasks = new ArrayList<>();

    private LocalDateTime createdAt;

    public PrepPlan() {
        this.createdAt = LocalDateTime.now();
    }

    public PrepPlan(User user, JobApplication application, String summary, String focusAreasJson) {
        this.user = user;
        this.application = application;
        this.summary = summary;
        this.focusAreasJson = focusAreasJson;
        this.createdAt = LocalDateTime.now();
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

    public JobApplication getApplication() {
        return application;
    }

    public void setApplication(JobApplication application) {
        this.application = application;
    }

    public String getSummary() {
        return summary;
    }

    public void setSummary(String summary) {
        this.summary = summary;
    }

    public String getFocusAreasJson() {
        return focusAreasJson;
    }

    public void setFocusAreasJson(String focusAreasJson) {
        this.focusAreasJson = focusAreasJson;
    }

    public List<PrepTask> getTasks() {
        return tasks;
    }

    public void setTasks(List<PrepTask> tasks) {
        this.tasks = tasks;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }
}
