package com.web.facilityflow.dto;

import com.web.facilityflow.model.Ticket;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class TicketRequest {
    private String resourceId; // optional

    @NotBlank(message = "Category is required")
    private String category;

    @NotBlank(message = "Description is required")
    private String description;

    @NotNull(message = "Priority is required")
    private Ticket.Priority priority;

    @NotBlank(message = "Contact details are required")
    private String contactDetails;
}