package com.web.facilityflow.model;

import lombok.Data;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import java.util.List;

@Document(collection = "resources")
@Data
public class Resource {
    @Id
    private String id;

    @NotBlank
    private String name;

    @NotBlank
    private String type; // "Lecture Hall", "Lab", "Meeting Room", "Projector"

    @Positive
    private int capacity;

    @NotBlank
    private String location;

    @NotNull
    private Status status; // ACTIVE, OUT_OF_SERVICE

    private List<String> availabilityWindows; // e.g., ["Mon-Fri 09:00-17:00"]

    public enum Status {
        ACTIVE, OUT_OF_SERVICE
    }
}
