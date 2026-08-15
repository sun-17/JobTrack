package com.jobtrack.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.jobtrack.model.JobApplication;
import com.jobtrack.model.PrepPlan;
import com.jobtrack.model.PrepTask;
import com.jobtrack.model.User;
import com.jobtrack.repository.PrepPlanRepository;
import com.jobtrack.repository.PrepTaskRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

@Service
public class PrepPlanService {

    private final PrepPlanRepository prepPlanRepository;
    private final PrepTaskRepository prepTaskRepository;
    private final GeminiService geminiService;
    private final ObjectMapper objectMapper = new ObjectMapper();

    @Autowired
    public PrepPlanService(PrepPlanRepository prepPlanRepository,
                           PrepTaskRepository prepTaskRepository,
                           GeminiService geminiService) {
        this.prepPlanRepository = prepPlanRepository;
        this.prepTaskRepository = prepTaskRepository;
        this.geminiService = geminiService;
    }

    @Transactional
    public PrepPlan generateOrReplacePlan(JobApplication application, User user) {
        // Regeneration Policy: Replace existing plan if present
        Optional<PrepPlan> existingOpt = prepPlanRepository.findByApplication(application);
        if (existingOpt.isPresent()) {
            prepPlanRepository.delete(existingOpt.get());
            prepPlanRepository.flush();
        }

        GeminiService.GeneratedPlan generated = geminiService.generatePrepPlan(application);

        String focusJson = "[]";
        try {
            focusJson = objectMapper.writeValueAsString(generated.focusAreas);
        } catch (Exception ignored) {}

        PrepPlan plan = new PrepPlan(user, application, generated.summary, focusJson);
        PrepPlan savedPlan = prepPlanRepository.save(plan);

        for (GeminiService.GeneratedTask t : generated.tasks) {
            PrepTask task = new PrepTask(savedPlan, t.dayNumber, t.title, t.category, t.priority);
            prepTaskRepository.save(task);
        }

        return prepPlanRepository.findById(savedPlan.getId()).orElse(savedPlan);
    }

    public Optional<PrepPlan> getPlanForApplication(JobApplication application) {
        return prepPlanRepository.findByApplication(application);
    }

    public List<PrepTask> getTasksForPlan(PrepPlan plan) {
        return prepTaskRepository.findByPrepPlanOrderByDayNumberAscIdAsc(plan);
    }

    @Transactional
    public Optional<PrepTask> toggleTaskCompletion(Long taskId) {
        return prepTaskRepository.findById(taskId).map(task -> {
            task.setCompleted(!task.isCompleted());
            return prepTaskRepository.save(task);
        });
    }
}
