package com.devconnect.util;

import org.springframework.stereotype.Component;

import java.util.concurrent.atomic.AtomicLong;

/**
 * DevConnectMetrics tracks total service/API call counts across the application.
 */
@Component
public class DevConnectMetrics {

    private final AtomicLong totalApiCalls = new AtomicLong(0);

    public long incrementAndGet() {
        return totalApiCalls.incrementAndGet();
    }

    public long getTotalApiCalls() {
        return totalApiCalls.get();
    }
}
