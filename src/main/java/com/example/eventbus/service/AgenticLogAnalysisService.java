package com.example.eventbus.service;

import java.time.Duration;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.web.client.RestTemplateBuilder;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

@Service
public class AgenticLogAnalysisService {

    private final RestTemplate restTemplate;

    @Value("${agentic.app-id:}")
    private String appId;

    @Value("${agentic.a2a-url:}")
    private String a2aUrl;

    @Value("${agentic.agent-name:}")
    private String agentName;

    public AgenticLogAnalysisService(RestTemplateBuilder builder, @Value("${agentic.timeout-ms:30000}") int timeoutMs) {
        this.restTemplate = builder
                .setConnectTimeout(Duration.ofMillis(timeoutMs))
                .setReadTimeout(Duration.ofMillis(timeoutMs))
                .build();
    }

    public String analyzeLogs(List<String> logs) {
        if (a2aUrl == null || a2aUrl.isBlank() || appId == null || appId.isBlank() || agentName == null || agentName.isBlank()) {
            throw new IllegalStateException("Agentic app configuration is missing");
        }

        List<String> safeLogs = logs == null ? new ArrayList<>() : new ArrayList<>(logs);
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("appId", appId);
        payload.put("agentName", agentName);
        payload.put("message", String.join(System.lineSeparator(), safeLogs));
        payload.put("logs", safeLogs);

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        HttpEntity<Map<String, Object>> entity = new HttpEntity<>(payload, headers);

        ResponseEntity<String> response = restTemplate.postForEntity(a2aUrl, entity, String.class);
        if (!response.getStatusCode().is2xxSuccessful()) {
            throw new IllegalStateException("Agentic service returned " + response.getStatusCode());
        }
        return response.getBody() == null ? "" : response.getBody();
    }
}
