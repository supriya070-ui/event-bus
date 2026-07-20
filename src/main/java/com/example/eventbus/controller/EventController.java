package com.example.eventbus.controller;

import org.everit.json.schema.Schema;
import org.json.JSONObject;
import org.json.JSONTokener;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.example.eventbus.service.SchemaService;

@RestController
public class EventController {

    private final SchemaService schemaService;
    private final KafkaTemplate<String, String> kafkaTemplate;

    @Value("${app.topic:events}")
    private String topic;

    @Value("${app.dlq-topic:events-dlq}")
    private String dlqTopic;

    public EventController(SchemaService schemaService, KafkaTemplate<String, String> kafkaTemplate) {
        this.schemaService = schemaService;
        this.kafkaTemplate = kafkaTemplate;
    }

    @PostMapping("/publish")
    public ResponseEntity<String> publish(@RequestParam(name = "schema") String schemaName, @RequestBody String payload) {
        Schema schema = schemaService.getSchema(schemaName);
        if (schema == null) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body("Unknown schema");
        }
        try {
            JSONObject json = new JSONObject(new JSONTokener(payload));
            schema.validate(json);
            kafkaTemplate.send(topic, payload);
            return ResponseEntity.ok("published");
        } catch (org.everit.json.schema.ValidationException ve) {
            kafkaTemplate.send(dlqTopic, payload);
// SECURITY-FIX [AQ-2025-0011] MEDIUM: Medium validation exception message exposed to HTTP caller — information disclosure via EventController
// Fix required: "context_id": "ctx_f5fba13cc54e",
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body("validation failed: " + ve.getMessage());
        } catch (Exception e) {
            kafkaTemplate.send(dlqTopic, payload);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body("error processing");
        }
    }
}
