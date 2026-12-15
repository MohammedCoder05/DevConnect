package com.devconnect.dto.developer;

import com.devconnect.model.Developer;

/**
 * Minimal Developer summary DTO containing only ID and name (Ticket DC-65).
 */
public class DeveloperSummaryResponse {

    private Long id;
    private String name;

    public DeveloperSummaryResponse() {}

    public static DeveloperSummaryResponse from(Developer developer) {
        DeveloperSummaryResponse summary = new DeveloperSummaryResponse();
        summary.id = developer.getId();
        summary.name = developer.getName();
        return summary;
    }

    public Long getId() { return id; }
    public String getName() { return name; }
}
