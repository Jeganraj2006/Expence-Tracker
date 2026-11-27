package com.smartexpense.service;

import static org.junit.jupiter.api.Assertions.*;

import com.smartexpense.security.JwtService;
import io.jsonwebtoken.JwtException;
import org.junit.jupiter.api.Test;

class JwtServiceTest {

    private static final String SECRET = "unit-test-secret-key-that-is-at-least-32-characters-long";

    @Test
    void tokenRoundTripReturnsEmail() {
        JwtService jwt = new JwtService(SECRET, 60_000);
        assertEquals("a@b.com", jwt.extractEmail(jwt.generateToken("a@b.com")));
    }

    @Test
    void expiredTokenIsRejected() {
        JwtService jwt = new JwtService(SECRET, -1_000);
        assertThrows(JwtException.class, () -> jwt.extractEmail(jwt.generateToken("a@b.com")));
    }

    @Test
    void tokenSignedWithAnotherKeyIsRejected() {
        JwtService other = new JwtService("another-secret-key-that-is-also-32-characters-long!!", 60_000);
        JwtService jwt = new JwtService(SECRET, 60_000);
        assertThrows(JwtException.class, () -> jwt.extractEmail(other.generateToken("a@b.com")));
    }
}
