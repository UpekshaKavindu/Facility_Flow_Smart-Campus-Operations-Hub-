package com.web.facilityflow.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.web.facilityflow.config.InternalTokenService;
import com.web.facilityflow.model.*;
import com.web.facilityflow.repo.UserRepo;
import com.web.facilityflow.services.BookingService;
import com.web.facilityflow.services.ResourceService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.testcontainers.containers.MongoDBContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.util.Optional;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@Testcontainers
class InternalToolControllerTest {
    @Container
    static final MongoDBContainer MONGO = new MongoDBContainer("mongo:7.0");

    @DynamicPropertySource
    static void props(DynamicPropertyRegistry r) {
        r.add("spring.mongodb.uri", MONGO::getReplicaSetUrl);
        r.add("spring.mongodb.database", () -> "ff-test");
    }

    @Autowired MockMvc mvc;
    @MockitoBean InternalTokenService tokenService;
    @MockitoBean UserRepo userRepo;
    @MockitoBean ResourceService resourceService;
    @MockitoBean BookingService bookingService;

    @Test
    void searchResources_withValidToken_returnsData() throws Exception {
        when(tokenService.isValid("tok")).thenReturn(true);
        var u = new User(); u.setId("u1"); u.setRoles(Role.ROLE_USER); u.setName("Ann");
        when(userRepo.findById("u1")).thenReturn(Optional.of(u));
        when(resourceService.getAllResources(any(), any(), any(), any()))
                .thenReturn(new org.springframework.data.domain.PageImpl<>(java.util.List.of()));

        mvc.perform(post("/api/internal/tools/searchResources")
                        .header("X-Internal-Token", "tok")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"actingUserId\":\"u1\",\"arguments\":{\"type\":\"Lab\"}}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.ok").value(true));
    }

    @Test
    void searchResources_withInvalidToken_throws() throws Exception {
        when(tokenService.isValid("bad")).thenReturn(false);
        mvc.perform(post("/api/internal/tools/searchResources")
                        .header("X-Internal-Token", "bad")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"actingUserId\":\"u1\",\"arguments\":{}}"))
                .andExpect(status().is5xxServerError());
    }
}