package com.web.facilityflow.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;

@Service
public class InternalTokenService {
    private final String expected;

    public InternalTokenService(@Value("${app.internal.token}") String expected) {
        this.expected = expected;
    }

    public boolean isValid(String provided) {
        if (provided == null || expected == null) return false;
        return MessageDigest.isEqual(
                provided.getBytes(StandardCharsets.UTF_8),
                expected.getBytes(StandardCharsets.UTF_8));
    }

    public String headerValue() { return expected; }
}