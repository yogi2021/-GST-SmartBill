
package com.yogii.gstsmartbill.security.jwt;

import com.yogii.gstsmartbill.entity.User;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import java.util.Date;

@Service
public class JwtService {

    private final SecretKey secretKey;
    private final long jwtExpiration;

    public JwtService(
            @Value("${app.jwt.secret}") String secret,
            @Value("${app.jwt.expiration}") long jwtExpiration) {

        this.secretKey = Keys.hmacShaKeyFor(
                Decoders.BASE64.decode(secret)
        );

        this.jwtExpiration = jwtExpiration;
    }

    // Generate JWT Token
    public String generateToken(User user) {

        Date issuedAt = new Date();

        Date expiration = new Date(
                issuedAt.getTime() + jwtExpiration
        );

        return Jwts.builder()
                .subject(user.getEmail())
                .claim("userId", user.getId())
                .claim("tenantId", user.getTenant().getId())
                .claim("role", user.getRole().name())
                .issuedAt(issuedAt)
                .expiration(expiration)
                .signWith(secretKey)
                .compact();
    }

    // Extract all claims from token
    public Claims extractAllClaims(String token) {

        return Jwts.parser()
                .verifyWith(secretKey)
                .build()
                .parseSignedClaims(token)
                .getPayload();
    }

    // Extract username (email) from token
    public String extractUsername(String token) {

        return extractAllClaims(token).getSubject();
    }

    // Validate JWT token
    public boolean isTokenValid(String token, User user) {

        Claims claims = extractAllClaims(token);

        String email = claims.getSubject();

        Number userIdValue = claims.get("userId", Number.class);

        Number tenantIdValue = claims.get("tenantId", Number.class);

        Date expiration = claims.getExpiration();

        if (email == null
                || userIdValue == null
                || tenantIdValue == null
                || expiration == null
                || user == null
                || user.getId() == null
                || user.getTenant() == null
                || user.getTenant().getId() == null
                || user.getEmail() == null) {

            return false;
        }

        return email.equals(user.getEmail())

                && Long.valueOf(userIdValue.longValue())
                .equals(user.getId())

                && Long.valueOf(tenantIdValue.longValue())
                .equals(user.getTenant().getId())

                && expiration.after(new Date());
    }
}
