package com.web.facilityflow.services;

import com.web.facilityflow.dto.ResourceRequest;
import com.web.facilityflow.dto.ResourceResponse;
import com.web.facilityflow.exceptions.ResourceNotFoundException;
import com.web.facilityflow.model.Resource;
import com.web.facilityflow.repo.ResourceRepo;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.modelmapper.ModelMapper;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ResourceServiceTest {

    @Mock private ResourceRepo resourceRepository;
    @Mock private ModelMapper modelMapper;
    @InjectMocks private ResourceService resourceService;

    @Test
    void getResourceById_shouldReturn_whenExists() {
        Resource r = new Resource();
        r.setId("r1");
        when(resourceRepository.findById("r1")).thenReturn(Optional.of(r));
        when(modelMapper.map(r, ResourceResponse.class)).thenReturn(new ResourceResponse());

        assertNotNull(resourceService.getResourceById("r1"));
    }

    @Test
    void getResourceById_shouldThrow_whenMissing() {
        when(resourceRepository.findById("x")).thenReturn(Optional.empty());
        assertThrows(ResourceNotFoundException.class,
                () -> resourceService.getResourceById("x"));
    }

    @Test
    void createResource_shouldPersist() {
        ResourceRequest req = new ResourceRequest();
        req.setName("Hall A");
        Resource mapped = new Resource();
        when(modelMapper.map(req, Resource.class)).thenReturn(mapped);
        when(resourceRepository.save(mapped)).thenReturn(mapped);
        when(modelMapper.map(mapped, ResourceResponse.class)).thenReturn(new ResourceResponse());

        assertNotNull(resourceService.createResource(req));
        verify(resourceRepository).save(mapped);
    }

    @Test
    void deleteResource_shouldThrow_whenNotExists() {
        when(resourceRepository.existsById("x")).thenReturn(false);
        assertThrows(ResourceNotFoundException.class,
                () -> resourceService.deleteResource("x"));
    }
}