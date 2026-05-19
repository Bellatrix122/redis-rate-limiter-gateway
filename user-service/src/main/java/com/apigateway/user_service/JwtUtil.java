package com.apigateway.user_service;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.SignatureAlgorithm;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.security.Key;
import java.util.Date;
import java.util.HashMap;
import java.util.Map;

@Component   // tells Spring to manage this class as a bean
public class JwtUtil {

    // reads jwt.secret from application.yml
    @Value("${jwt.secret}")
    private String secret;

    // reads jwt.expiration from application.yml
    @Value("${jwt.expiration}")
    private Long expiration;

    // converts secret string into a secure cryptographic key
    private Key getSigningKey() {
        return Keys.hmacShaKeyFor(secret.getBytes());
    }

    // ─────────────────────────────────────────
    // GENERATE TOKEN — called during login
    // ─────────────────────────────────────────
    public String generateToken(String username) {
        Map<String, Object> claims = new HashMap<>();
        // you can add extra info here like roles:
        // claims.put("role", "ADMIN");

        return Jwts.builder()
                .setClaims(claims)
                .setSubject(username)          // who this token belongs to
                .setIssuedAt(new Date())        // when token was created
                .setExpiration(new Date(System.currentTimeMillis() + expiration)) // when it expires
                .signWith(getSigningKey(), SignatureAlgorithm.HS256)  // sign with secret key
                .compact();                    // build the token string
    }

    // ─────────────────────────────────────────
    // VALIDATE TOKEN — called by gateway
    // ─────────────────────────────────────────
    public boolean validateToken(String token) {
        try {
            Jwts.parserBuilder()
                    .setSigningKey(getSigningKey())  // use same secret key
                    .build()
                    .parseClaimsJws(token);          // if this doesn't throw = valid
            return true;
        } catch (Exception e) {
            // token is invalid, expired, or tampered
            return false;
        }
    }

    // ─────────────────────────────────────────
    // EXTRACT USERNAME — get username from token
    // ─────────────────────────────────────────
    public String extractUsername(String token) {
        return extractAllClaims(token).getSubject();
    }

    // ─────────────────────────────────────────
    // CHECK EXPIRY — is token expired?
    // ─────────────────────────────────────────
    public boolean isTokenExpired(String token) {
        return extractAllClaims(token)
                .getExpiration()
                .before(new Date());
    }

    // ─────────────────────────────────────────
    // PRIVATE HELPER — extract all data from token
    // ─────────────────────────────────────────
    private Claims extractAllClaims(String token) {
        return Jwts.parserBuilder()
                .setSigningKey(getSigningKey())
                .build()
                .parseClaimsJws(token)
                .getBody();
    }
}