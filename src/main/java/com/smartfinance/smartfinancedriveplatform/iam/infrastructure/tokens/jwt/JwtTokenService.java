package com.smartfinance.smartfinancedriveplatform.iam.infrastructure.tokens.jwt;

import com.smartfinance.smartfinancedriveplatform.iam.application.outboundservices.tokens.TokenService;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import jakarta.annotation.PostConstruct;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.Date;
import java.util.List;
import java.util.UUID;

/**
 * Service responsible for generating and validating JWT access, refresh & reset tokens using JJWT.
 */
@Service
public class JwtTokenService implements TokenService {

    @Value("${authorization.jwt.secret}")
    private String secret;

    @Value("${authorization.jwt.expiration-ms:900000}") // 15 minutes default
    private long expirationMs;

    @Value("${authorization.jwt.refresh-expiration-ms:604800000}") // 7 days default
    private long refreshExpirationMs;

    @Value("${authorization.jwt.onboarding-expiration-ms:900000}") // 15 minutes default
    private long onboardingExpirationMs = 900000L;

    @PostConstruct
    public void validateSecret() {
        if (secret == null || secret.isBlank() || secret.getBytes(StandardCharsets.UTF_8).length < 32) {
            throw new IllegalStateException("JWT_SECRET environment variable is required and must be at least 32 bytes (256 bits) long.");
        }
    }

    private SecretKey getSigningKey() {
        validateSecret();
        byte[] keyBytes = secret.getBytes(StandardCharsets.UTF_8);
        return Keys.hmacShaKeyFor(keyBytes);
    }

    private static final String ISSUER = "smartfinance-drive-platform";
    private static final String AUDIENCE = "smartfinance-clients";

    @Override
    public String generateToken(String username, List<String> roles) {
        return generateToken(null, username, roles);
    }

    @Override
    public String generateToken(Long userId, String username, List<String> roles) {
        Date now = new Date();
        Date expiryDate = new Date(now.getTime() + expirationMs);

        var builder = Jwts.builder()
                .id(UUID.randomUUID().toString())
                .issuer(ISSUER)
                .audience().add(AUDIENCE).and()
                .notBefore(now)
                .subject(username)
                .claim("roles", roles)
                .claim("type", "access");

        if (userId != null) {
            builder.claim("userId", userId.toString());
        }

        return builder
                .issuedAt(now)
                .expiration(expiryDate)
                .signWith(getSigningKey())
                .compact();
    }

    @Override
    public String generateRefreshToken(String username) {
        Date now = new Date();
        Date expiryDate = new Date(now.getTime() + refreshExpirationMs);

        return Jwts.builder()
                .id(UUID.randomUUID().toString())
                .issuer(ISSUER)
                .audience().add(AUDIENCE).and()
                .notBefore(now)
                .subject(username)
                .claim("type", "refresh")
                .issuedAt(now)
                .expiration(expiryDate)
                .signWith(getSigningKey())
                .compact();
    }

    @Override
    public String generatePasswordResetToken(String username) {
        Date now = new Date();
        Date expiryDate = new Date(now.getTime() + 900000); // 15 minutes default for password reset

        return Jwts.builder()
                .id(UUID.randomUUID().toString())
                .issuer(ISSUER)
                .audience().add(AUDIENCE).and()
                .notBefore(now)
                .subject(username)
                .claim("type", "reset")
                .issuedAt(now)
                .expiration(expiryDate)
                .signWith(getSigningKey())
                .compact();
    }

    @Override
    public String generateOnboardingToken(Long userId, String username) {
        Date now = new Date();
        Date expiryDate = new Date(now.getTime() + onboardingExpirationMs);

        var builder = Jwts.builder()
                .id(UUID.randomUUID().toString())
                .issuer(ISSUER)
                .audience().add(AUDIENCE).and()
                .notBefore(now)
                .subject(username)
                .claim("roles", List.of("ROLE_ONBOARDING"))
                .claim("type", "onboarding");

        if (userId != null) {
            builder.claim("userId", userId.toString());
        }

        return builder
                .issuedAt(now)
                .expiration(expiryDate)
                .signWith(getSigningKey())
                .compact();
    }

    @Override
    public String getUsernameFromToken(String token) {
        Claims claims = Jwts.parser()
                .verifyWith(getSigningKey())
                .build()
                .parseSignedClaims(token)
                .getPayload();
        return claims.getSubject();
    }

    @Override
    public String getUserIdFromToken(String token) {
        try {
            Claims claims = Jwts.parser()
                    .verifyWith(getSigningKey())
                    .build()
                    .parseSignedClaims(token)
                    .getPayload();
            Object val = claims.get("userId");
            return val != null ? val.toString() : null;
        } catch (Exception e) {
            return null;
        }
    }

    @Override
    public String getJtiFromToken(String token) {
        try {
            Claims claims = Jwts.parser()
                    .verifyWith(getSigningKey())
                    .build()
                    .parseSignedClaims(token)
                    .getPayload();
            return claims.getId();
        } catch (Exception e) {
            return null;
        }
    }

    public Date getExpirationFromToken(String token) {
        try {
            Claims claims = Jwts.parser()
                    .verifyWith(getSigningKey())
                    .build()
                    .parseSignedClaims(token)
                    .getPayload();
            return claims.getExpiration();
        } catch (Exception e) {
            return null;
        }
    }

    @Override
    public boolean validateToken(String token) {
        return validateToken(token, "access");
    }

    @Override
    public boolean validateToken(String token, String expectedType) {
        if (token == null || token.isBlank()) {
            return false;
        }
        try {
            Claims claims = Jwts.parser()
                    .verifyWith(getSigningKey())
                    .build()
                    .parseSignedClaims(token)
                    .getPayload();

            String tokenType = claims.get("type", String.class);
            return expectedType != null && expectedType.equals(tokenType);
        } catch (JwtException | IllegalArgumentException e) {
            return false;
        }
    }
}
