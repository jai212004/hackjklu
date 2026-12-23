package com.hackjklu.hackjklu.controller;

import com.hackjklu.hackjklu.entity.UserCred;
import com.hackjklu.hackjklu.repository.UserRepository;
import com.hackjklu.hackjklu.service.JwtService;
import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * Starts the real app (filters, controllers, BCrypt) with a fake UserRepository,
 * so it runs without MongoDB.
 */
@SpringBootTest
@AutoConfigureMockMvc
@TestPropertySource(properties = {
        "jwt.secret=test-secret-that-is-at-least-32-characters",
        "serpapi.api-key=test",
        "spring.mail.password=test"
})
class LoginFlowTest {

    @Autowired MockMvc mvc;
    @Autowired PasswordEncoder passwordEncoder;
    @Autowired JwtService jwtService;
    @MockitoBean UserRepository userRepository;

    @Test
    void signUpStoresAHashNotThePassword() throws Exception {
        mvc.perform(post("/user/addUser")
                        .param("username", "jai").param("email", "jai@example.com")
                        .param("DOB", "2004-01-01").param("phone", "9999999999")
                        .param("password", "hunter22"))
                .andExpect(status().isOk())
                .andExpect(content().string("true"));

        ArgumentCaptor<UserCred> saved = ArgumentCaptor.forClass(UserCred.class);
        verify(userRepository).save(saved.capture());
        String stored = saved.getValue().getPassword();
        assertNotEquals("hunter22", stored);
        assertTrue(stored.startsWith("$2"), "BCrypt hashes start with $2");
        assertTrue(passwordEncoder.matches("hunter22", stored));
    }

    @Test
    void loginSetsCookieThatOpensTheProtectedPage() throws Exception {
        UserCred user = new UserCred("jai", "jai@example.com", "2004-01-01",
                passwordEncoder.encode("hunter22"), "9999999999");
        when(userRepository.findByUsernameIgnoreCase("jai")).thenReturn(List.of(user));

        // wrong password: no cookie, no redirect (same as before)
        MvcResult bad = mvc.perform(post("/user/validate").param("username", "jai").param("password", "nope"))
                .andExpect(status().isOk()).andReturn();
        assertNull(bad.getResponse().getCookie("jwt"));

        MvcResult ok = mvc.perform(post("/user/validate").param("username", "jai").param("password", "hunter22"))
                .andExpect(redirectedUrl("/uploadresume.html")).andReturn();
        Cookie jwt = ok.getResponse().getCookie("jwt");
        assertNotNull(jwt);
        assertEquals("/", jwt.getPath());
        assertEquals(3600, jwt.getMaxAge());

        mvc.perform(get("/uploadresume.html")).andExpect(redirectedUrl("/login.html"));
        mvc.perform(get("/uploadresume.html").cookie(jwt)).andExpect(status().isOk());
        mvc.perform(get("/login.html")).andExpect(status().isOk());
    }

    @Test
    void userJsonHasNoPassword() throws Exception {
        UserCred user = new UserCred("jai", "jai@example.com", "2004-01-01", "$2a$10$hash", "9999999999");
        when(userRepository.findFirstByEmailIgnoreCase("jai@example.com")).thenReturn(java.util.Optional.of(user));
        Cookie jwt = new Cookie("jwt", jwtService.generateToken("jai"));

        mvc.perform(get("/user/getUserByEmail/jai@example.com")).andExpect(status().isUnauthorized());
        mvc.perform(get("/user/getUserByEmail/jai@example.com").cookie(jwt))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value("jai@example.com"))
                .andExpect(jsonPath("$.password").doesNotExist());
    }
}
