package com.web.facilityflow.integration;

import com.web.facilityflow.model.Role;
import com.web.facilityflow.model.User;
import com.web.facilityflow.repo.UserRepo;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.testcontainers.containers.MongoDBContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import tools.jackson.databind.ObjectMapper;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@Testcontainers
class UserIntegrationTest {

    @Container
    static final MongoDBContainer MONGO = new MongoDBContainer("mongo:7.0");

    @DynamicPropertySource
    static void props(DynamicPropertyRegistry r) {
        r.add("spring.mongodb.uri", MONGO::getReplicaSetUrl);
        r.add("spring.mongodb.database", () -> "ff-user-test");
    }

    @Autowired MockMvc mockMvc;
    @Autowired ObjectMapper objectMapper;
    @Autowired UserRepo userRepo;
    @Autowired PasswordEncoder passwordEncoder;

    @BeforeEach
    void setUp() {
        userRepo.deleteAll();
    }

    private UsernamePasswordAuthenticationToken asUser(User u) {
        return new UsernamePasswordAuthenticationToken(
                u, null,
                List.of(new SimpleGrantedAuthority(u.getRoles().name())));
    }

    // ================================================================
    // TEST 1: Register new user — password encoded
    // ================================================================
    @Test
    void registerUser_persistsWithEncodedPassword() throws Exception {
        String body = """
                {
                    "email": "new@test.edu",
                    "name": "New User",
                    "password": "secret123",
                    "roles": "ROLE_USER"
                }
                """;

        mockMvc.perform(post("/api/users/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value("new@test.edu"))
                .andExpect(jsonPath("$.name").value("New User"));

        assertEquals(1, userRepo.count());
        User saved = userRepo.findByEmail("new@test.edu").orElseThrow();
        // Password must be encoded (not equal to raw)
        assertNotEquals("secret123", saved.getPassword());
        assertTrue(passwordEncoder.matches("secret123", saved.getPassword()));
    }

    // ================================================================
    // TEST 2: Login returns JWT
    // ================================================================
    @Test
    void login_validCredentials_returnsJwt() throws Exception {
        // Register first
        String registerBody = """
                {
                    "email": "login@test.edu",
                    "name": "Login User",
                    "password": "secret123",
                    "roles": "ROLE_USER"
                }
                """;
        mockMvc.perform(post("/api/users/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(registerBody))
                .andExpect(status().isOk());

        // Now login
        String loginBody = """
                {
                    "email": "login@test.edu",
                    "password": "secret123"
                }
                """;

        String responseBody = mockMvc.perform(post("/api/users/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(loginBody))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();

        // Response is a JWT string (not JSON, depending on your controller)
        assertNotNull(responseBody);
        assertFalse(responseBody.isEmpty());
        // JWTs typically start with "eyJ"
        assertTrue(responseBody.startsWith("eyJ"));
    }

    // ================================================================
    // TEST 3: Login with bad password → 4xx/error
    // ================================================================
    @Test
    void login_badPassword_returnsError() throws Exception {
        String registerBody = """
                {
                    "email": "badpw@test.edu",
                    "name": "Bad",
                    "password": "correct123",
                    "roles": "ROLE_USER"
                }
                """;
        mockMvc.perform(post("/api/users/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(registerBody))
                .andExpect(status().isOk());

        String loginBody = """
                {
                    "email": "badpw@test.edu",
                    "password": "wrongpassword"
                }
                """;

        // AuthenticationManager throws → 500 (or 401 depending on handler)
        mockMvc.perform(post("/api/users/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(loginBody))
                .andExpect(status().is5xxServerError());
    }

    // ================================================================
    // TEST 4: /api/users/me returns current user
    // ================================================================
    @Test
    void getCurrentUser_returnsAuthenticatedUser() throws Exception {
        User u = userRepo.save(User.builder()
                .email("me@test.edu")
                .name("Me")
                .password(passwordEncoder.encode("x"))
                .roles(Role.ROLE_USER)
                .build());

        mockMvc.perform(get("/api/users/me")
                        .with(authentication(asUser(u))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value("me@test.edu"))
                .andExpect(jsonPath("$.name").value("Me"));
    }

    // ================================================================
    // TEST 5: /api/users/greet — requires ROLE_USER
    // ================================================================
    @Test
    void greet_asUser_returnsGreeting() throws Exception {
        User u = userRepo.save(User.builder()
                .email("greet@test.edu").name("Greet")
                .password("x").roles(Role.ROLE_USER).build());

        mockMvc.perform(get("/api/users/greet")
                        .with(authentication(asUser(u))))
                .andExpect(status().isOk());
    }

    @Test
    void greet_unauthenticated_returns401() throws Exception {
        mockMvc.perform(get("/api/users/greet"))
                .andExpect(status().isUnauthorized());
    }

    // ================================================================
    // TEST 6: Register with existing email — duplicates allowed or handled
    // ================================================================
    @Test
    void register_duplicateEmail_createsSecondRecord() throws Exception {
        // Note: your UserService currently doesn't prevent duplicates.
        // This test documents the current behavior.
        String body = """
                {
                    "email": "dup@test.edu",
                    "name": "First",
                    "password": "x",
                    "roles": "ROLE_USER"
                }
                """;
        mockMvc.perform(post("/api/users/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isOk());

        mockMvc.perform(post("/api/users/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isOk());

        // Two records (no uniqueness constraint in current impl)
        assertEquals(2, userRepo.count());
    }
}