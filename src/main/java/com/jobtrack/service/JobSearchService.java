package com.jobtrack.service;

import com.jobtrack.dto.JobListingDto;
import com.jobtrack.dto.JobSearchResponseDto;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Service;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;

import javax.net.ssl.*;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.nio.charset.StandardCharsets;
import java.security.cert.X509Certificate;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@Service
public class JobSearchService {

    private static final Logger logger = LoggerFactory.getLogger(JobSearchService.class);

    @Value("${jobtrack.api.adzuna.app-id:demo_app_id}")
    private String appId;

    @Value("${jobtrack.api.adzuna.app-key:demo_app_key}")
    private String appKey;

    @Value("${jobtrack.api.adzuna.country:in}")
    private String country;

    private final RestClient restClient;

    public JobSearchService() {
        this.restClient = createSslTrustingRestClient();
    }

    private RestClient createSslTrustingRestClient() {
        try {
            TrustManager[] trustAllCerts = new TrustManager[]{
                new X509TrustManager() {
                    public X509Certificate[] getAcceptedIssuers() { return null; }
                    public void checkClientTrusted(X509Certificate[] certs, String authType) {}
                    public void checkServerTrusted(X509Certificate[] certs, String authType) {}
                }
            };

            SSLContext sslContext = SSLContext.getInstance("TLS");
            sslContext.init(null, trustAllCerts, new java.security.SecureRandom());

            HttpClient httpClient = HttpClient.newBuilder()
                    .sslContext(sslContext)
                    .connectTimeout(Duration.ofSeconds(10))
                    .build();

            return RestClient.builder()
                    .requestFactory(new JdkClientHttpRequestFactory(httpClient))
                    .build();
        } catch (Exception e) {
            logger.warn("Could not create custom SSL RestClient, using default: {}", e.getMessage());
            return RestClient.create();
        }
    }

    public JobSearchResponseDto searchJobs(String keywords, String location) {
        String searchTerm = (keywords == null) ? "" : keywords.trim();
        String locTerm = (location == null) ? "" : location.trim();

        // 1. Verify if valid Adzuna API credentials are configured in application.properties
        boolean hasAdzunaKeys = appId != null && !appId.trim().isEmpty() && !"demo_app_id".equals(appId)
                && appKey != null && !appKey.trim().isEmpty() && !"demo_app_key".equals(appKey);

        if (!hasAdzunaKeys) {
            logger.warn("Adzuna API credentials not configured in application.properties.");
            JobSearchResponseDto response = new JobSearchResponseDto(searchTerm, locTerm, 0, new ArrayList<>());
            response.setErrorMessage("Adzuna API credentials not configured. Please set 'jobtrack.api.adzuna.app-id' and 'jobtrack.api.adzuna.app-key' in application.properties (Get free instant keys at https://developer.adzuna.com/).");
            return response;
        }

        // 2. Build Adzuna Primary Request with 'what' (keywords) and 'where' (location)
        String encodedWhat = URLEncoder.encode(searchTerm, StandardCharsets.UTF_8);
        String encodedWhere = URLEncoder.encode(locTerm, StandardCharsets.UTF_8);

        String requestUrlMasked = String.format(
                "https://api.adzuna.com/v1/api/jobs/%s/search/1?app_id=%s&app_key=***&results_per_page=15&what=%s&where=%s",
                country, appId, encodedWhat, encodedWhere
        );
        logger.info("Executing Adzuna Primary Job Search -> Request: {}", requestUrlMasked);

        List<JobListingDto> jobList = new ArrayList<>();

        try {
            String realUriStr = String.format(
                    "https://api.adzuna.com/v1/api/jobs/%s/search/1?app_id=%s&app_key=%s&results_per_page=15&what=%s&where=%s",
                    country, appId, appKey, encodedWhat, encodedWhere
            );

            Map<String, Object> responseMap = restClient.get()
                    .uri(URI.create(realUriStr))
                    .retrieve()
                    .body(Map.class);

            if (responseMap != null && responseMap.containsKey("results")) {
                List<Map<String, Object>> results = (List<Map<String, Object>>) responseMap.get("results");
                for (Map<String, Object> item : results) {
                    String id = String.valueOf(item.getOrDefault("id", ""));
                    String title = stripHtml(String.valueOf(item.getOrDefault("title", "")));
                    String redirectUrl = String.valueOf(item.getOrDefault("redirect_url", ""));
                    String description = stripHtml(String.valueOf(item.getOrDefault("description", "")));

                    Map<String, Object> companyMap = (Map<String, Object>) item.get("company");
                    String company = (companyMap != null) ? String.valueOf(companyMap.getOrDefault("display_name", "N/A")) : "N/A";

                    Map<String, Object> locationMap = (Map<String, Object>) item.get("location");
                    String locName = (locationMap != null) ? String.valueOf(locationMap.getOrDefault("display_name", locTerm)) : locTerm;

                    Double salMin = item.get("salary_min") != null ? Double.valueOf(String.valueOf(item.get("salary_min"))) : null;
                    Double salMax = item.get("salary_max") != null ? Double.valueOf(String.valueOf(item.get("salary_max"))) : null;

                    jobList.add(new JobListingDto(id, title, company, locName, description, redirectUrl, salMin, salMax, "Adzuna Live"));
                }
            }
        } catch (HttpClientErrorException.Unauthorized | HttpClientErrorException.Forbidden e) {
            logger.error("Adzuna API Authentication failed: Invalid app_id or app_key.");
            JobSearchResponseDto errResp = new JobSearchResponseDto(searchTerm, locTerm, 0, new ArrayList<>());
            errResp.setErrorMessage("Adzuna API Authentication failed (401/403). Please verify that 'jobtrack.api.adzuna.app-id' and 'jobtrack.api.adzuna.app-key' in application.properties are valid.");
            return errResp;
        } catch (Exception e) {
            logger.error("Error executing Adzuna API request: {}", e.getMessage());
            JobSearchResponseDto errResp = new JobSearchResponseDto(searchTerm, locTerm, 0, new ArrayList<>());
            errResp.setErrorMessage("External Job API Error: " + e.getMessage());
            return errResp;
        }

        return new JobSearchResponseDto(searchTerm, locTerm, jobList.size(), jobList);
    }

    private String stripHtml(String input) {
        if (input == null) return "";
        return input.replaceAll("<[^>]*>", "").replaceAll("&amp;", "&").replaceAll("&lt;", "<").replaceAll("&gt;", ">").trim();
    }
}
