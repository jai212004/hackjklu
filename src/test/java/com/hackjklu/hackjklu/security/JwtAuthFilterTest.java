package com.hackjklu.hackjklu.security;

import com.hackjklu.hackjklu.service.JwtService;
import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import static org.junit.jupiter.api.Assertions.*;

/** Plain unit tests: no MongoDB, Gemini or mail server needed. */
class JwtAuthFilterTest {

    private static final String SECRET = "test-secret-that-is-at-least-32-characters";

    private final JwtService jwtService = new JwtService(SECRET, 60, true);
    private final JwtAuthFilter filter = new JwtAuthFilter(jwtService);

    @Test
    void validTokenReturnsUsername() {
        String token = jwtService.generateToken("jai");
        assertEquals("jai", jwtService.validateAndGetUsername(token).orElseThrow());
    }

    @Test
    void tamperedTokenIsRejected() {
        String token = jwtService.generateToken("jai");
        assertTrue(jwtService.validateAndGetUsername(token + "x").isEmpty());
    }

    @Test
    void expiredTokenIsRejected() {
        JwtService instantExpiry = new JwtService(SECRET, 0, true);
        String token = instantExpiry.generateToken("jai");
        assertTrue(instantExpiry.validateAndGetUsername(token).isEmpty());
    }

    @Test
    void shortSecretFailsAtStartup() {
        assertThrows(IllegalStateException.class, () -> new JwtService("too-short", 60, true));
    }

    @Test
    void protectedPageWithoutCookieRedirectsToLogin() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/uploadresume.html");
        MockHttpServletResponse response = new MockHttpServletResponse();
        MockFilterChain chain = new MockFilterChain();

        filter.doFilter(request, response, chain);

        assertEquals("/login.html", response.getRedirectedUrl());
        assertNull(chain.getRequest(), "request must not reach the page");
    }

    @Test
    void protectedPageWithValidCookieIsAllowed() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest("POST", "/user/resumeret");
        request.setCookies(new Cookie(JwtService.COOKIE_NAME, jwtService.generateToken("jai")));
        MockHttpServletResponse response = new MockHttpServletResponse();
        MockFilterChain chain = new MockFilterChain();

        filter.doFilter(request, response, chain);

        assertNotNull(chain.getRequest());
        assertEquals("jai", request.getAttribute("username"));
    }

    @Test
    void publicPageIsNotChecked() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/login.html");
        MockHttpServletResponse response = new MockHttpServletResponse();
        MockFilterChain chain = new MockFilterChain();

        filter.doFilter(request, response, chain);

        assertNotNull(chain.getRequest());
    }

    @Test
    void loginCookieIsSentToEveryPath() {
        Cookie cookie = jwtService.createLoginCookie("t");
        assertEquals("/", cookie.getPath());
        assertTrue(cookie.isHttpOnly());
        assertEquals(3600, cookie.getMaxAge());
    }
}
