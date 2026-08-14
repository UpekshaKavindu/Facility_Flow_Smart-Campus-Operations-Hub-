package com.web.facilityflow.services;

import com.web.facilityflow.dto.ResourceRequest;
import com.web.facilityflow.dto.ResourceResponse;
import com.web.facilityflow.exceptions.ResourceNotFoundException;
import com.web.facilityflow.model.Resource;
import com.web.facilityflow.repo.ResourceRepo;
import lombok.RequiredArgsConstructor;
import org.modelmapper.ModelMapper;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
public class ResourceService {
    private final ResourceRepo resourceRepository;
    private final ModelMapper modelMapper;

    public Page<ResourceResponse> getAllResources(String type, Integer minCapacity, String location, Pageable pageable) {
        if (type != null || minCapacity != null || location != null) {
            List<Resource> resources = resourceRepository.findByFilters(
                    type != null ? type : "",
                    minCapacity != null ? minCapacity : 0,
                    location != null ? location : ""
            );
            return null;
        }
        Page<Resource> resources = resourceRepository.findAll(pageable);
        return resources.map(res -> modelMapper.map(res, ResourceResponse.class));
    }

    public ResourceResponse getResourceById(String id) {
        Resource resource = resourceRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Resource not found with id: " + id));
        return modelMapper.map(resource, ResourceResponse.class);
    }

    public ResourceResponse createResource(ResourceRequest request) {
        Resource resource = modelMapper.map(request, Resource.class);
        Resource saved = resourceRepository.save(resource);
        return modelMapper.map(saved, ResourceResponse.class);
    }

    public ResourceResponse updateResource(String id, ResourceRequest request) {
        Resource existing = resourceRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Resource not found with id: " + id));
        // Update fields
        existing.setName(request.getName());
        existing.setType(request.getType());
        existing.setCapacity(request.getCapacity());
        existing.setLocation(request.getLocation());
        existing.setStatus(request.getStatus());
        existing.setAvailabilityWindows(request.getAvailabilityWindows());
        Resource updated = resourceRepository.save(existing);
        return modelMapper.map(updated, ResourceResponse.class);
    }

    public void deleteResource(String id) {
        if (!resourceRepository.existsById(id)) {
            throw new ResourceNotFoundException("Resource not found with id: " + id);
        }
        resourceRepository.deleteById(id);
    }
}