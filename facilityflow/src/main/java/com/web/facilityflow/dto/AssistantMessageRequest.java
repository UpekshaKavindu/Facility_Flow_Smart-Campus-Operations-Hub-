package com.web.facilityflow.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class AssistantMessageRequest {
    @NotBlank(message = "message is required")
    private String message;
    private String conversationId; // optional
}