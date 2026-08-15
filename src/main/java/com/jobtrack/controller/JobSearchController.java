package com.jobtrack.controller;

import com.jobtrack.dto.JobSearchResponseDto;
import com.jobtrack.service.JobSearchService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/jobs")
@CrossOrigin(origins = "*")
public class JobSearchController {

    private final JobSearchService jobSearchService;

    @Autowired
    public JobSearchController(JobSearchService jobSearchService) {
        this.jobSearchService = jobSearchService;
    }

    // GET /api/jobs/search?keywords=java&location=mumbai
    @GetMapping("/search")
    public ResponseEntity<JobSearchResponseDto> searchJobs(
            @RequestParam(required = false, defaultValue = "Java") String keywords,
            @RequestParam(required = false, defaultValue = "") String location) {

        JobSearchResponseDto response = jobSearchService.searchJobs(keywords, location);
        return ResponseEntity.ok(response);
    }
}
