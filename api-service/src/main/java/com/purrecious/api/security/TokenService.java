package com.purrecious.api.security;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Clock;
import java.time.Duration;
import java.util.Base64;

@Service
public class TokenService {
    private static final Duration TOKEN_LIFETIME = Duration.ofHours(12);
    private final ObjectMapper objectMapper;
    private final byte[] secret;
    private final Clock clock;

    @Autowired
    public TokenService(ObjectMapper objectMapper, @Value("${API_TOKEN_SECRET:}") String secret) {
        this(objectMapper, secret, Clock.systemUTC());
    }

    TokenService(ObjectMapper objectMapper, String secret, Clock clock) {
        if (secret == null || secret.getBytes(StandardCharsets.UTF_8).length < 32) {
            throw new IllegalStateException("API_TOKEN_SECRET must contain at least 32 characters.");
        }
        this.objectMapper = objectMapper;
        this.secret = secret.getBytes(StandardCharsets.UTF_8);
        this.clock = clock;
    }

    public String issue(ApiPrincipal principal) {
        try {
            Claims claims = new Claims(principal.id(), principal.role(), principal.accessLevel(),
                clock.instant().plus(TOKEN_LIFETIME).getEpochSecond());
            String payload = Base64.getUrlEncoder().withoutPadding()
                .encodeToString(objectMapper.writeValueAsBytes(claims));
            return payload + "." + Base64.getUrlEncoder().withoutPadding().encodeToString(sign(payload));
        } catch (Exception e) {
            throw new IllegalStateException("Could not issue authentication token.", e);
        }
    }

    public ApiPrincipal verify(String token) {
        try {
            String[] parts = token.split("\\.", -1);
            if (parts.length != 2) return null;
            byte[] suppliedSignature = Base64.getUrlDecoder().decode(parts[1]);
            if (!MessageDigest.isEqual(sign(parts[0]), suppliedSignature)) return null;
            Claims claims = objectMapper.readValue(Base64.getUrlDecoder().decode(parts[0]), Claims.class);
            if (claims.expiresAt() <= clock.instant().getEpochSecond() || claims.id() <= 0 ||
                (!"customer".equals(claims.role()) && !"staff".equals(claims.role()))) return null;
            return new ApiPrincipal(claims.id(), claims.role(), claims.accessLevel());
        } catch (Exception e) {
            return null;
        }
    }

    private byte[] sign(String payload) throws Exception {
        Mac mac = Mac.getInstance("HmacSHA256");
        mac.init(new SecretKeySpec(secret, "HmacSHA256"));
        return mac.doFinal(payload.getBytes(StandardCharsets.US_ASCII));
    }

    public record Claims(long id, String role, String accessLevel, long expiresAt) {}
}
