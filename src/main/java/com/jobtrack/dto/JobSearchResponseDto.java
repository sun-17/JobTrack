package com.jobtrack.dto;

import java.util.List;

public class JobSearchResponseDto {

    private String keywords;
    private String location;
    private int count;
    private String errorMessage;
    private List<JobListingDto> jobs;

    public JobSearchResponseDto() {
    }

    public JobSearchResponseDto(String keywords, String location, int count, List<JobListingDto> jobs) {
        this.keywords = keywords;
        this.location = location;
        this.count = count;
        this.jobs = jobs;
    }

    // Getters and Setters
    public String getKeywords() {
        return keywords;
    }

    public void setKeywords(String keywords) {
        this.keywords = keywords;
    }

    public String getLocation() {
        return location;
    }

    public void setLocation(String location) {
        this.location = location;
    }

    public int getCount() {
        return count;
    }

    public void setCount(int count) {
        this.count = count;
    }

    public String getErrorMessage() {
        return errorMessage;
    }

    public void setErrorMessage(String errorMessage) {
        this.errorMessage = errorMessage;
    }

    public List<JobListingDto> getJobs() {
        return jobs;
    }

    public void setJobs(List<JobListingDto> jobs) {
        this.jobs = jobs;
    }
}
