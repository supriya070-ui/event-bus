package com.example.eventbus.controller;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import com.example.eventbus.service.AgenticLogAnalysisService;

@RestController
public class AgenticLogController {

    private final AgenticLogAnalysisService agenticLogAnalysisService;

    public AgenticLogController(AgenticLogAnalysisService agenticLogAnalysisService) {
        this.agenticLogAnalysisService = agenticLogAnalysisService;
    }

    @PostMapping("/logs/analyze")
    public ResponseEntity<Map<String, Object>> analyze(@RequestBody Map<String, Object> request) {
        List<String> logs = extractLogs(request);
        if (logs.isEmpty()) {
            return ResponseEntity.badRequest().body(Map.of("status", "error", "message", "No logs provided"));
        }

        try {
            String result = agenticLogAnalysisService.analyzeLogs(logs);
            return ResponseEntity.ok(Map.of("status", "success", "result", result));
        } catch (IllegalStateException ex) {
            return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE)
                    .body(Map.of("status", "error", "message", ex.getMessage()));
        } catch (Exception ex) {
            return ResponseEntity.status(HttpStatus.BAD_GATEWAY)
                    .body(Map.of("status", "error", "message", "Failed to analyze logs"));
        }
    }

    private List<String> extractLogs(Map<String, Object> request) {
        Object logsValue = request.get("logs");
        if (logsValue instanceof List<?> list) {
            List<String> parsed = new ArrayList<>();
            for (Object item : list) {
                if (item != null) {
                    parsed.add(item.toString());
                }
            }
            return parsed;
        }

        Object messageValue = request.get("message");
        if (messageValue instanceof String message && !message.isBlank()) {
            return Arrays.asList(message.split("\\R"));
        }

        return List.of();
    }
}
