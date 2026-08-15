package com.jobtrack.repository;

import com.jobtrack.model.JobApplication;
import com.jobtrack.model.PrepPlan;
import com.jobtrack.model.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface PrepPlanRepository extends JpaRepository<PrepPlan, Long> {
    Optional<PrepPlan> findByApplication(JobApplication application);
    List<PrepPlan> findByUser(User user);
    void deleteByApplication(JobApplication application);
}
