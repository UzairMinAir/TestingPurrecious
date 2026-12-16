package com.purrecious.api.security;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class TokenServiceTest {
    private static final String SECRET = "test-secret-with-at-least-32-characters";

    @Test
    void verifiesIssuedTokenAndRejectsTampering() {
        TokenService tokens = new TokenService(new ObjectMapper(), SECRET,
            Clock.fixed(Instant.parse("2026-01-01T00:00:00Z"), ZoneOffset.UTC));
        ApiPrincipal principal = new ApiPrincipal(42, "staff", "Admin");

        String token = tokens.issue(principal);

        assertEquals(principal, tokens.verify(token));
        assertNull(tokens.verify(token.substring(0, token.length() - 2) + "ab"));
    }

    @Test
    void rejectsExpiredToken() {
        Instant issuedAt = Instant.parse("2026-01-01T00:00:00Z");
        TokenService issuer = new TokenService(new ObjectMapper(), SECRET, Clock.fixed(issuedAt, ZoneOffset.UTC));
        String token = issuer.issue(new ApiPrincipal(7, "customer", null));
        TokenService verifier = new TokenService(new ObjectMapper(), SECRET,
            Clock.fixed(issuedAt.plusSeconds(43200), ZoneOffset.UTC));

        assertNull(verifier.verify(token));
    }
}
