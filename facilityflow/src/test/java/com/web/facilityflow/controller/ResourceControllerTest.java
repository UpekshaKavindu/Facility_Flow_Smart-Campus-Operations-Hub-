package com.web.facilityflow.controller;

import com.web.facilityflow.dto.ResourceRequest;
import com.web.facilityflow.dto.ResourceResponse;
import com.web.facilityflow.exceptions.ResourceNotFoundException;
import com.web.facilityflow.model.Resource;
import com.web.facilityflow.services.CustomUserDetailService;
import com.web.facilityflow.services.JWTService;
import com.web.facilityflow.services.ResourceService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.http.MediaType;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.testcontainers.containers.MongoDBContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import tools.jackson.databind.ObjectMapper;   // ← Jackson 3 (Spring Boot 4 standard)

import java.util.List;

import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@Testcontainers
class ResourceControllerTest {

    @Container
    static final MongoDBContainer MONGO = new MongoDBContainer("mongo:7.0");

    @DynamicPropertySource
    static void props(DynamicPropertyRegistry r) {
        r.add("spring.mongodb.uri", MONGO::getReplicaSetUrl);
        r.add("spring.mongodb.database", () -> "ff-test");
    }

    @Autowired MockMvc mockMvc;
    @Autowired ObjectMapper objectMapper;

    @MockitoBean
    ResourceService resourceService;
    @MockitoBean
    JWTService jwtService;
    @MockitoBean
    CustomUserDetailService userDetailsService;

    private ResourceResponse sampleResponse() {
        ResourceResponse r = new ResourceResponse();
        r.setId("r1");
        r.setName("Hall A");
        r.setType("Lecture Hall");
        r.setCapacity(100);
        r.setLocation("Block A");
        r.setStatus(Resource.Status.ACTIVE);
        return r;
    }

    private ResourceRequest validRequest() {
        ResourceRequest req = new ResourceRequest();
        req.setName("Hall A");
        req.setType("Lecture Hall");
        req.setCapacity(100);
        req.setLocation("Block A");
        req.setStatus(Resource.Status.ACTIVE);
        req.setAvailabilityWindows(List.of("Mon-Fri 09:00-17:00"));
        return req;
    }

    // ---------- GET all ----------

    @Test
    void getAllResources_asUser_returnsPage() throws Exception {
        Page<ResourceResponse> page =
                new PageImpl<>(List.of(sampleResponse()), PageRequest.of(0, 10), 1);
        when(resourceService.getAllResources(any(), any(), any(), any(Pageable.class)))
                .thenReturn(page);

        mockMvc.perform(get("/api/resources")
                        .with(user("user@test.com").roles("USER")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].id").value("r1"))
                .andExpect(jsonPath("$.content[0].name").value("Hall A"));
    }

    @Test
    void getAllResources_withFilters_passesParams() throws Exception {
        Page<ResourceResponse> page =
                new PageImpl<>(List.of(sampleResponse()), PageRequest.of(0, 10), 1);
        when(resourceService.getAllResources(eq("Lab"), eq(20), eq("Block B"), any(Pageable.class)))
                .thenReturn(page);

        mockMvc.perform(get("/api/resources")
                        .param("type", "Lab")
                        .param("minCapacity", "20")
                        .param("location", "Block B")
                        .with(user("user@test.com").roles("USER")))
                .andExpect(status().isOk());

        verify(resourceService).getAllResources(eq("Lab"), eq(20), eq("Block B"), any());
    }

    @Test
    void getAllResources_unauthenticated_returns401() throws Exception {
        mockMvc.perform(get("/api/resources"))
                .andExpect(status().isUnauthorized());
    }

    // ---------- GET by id ----------

    @Test
    void getResourceById_found() throws Exception {
        when(resourceService.getResourceById("r1")).thenReturn(sampleResponse());

        mockMvc.perform(get("/api/resources/r1")
                        .with(user("user@test.com").roles("USER")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value("r1"));
    }

    @Test
    void getResourceById_notFound_returns404() throws Exception {
        when(resourceService.getResourceById("x"))
                .thenThrow(new ResourceNotFoundException("Resource not found with id: x"));

        mockMvc.perform(get("/api/resources/x")
                        .with(user("user@test.com").roles("USER")))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("Resource not found with id: x"));
    }

    // ---------- POST ----------

    @Test
    void createResource_asAdmin_returns201() throws Exception {
        when(resourceService.createResource(any(ResourceRequest.class)))
                .thenReturn(sampleResponse());

        mockMvc.perform(post("/api/resources")
                        .with(user("admin@test.com").roles("ADMIN"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(validRequest())))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value("r1"));
    }

    @Test
    void createResource_asUser_returns403() throws Exception {
        mockMvc.perform(post("/api/resources")
                        .with(user("user@test.com").roles("USER"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(validRequest())))
                .andExpect(status().isForbidden());

        verify(resourceService, never()).createResource(any());
    }

    @Test
    void createResource_invalidBody_returns400() throws Exception {
        ResourceRequest bad = new ResourceRequest(); // all fields null → validation errors

        mockMvc.perform(post("/api/resources")
                        .with(user("admin@test.com").roles("ADMIN"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(bad)))
                .andExpect(status().isBadRequest());
    }

    @Test
    void createResource_capacityZero_returns400() throws Exception {
        ResourceRequest req = validRequest();
        req.setCapacity(0);

        mockMvc.perform(post("/api/resources")
                        .with(user("admin@test.com").roles("ADMIN"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isBadRequest());
    }

    // ---------- PUT ----------

    @Test
    void updateResource_asAdmin_ok() throws Exception {
        when(resourceService.updateResource(eq("r1"), any(ResourceRequest.class)))
                .thenReturn(sampleResponse());

        mockMvc.perform(put("/api/resources/r1")
                        .with(user("admin@test.com").roles("ADMIN"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(validRequest())))
                .andExpect(status().isOk());
    }

    @Test
    void updateResource_asUser_forbidden() throws Exception {
        mockMvc.perform(put("/api/resources/r1")
                        .with(user("user@test.com").roles("USER"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(validRequest())))
                .andExpect(status().isForbidden());
    }

    // ---------- DELETE ----------

    @Test
    void deleteResource_asAdmin_returns204() throws Exception {
        doNothing().when(resourceService).deleteResource("r1");

        mockMvc.perform(delete("/api/resources/r1")
                        .with(user("admin@test.com").roles("ADMIN")))
                .andExpect(status().isNoContent());

        verify(resourceService).deleteResource("r1");
    }

    @Test
    void deleteResource_asUser_forbidden() throws Exception {
        mockMvc.perform(delete("/api/resources/r1")
                        .with(user("user@test.com").roles("USER")))
                .andExpect(status().isForbidden());
    }
}