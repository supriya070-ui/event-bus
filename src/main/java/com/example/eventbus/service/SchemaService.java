package com.example.eventbus.service;

import java.io.InputStream;
import java.util.HashMap;
import java.util.Map;


import org.everit.json.schema.Schema;
import org.everit.json.schema.loader.SchemaLoader;
import org.json.JSONObject;
import org.json.JSONTokener;
import org.springframework.core.io.Resource;
import org.springframework.core.io.support.PathMatchingResourcePatternResolver;
import org.springframework.stereotype.Service;

@Service
public class SchemaService {

    private final Map<String, Schema> schemas = new HashMap<>();

    public void loadSchemas() {
        try {
            PathMatchingResourcePatternResolver resolver = new PathMatchingResourcePatternResolver();
            Resource[] resources = resolver.getResources("classpath:schemas/*.json");
            for (Resource r : resources) {
                try (InputStream is = r.getInputStream()) {
                    JSONObject raw = new JSONObject(new JSONTokener(is));
                    Schema schema = SchemaLoader.load(raw);
                    String name = r.getFilename();
                    schemas.put(name, schema);
                }
            }
// SECURITY-FIX [AQ-2025-0013] LOW: Low silent exception swallowing in SchemaService.loadSchemas() — errors silently ignored, schema load failures undetectable
// Fix required: "context_id": "ctx_f5fba13cc54e",
        } catch (Exception e) {
        }
    }

    public Schema getSchema(String name) {
        return schemas.get(name);
    }
}
