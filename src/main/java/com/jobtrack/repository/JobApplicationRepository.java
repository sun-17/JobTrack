package com.jobtrack.repository;

import com.jobtrack.model.JobApplication;
import com.jobtrack.model.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface JobApplicationRepository extends JpaRepository<JobApplication, Long> {
    List<JobApplication> findByStatus(String status);
    List<JobApplication> findByUser(User user);
    List<JobApplication> findByUserOrUserIsNull(User user);
    List<JobApplication> findByUserAndStatus(User user, String status);
}
