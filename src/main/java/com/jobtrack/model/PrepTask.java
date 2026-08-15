package com.jobtrack.model;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "prep_tasks")
public class PrepTask {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "prep_plan_id", nullable = false)
    @JsonIgnore
    private PrepPlan prepPlan;

    @Column(nullable = false)
    private Integer dayNumber;

    @Column(nullable = false, length = 500)
    private String title;

    private String category; // TECHNICAL, APTITUDE, PROJECT, BEHAVIORAL, PRACTICE

    private String priority; // HIGH, MEDIUM, LOW

    @Column(nullable = false)
    private boolean completed = false;

    private LocalDateTime completedAt;

    public PrepTask() {}

    public PrepTask(PrepPlan prepPlan, Integer dayNumber, String title, String category, String priority) {
        this.prepPlan = prepPlan;
        this.dayNumber = dayNumber;
        this.title = title;
        this.category = category;
        this.priority = priority;
        this.completed = false;
    }

    // Getters and Setters
    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public PrepPlan getPrepPlan() {
        return prepPlan;
    }

    public void setPrepPlan(PrepPlan prepPlan) {
        this.prepPlan = prepPlan;
    }

    public Integer getDayNumber() {
        return dayNumber;
    }

    public void setDayNumber(Integer dayNumber) {
        this.dayNumber = dayNumber;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getCategory() {
        return category;
    }

    public void setCategory(String category) {
        this.category = category;
    }

    public String getPriority() {
        return priority;
    }

    public void setPriority(String priority) {
        this.priority = priority;
    }

    public boolean isCompleted() {
        return completed;
    }

    public void setCompleted(boolean completed) {
        this.completed = completed;
        if (completed && this.completedAt == null) {
            this.completedAt = LocalDateTime.now();
        } else if (!completed) {
            this.completedAt = null;
        }
    }

    public LocalDateTime getCompletedAt() {
        return completedAt;
    }

    public void setCompletedAt(LocalDateTime completedAt) {
        this.completedAt = completedAt;
    }
}
