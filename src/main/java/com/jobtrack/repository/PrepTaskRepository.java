package com.jobtrack.repository;

import com.jobtrack.model.PrepPlan;
import com.jobtrack.model.PrepTask;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface PrepTaskRepository extends JpaRepository<PrepTask, Long> {
    List<PrepTask> findByPrepPlanOrderByDayNumberAscIdAsc(PrepPlan prepPlan);
}
