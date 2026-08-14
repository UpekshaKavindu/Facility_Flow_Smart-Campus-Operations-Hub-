package com.web.facilityflow.dto;

import com.web.facilityflow.model.Resource;
import lombok.Data;
import java.util.List;

@Data
public class ResourceResponse {
    private String id;
    private String name;
    private String type;
    private int capacity;
    private String location;
    private Resource.Status status;
    private List<String> availabilityWindows;
}