package com.web.facilityflow.dto;

import lombok.Data;

@Data
public class StatusUpdateRequest {
    private String status; // e.g., "IN_PROGRESS", "RESOLVED"
}
