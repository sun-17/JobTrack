package com.jobtrack.controller;

import com.jobtrack.model.JobApplication;
import com.jobtrack.model.PrepPlan;
import com.jobtrack.model.PrepTask;
import com.jobtrack.model.User;
import com.jobtrack.service.JobApplicationService;
import com.jobtrack.service.PrepPlanService;
import jakarta.servlet.http.HttpSession;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@RestController
@RequestMapping("/api")
public class PrepPlanController {

    private final PrepPlanService prepPlanService;
    private final JobApplicationService applicationService;

    @Autowired
    public PrepPlanController(PrepPlanService prepPlanService, JobApplicationService applicationService) {
        this.prepPlanService = prepPlanService;
        this.applicationService = applicationService;
    }

    @PostMapping("/applications/{id}/prep-plan/generate")
    public ResponseEntity<?> generatePlan(@PathVariable Long id, HttpSession session) {
        User user = (User) session.getAttribute("user");
        Optional<JobApplication> appOpt = applicationService.getApplicationById(id);

        if (appOpt.isEmpty()) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(Map.of("error", "Job Application not found."));
        }

        JobApplication application = appOpt.get();
        PrepPlan plan = prepPlanService.generateOrReplacePlan(application, user);
        List<PrepTask> tasks = prepPlanService.getTasksForPlan(plan);

        return ResponseEntity.ok(buildPlanResponse(plan, tasks));
    }

    @GetMapping("/applications/{id}/prep-plan")
    public ResponseEntity<?> getPlan(@PathVariable Long id) {
        Optional<JobApplication> appOpt = applicationService.getApplicationById(id);

        if (appOpt.isEmpty()) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(Map.of("error", "Job Application not found."));
        }

        JobApplication application = appOpt.get();
        Optional<PrepPlan> planOpt = prepPlanService.getPlanForApplication(application);

        if (planOpt.isEmpty()) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(Map.of("error", "No AI Prep Plan generated for this application yet."));
        }

        PrepPlan plan = planOpt.get();
        List<PrepTask> tasks = prepPlanService.getTasksForPlan(plan);

        return ResponseEntity.ok(buildPlanResponse(plan, tasks));
    }

    @PutMapping("/prep-tasks/{taskId}/toggle")
    public ResponseEntity<?> toggleTask(@PathVariable Long taskId) {
        Optional<PrepTask> updatedTask = prepPlanService.toggleTaskCompletion(taskId);
        if (updatedTask.isPresent()) {
            return ResponseEntity.ok(updatedTask.get());
        } else {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(Map.of("error", "Preparation task not found."));
        }
    }

    private Map<String, Object> buildPlanResponse(PrepPlan plan, List<PrepTask> tasks) {
        Map<String, Object> map = new HashMap<>();
        map.put("id", plan.getId());
        map.put("applicationId", plan.getApplication().getId());
        map.put("summary", plan.getSummary());
        map.put("focusAreasJson", plan.getFocusAreasJson());
        map.put("createdAt", plan.getCreatedAt());
        map.put("tasks", tasks);

        long total = tasks.size();
        long completed = tasks.stream().filter(PrepTask::isCompleted).count();
        int percent = (total > 0) ? (int) Math.round((double) completed / total * 100) : 0;

        map.put("totalTasks", total);
        map.put("completedTasks", completed);
        map.put("percentComplete", percent);

        return map;
    }
}
