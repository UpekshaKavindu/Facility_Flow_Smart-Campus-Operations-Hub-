package com.web.facilityflow.dto;

import lombok.Data;
import java.util.List;
import java.util.Map;

@Data
public class AssistantMessageResponse {
    private String conversationId;
    private String workflowId;
    private String status;            // NEEDS_CLARIFICATION | RECOMMENDATION_READY | WAITING_FOR_APPROVAL | COMPLETED | FAILED | CANCELLED
    private String message;
    private List<String> requiredFields;
    private List<Map<String, Object>> suggestions;
    private List<Map<String, Object>> sources;
}