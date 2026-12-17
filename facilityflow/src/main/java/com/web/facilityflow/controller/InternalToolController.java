package com.web.facilityflow.controller;

import com.web.facilityflow.dto.ToolRequest;
import com.web.facilityflow.dto.ToolResponse;
import com.web.facilityflow.config.InternalTokenService;
import com.web.facilityflow.dto.BookingRequest;
import com.web.facilityflow.dto.BookingResponse;
import com.web.facilityflow.dto.ResourceResponse;
import com.web.facilityflow.exceptions.ResourceNotFoundException;
import com.web.facilityflow.model.Role;
import com.web.facilityflow.model.User;
import com.web.facilityflow.repo.UserRepo;
import com.web.facilityflow.services.BookingService;
import com.web.facilityflow.services.ResourceService;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/internal/tools")
@RequiredArgsConstructor
public class InternalToolController {
    private final InternalTokenService tokenService;
    private final UserRepo userRepo;
    private final ResourceService resourceService;
    private final BookingService bookingService;

    private User actingUser(HttpServletRequest req, ToolRequest body) {
        if (!tokenService.isValid(req.getHeader("X-Internal-Token"))) {
            throw new SecurityException("Invalid internal token");
        }
        if (body == null || body.getActingUserId() == null) {
            throw new IllegalArgumentException("actingUserId is required");
        }
        return userRepo.findById(body.getActingUserId())
                .orElseThrow(() -> new ResourceNotFoundException("Acting user not found"));
    }

    // searchResources — read only
    @PostMapping("/searchResources")
    public ResponseEntity<ToolResponse<List<ResourceResponse>>> searchResources(
            @RequestBody ToolRequest body, HttpServletRequest req) {
        actingUser(req, body);
        String type = (String) body.getArguments().getOrDefault("type", null);
        Integer minCapacity = body.getArguments().get("minCapacity") == null ? null
                : ((Number) body.getArguments().get("minCapacity")).intValue();
        String location = (String) body.getArguments().getOrDefault("location", null);
        List<ResourceResponse> list = resourceService.getAllResources(type, minCapacity, location,
                org.springframework.data.domain.PageRequest.of(0, 50)).getContent();
        return ResponseEntity.ok(ToolResponse.ok(list));
    }

    // getResourceDetails — read only
    @PostMapping("/getResourceDetails")
    public ResponseEntity<ToolResponse<ResourceResponse>> getResourceDetails(
            @RequestBody ToolRequest body, HttpServletRequest req) {
        actingUser(req, body);
        String id = (String) body.getArguments().get("resourceId");
        return ResponseEntity.ok(ToolResponse.ok(resourceService.getResourceById(id)));
    }

    // checkAvailability — read only (authoritative conflict check, excludes REJECTED/CANCELLED)
    @PostMapping("/checkAvailability")
    public ResponseEntity<ToolResponse<Map<String, Object>>> checkAvailability(
            @RequestBody ToolRequest body, HttpServletRequest req) {
        actingUser(req, body);
        String resourceId = (String) body.getArguments().get("resourceId");
        LocalDateTime start = LocalDateTime.parse((String) body.getArguments().get("startTime"));
        LocalDateTime end = LocalDateTime.parse((String) body.getArguments().get("endTime"));
        var excluded = List.of(com.web.facilityflow.model.Booking.Status.REJECTED,
                com.web.facilityflow.model.Booking.Status.CANCELLED);
        boolean conflict = !bookingService.findConflicts(resourceId, start, end, excluded).isEmpty();
        return ResponseEntity.ok(ToolResponse.ok(Map.of("available", !conflict)));
    }

    // prepareBookingRequest — writes a PENDING booking, acting as the user
    @PostMapping("/prepareBookingRequest")
    public ResponseEntity<ToolResponse<BookingResponse>> prepareBookingRequest(
            @RequestBody ToolRequest body, HttpServletRequest req) {
        User user = actingUser(req, body);
        Map<String, Object> a = body.getArguments();
        BookingRequest request = new BookingRequest();
        request.setResourceId((String) a.get("resourceId"));
        request.setStartTime(LocalDateTime.parse((String) a.get("startTime")));
        request.setEndTime(LocalDateTime.parse((String) a.get("endTime")));
        request.setPurpose((String) a.get("purpose"));
        request.setAttendees(((Number) a.get("attendees")).intValue());
        // User must be the requester; admins may act for others only via normal API.
        if (user.getRoles() == Role.ROLE_ADMIN) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN)
                    .body(ToolResponse.fail("NOT_ALLOWED", "Agents cannot book on behalf of users"));
        }
        BookingResponse response = bookingService.createBookingForUser(request, user);
        return ResponseEntity.ok(ToolResponse.ok(response));
    }
}