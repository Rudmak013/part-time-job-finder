package com.jobfinder.security;

import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.Date;

import javax.crypto.SecretKey;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import com.jobfinder.model.User;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;

/**
 * Issues and checks JSON Web Tokens (HMAC-SHA256).
 * The signing secret comes from the JWT_SECRET environment variable and is never stored in the
 * source code. If it is missing (local demo), a random secret is generated at start-up, which
 * simply means everyone has to log in again after a restart.
 */
@Service
public class JwtService {

    private static final Logger log = LoggerFactory.getLogger(JwtService.class);

    private final SecretKey key;
    private final Duration lifetime;

    public JwtService(@Value("${app.jwt.secret:}") String secret, @Value("${app.jwt.lifetime-minutes:240}") long minutes) {
        byte[] bytes;
        if (secret == null || secret.isBlank()) {
            bytes = new byte[48];
            new SecureRandom().nextBytes(bytes);
            log.warn("JWT_SECRET is not set: using a random secret for this run (tokens end when the server restarts)");
        } else {
            bytes = secret.getBytes(StandardCharsets.UTF_8);
            if (bytes.length < 32) {
                throw new IllegalStateException("JWT_SECRET must be at least 32 characters long");
            }
        }
        this.key = Keys.hmacShaKeyFor(bytes);
        this.lifetime = Duration.ofMinutes(minutes);
    }

    public String issue(User user) {
        Instant now = Instant.now();
        return Jwts.builder()
                .subject(user.getId())
                .claim("email", user.getEmail())
                .claim("role", user.getRole().name())
                .issuedAt(Date.from(now))
                .expiration(Date.from(now.plus(lifetime)))
                .signWith(key)
                .compact();
    }

    /** Returns the claims of a valid token; throws JwtException for a bad signature, wrong format or expiry. */
    public Claims verify(String token) throws JwtException {
        return Jwts.parser().verifyWith(key).build().parseSignedClaims(token).getPayload();
    }

    public long lifetimeSeconds() {
        return lifetime.toSeconds();
    }

    /** For tests: a token that expired a minute ago. */
    String issueExpired(User user) {
        Instant past = Instant.now().minusSeconds(120);
        return Jwts.builder().subject(user.getId()).claim("role", user.getRole().name())
                .issuedAt(Date.from(past.minusSeconds(60))).expiration(Date.from(past)).signWith(key).compact();
    }

    static String randomSecret() {
        byte[] b = new byte[48];
        new SecureRandom().nextBytes(b);
        return Base64.getEncoder().encodeToString(b);
    }
}
