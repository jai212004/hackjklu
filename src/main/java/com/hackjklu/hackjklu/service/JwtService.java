package com.hackjklu.hackjklu.service;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.SignatureAlgorithm;
import io.jsonwebtoken.security.Keys;
import jakarta.servlet.http.Cookie;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Date;
import java.util.Optional;

/**
 * Makes and checks the login token (JWT) that lives in the "jwt" cookie.
 * The token says "this is user X, valid until time T", signed with JWT_SECRET
 * so nobody can change it without the signature breaking.
 */
@Service
public class JwtService {

    public static final String COOKIE_NAME = "jwt";

    private final SecretKey key;
    private final Duration lifetime;
    private final boolean secureCookie;

    public JwtService(@Value("${jwt.secret}") String secret,
                      @Value("${jwt.expiration-minutes:60}") long expirationMinutes,
                      @Value("${jwt.cookie-secure:true}") boolean secureCookie) {
        byte[] bytes = secret.getBytes(StandardCharsets.UTF_8);
        if (bytes.length < 32) {
            // HS256 needs a key of at least 256 bits; fail at startup, not at first login.
            throw new IllegalStateException("JWT_SECRET must be at least 32 characters long");
        }
        this.key = Keys.hmacShaKeyFor(bytes);
        this.lifetime = Duration.ofMinutes(expirationMinutes);
        this.secureCookie = secureCookie;
    }

    public String generateToken(String username) {
        Date now = new Date();
        return Jwts.builder()
                .setSubject(username)
                .claim("name", username)
                .setIssuedAt(now)
                .setExpiration(new Date(now.getTime() + lifetime.toMillis()))
                .signWith(key, SignatureAlgorithm.HS256)
                .compact();
    }

    /** The username inside the token, or empty if the token is missing, tampered with or expired. */
    public Optional<String> validateAndGetUsername(String token) {
        if (token == null || token.isBlank()) {
            return Optional.empty();
        }
        try {
            Claims claims = Jwts.parserBuilder()
                    .setSigningKey(key)
                    .build()
                    .parseClaimsJws(token) // checks the signature AND the expiry
                    .getBody();
            return Optional.ofNullable(claims.getSubject());
        } catch (JwtException | IllegalArgumentException e) {
            return Optional.empty();
        }
    }

    public Cookie createLoginCookie(String token) {
        return buildCookie(token, (int) lifetime.toSeconds());
    }

    public Cookie createLogoutCookie() {
        return buildCookie(null, 0); // max-age 0 tells the browser to delete it
    }

    private Cookie buildCookie(String value, int maxAgeSeconds) {
        Cookie cookie = new Cookie(COOKIE_NAME, value);
        cookie.setHttpOnly(true);   // page JavaScript can't read it
        cookie.setSecure(secureCookie);
        cookie.setPath("/");        // send it to every page, not only /user/*
        cookie.setMaxAge(maxAgeSeconds);
        return cookie;
    }
}
