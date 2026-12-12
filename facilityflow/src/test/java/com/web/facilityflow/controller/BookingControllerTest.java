package com.web.facilityflow.controller;

import com.web.facilityflow.dto.BookingResponse;
import com.web.facilityflow.services.BookingService;
import com.web.facilityflow.services.CustomUserDetailService;
import com.web.facilityflow.services.JWTService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.testcontainers.containers.MongoDBContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@Testcontainers
class BookingControllerTest {

    @Container
    static final MongoDBContainer MONGO = new MongoDBContainer("mongo:7.0");

    @DynamicPropertySource
    static void props(DynamicPropertyRegistry r) {
        r.add("spring.mongodb.uri", MONGO::getReplicaSetUrl);
        r.add("spring.mongodb.database", () -> "ff-test");
    }

    @Autowired MockMvc mockMvc;

    @MockitoBean
    BookingService bookingService;
    @MockitoBean
    JWTService jwtService;
    @MockitoBean
    CustomUserDetailService userDetailsService;

    @Test
    void getAllBookings_asAdmin_returnsOk() throws Exception {
        when(bookingService.getAllBookings(any(), any(), any(), any()))
                .thenReturn(List.of(new BookingResponse()));

        mockMvc.perform(get("/api/bookings")
                        .with(user("admin@test.com").roles("ADMIN")))
                .andExpect(status().isOk());
    }

    @Test
    void getAllBookings_asUser_forbidden() throws Exception {
        mockMvc.perform(get("/api/bookings")
                        .with(user("user@test.com").roles("USER")))
                .andExpect(status().isForbidden());
    }

    @Test
    void getAllBookings_unauthenticated_returns401() throws Exception {
        mockMvc.perform(get("/api/bookings"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void approveBooking_asAdmin_ok() throws Exception {
        when(bookingService.approveBooking("b1")).thenReturn(new BookingResponse());

        mockMvc.perform(put("/api/bookings/b1/approve")
                        .with(user("admin@test.com").roles("ADMIN")))
                .andExpect(status().isOk());
    }
}