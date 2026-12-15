package com.devconnect.controller;

import com.devconnect.util.DevConnectMetrics;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/api/v1/metrics")
public class MetricsController {

    private final DevConnectMetrics metrics;

    public MetricsController(DevConnectMetrics metrics) {
        this.metrics = metrics;
    }

    @GetMapping
    public ResponseEntity<Map<String, Long>> getMetrics() {
        return ResponseEntity.ok(Map.of("totalApiCalls", metrics.getTotalApiCalls()));
    }
}
