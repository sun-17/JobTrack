package com.jobtrack.dto;

public class JobListingDto {

    private String externalId;
    private String title;
    private String company;
    private String location;
    private String description;
    private String redirectUrl;
    private Double salaryMin;
    private Double salaryMax;
    private String postedDate;

    public JobListingDto() {
    }

    public JobListingDto(String externalId, String title, String company, String location,
                         String description, String redirectUrl, Double salaryMin,
                         Double salaryMax, String postedDate) {
        this.externalId = externalId;
        this.title = title;
        this.company = company;
        this.location = location;
        this.description = description;
        this.redirectUrl = redirectUrl;
        this.salaryMin = salaryMin;
        this.salaryMax = salaryMax;
        this.postedDate = postedDate;
    }

    // Getters and Setters
    public String getExternalId() {
        return externalId;
    }

    public void setExternalId(String externalId) {
        this.externalId = externalId;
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

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public String getRedirectUrl() {
        return redirectUrl;
    }

    public void setRedirectUrl(String redirectUrl) {
        this.redirectUrl = redirectUrl;
    }

    public Double getSalaryMin() {
        return salaryMin;
    }

    public void setSalaryMin(Double salaryMin) {
        this.salaryMin = salaryMin;
    }

    public Double getSalaryMax() {
        return salaryMax;
    }

    public void setSalaryMax(Double salaryMax) {
        this.salaryMax = salaryMax;
    }

    public String getPostedDate() {
        return postedDate;
    }

    public void setPostedDate(String postedDate) {
        this.postedDate = postedDate;
    }
}
