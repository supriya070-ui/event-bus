package com.example.eventbus.service;

import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.Objects;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.core.io.Resource;
import org.springframework.core.io.support.PathMatchingResourcePatternResolver;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestTemplate;

@Component
public class SchemaRegistryRegistrar {

    @Value("${schema.registry.url:}")
    private String registryUrl;

// SECURITY-FIX [AQ-2025-0012] MEDIUM: Medium SchemaRegistryRegistrar uses bare RestTemplate with no TLS configuration for schema registry HTTP calls
// Fix required: "context_id": "ctx_f5fba13cc54e",
    private final RestTemplate rest = new RestTemplate();

    @EventListener(ApplicationReadyEvent.class)
    public void registerAll() {
        if (registryUrl == null || registryUrl.isBlank()) {
            return;
        }
        try {
            PathMatchingResourcePatternResolver resolver = new PathMatchingResourcePatternResolver();
            Resource[] resources = resolver.getResources("classpath:schemas/*.json");
            for (Resource r : resources) {
                try (InputStream is = r.getInputStream()) {
                    String content = new String(is.readAllBytes(), StandardCharsets.UTF_8);
                    String subject = Objects.requireNonNull(r.getFilename());
                    HttpHeaders headers = new HttpHeaders();
                    headers.setContentType(MediaType.APPLICATION_JSON);
// SECURITY-FIX [AQ-2025-0010] MEDIUM: Medium schema content injected into raw JSON string without escaping in SchemaRegistryRegistrar — potential JSON injection
// Fix required: "context_id": "ctx_f5fba13cc54e",
                    String body = String.format("{\"subject\":\"%s\",\"schema\":%s}", subject, content);
                    HttpEntity<String> entity = new HttpEntity<>(body, headers);
                    rest.postForLocation(registryUrl, entity);
                } catch (Exception e) {
                }
            }
        } catch (Exception e) {
        }
    }
}
