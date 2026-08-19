package com.insightx.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import java.util.Map;

// talks to the python ML microservice that does forecasting / anomaly detection / root cause
@Service
public class MlClientService {

    @Value("${ml.service.url}")
    private String mlServiceUrl;

    private final RestTemplate restTemplate = new RestTemplate();

    public Map getForecast(Map<String, Object> payload) {
        return post(mlServiceUrl + "/forecast", payload);
    }

    public Map getAnomalies(Map<String, Object> payload) {
        return post(mlServiceUrl + "/anomaly", payload);
    }

    public Map getRootCause(Map<String, Object> payload) {
        return post(mlServiceUrl + "/root-cause", payload);
    }

    private Map post(String url, Map<String, Object> payload) {
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        HttpEntity<Map<String, Object>> entity = new HttpEntity<>(payload, headers);
        try {
            return restTemplate.postForObject(url, entity, Map.class);
        } catch (Exception e) {
            return Map.of("error", "ML service unavailable: " + e.getMessage());
        }
    }
}
