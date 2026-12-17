package com.web.facilityflow.dto;

import lombok.Data;
import java.util.Map;

@Data
public class ToolRequest {
    private String actingUserId;
    private Map<String, Object> arguments;
}