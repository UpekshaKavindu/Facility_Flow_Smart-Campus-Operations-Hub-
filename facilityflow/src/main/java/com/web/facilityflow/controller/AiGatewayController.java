package com.web.facilityflow.controller;

import com.web.facilityflow.dto.AssistantMessageRequest;
import com.web.facilityflow.dto.AssistantMessageResponse;
import com.web.facilityflow.config.InternalTokenService;
import com.web.facilityflow.model.User;
import com.web.facilityflow.services.UserService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.slf4j.MDC;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.client.RestTemplate;

import java.util.Map;

@RestController
@RequestMapping("/api/ai")
@RequiredArgsConstructor
public class AiGatewayController {
    private final UserService userService;
    private final InternalTokenService tokenService;

    @Value("${app.ai.base-url}")
    private String aiBaseUrl;

    private final RestTemplate restTemplate = new RestTemplate();

    @PostMapping("/assistant/messages")
    public ResponseEntity<AssistantMessageResponse> assistantMessages(
            @Valid @RequestBody AssistantMessageRequest request) {
        User currentUser = userService.getCurrentUser();
        String correlationId = MDC.get("correlationId");

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        headers.set("X-Internal-Token", tokenService.headerValue());
        if (correlationId != null) headers.set("X-Correlation-Id", correlationId);

        Map<String, Object> forward = Map.of(
                "userId", currentUser.getId(),
                "userRole", currentUser.getRoles().name(),
                "message", request.getMessage(),
                "conversationId", request.getConversationId() == null ? "" : request.getConversationId(),
                "correlationId", correlationId == null ? "" : correlationId
        );
        ResponseEntity<AssistantMessageResponse> aiResponse = restTemplate.postForEntity(
                aiBaseUrl + "/internal/assistant/messages",
                new HttpEntity<>(forward, headers),
                AssistantMessageResponse.class);
        return ResponseEntity.ok(aiResponse.getBody());
    }

    @GetMapping("/workflows/{workflowId}")
    public ResponseEntity<Map> getWorkflow(@PathVariable String workflowId) {
        // Part 3 will implement workflow lookup. Placeholder until then.
        return ResponseEntity.ok(Map.of("workflowId", workflowId, "status", "NOT_IMPLEMENTED"));
    }
}