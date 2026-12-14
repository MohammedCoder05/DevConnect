package com.devconnect.controller;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * HealthController provides endpoints to verify the backend is running.
 * This is the first controller in DevConnect.
 */
@RestController
public class HealthController {

    private final String appVersion;

    public HealthController(@Value("${app.version}") String appVersion) {
        this.appVersion = appVersion;
    }

    /**
     * GET /health
     * Returns a simple status message.
     */
    @GetMapping("/health")
    public String health() {
        return "DevConnect backend is live!";
    }

    /**
     * GET /api/v1/status
     * Returns structured status information as JSON.
     */
    @GetMapping("/api/v1/status")
    public Map<String, Object> status() {
        Map<String, Object> status = new LinkedHashMap<>();
        status.put("service", "devconnect");
        status.put("status", "running");
        status.put("version", appVersion);
        status.put("timestamp", LocalDateTime.now().toString());
        return status;
    }

    /**
     * GET /api/v1/ping
     * Returns a greeting using the optional name query parameter.
     */
    @GetMapping("/api/v1/ping")
    public String ping(@RequestParam(required = false) String name) {
        if (name == null || name.isBlank()) {
            return "Hello, World!";
        }
        return "Hello, " + name + "! DevConnect is ready.";
    }
}
