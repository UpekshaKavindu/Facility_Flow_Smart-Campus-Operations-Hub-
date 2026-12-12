package com.web.facilityflow.services;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.MongoDBContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@Testcontainers
class JWTServiceTest {

    @Container
    static final MongoDBContainer MONGO = new MongoDBContainer("mongo:7.0");

    @DynamicPropertySource
    static void props(DynamicPropertyRegistry r) {
        r.add("spring.mongodb.uri", MONGO::getReplicaSetUrl);
        r.add("spring.mongodb.database", () -> "ff-jwt-test");
    }

    @Autowired
    private JWTService jwtService;

    @Test
    void generateAndValidateToken_works() {
        String email = "test@example.com";
        String token = jwtService.generatetoken(email);

        assertNotNull(token);
        assertEquals(email, jwtService.extractUsername(token));
        assertTrue(jwtService.validateToken(token, email));
        assertFalse(jwtService.isTokenExpired(token));
    }

    @Test
    void validateToken_wrongUsername_returnsFalse() {
        String token = jwtService.generatetoken("user1@test.com");
        assertFalse(jwtService.validateToken(token, "user2@test.com"));
    }

    @Test
    void extractUsername_malformedToken_throws() {
        assertThrows(Exception.class, () ->
                jwtService.extractUsername("not.a.valid.jwt"));
    }
}