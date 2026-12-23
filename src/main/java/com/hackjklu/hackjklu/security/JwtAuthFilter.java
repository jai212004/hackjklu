package com.hackjklu.hackjklu.security;

import com.hackjklu.hackjklu.service.JwtService;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;

/**
 * Runs before every request. For the pages that need a logged-in user it
 * checks the "jwt" cookie; with no valid token the request never reaches
 * the controller.
 */
@Component
public class JwtAuthFilter extends OncePerRequestFilter {

    /** Paths that need a valid login token. Everything else stays public. */
    private static final List<String> PROTECTED_PATHS = List.of(
            "/uploadresume.html",
            "/user/resumeret",
            "/user/getUserByEmail/"
    );

    private final JwtService jwtService;

    public JwtAuthFilter(JwtService jwtService) {
        this.jwtService = jwtService;
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        String path = request.getRequestURI();
        return PROTECTED_PATHS.stream().noneMatch(path::startsWith);
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        Optional<String> username = jwtService.validateAndGetUsername(readTokenCookie(request));
        if (username.isEmpty()) {
            if (request.getRequestURI().startsWith("/user/getUserByEmail/")) {
                response.sendError(HttpServletResponse.SC_UNAUTHORIZED, "Login required");
            } else {
                response.sendRedirect("/login.html");
            }
            return;
        }
        request.setAttribute("username", username.get());
        chain.doFilter(request, response);
    }

    private String readTokenCookie(HttpServletRequest request) {
        Cookie[] cookies = request.getCookies();
        if (cookies == null) {
            return null;
        }
        return Arrays.stream(cookies)
                .filter(c -> JwtService.COOKIE_NAME.equals(c.getName()))
                .map(Cookie::getValue)
                .findFirst()
                .orElse(null);
    }
}
