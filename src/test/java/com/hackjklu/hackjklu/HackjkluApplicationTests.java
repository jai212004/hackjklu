package com.hackjklu.hackjklu;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.TestPropertySource;

// Dummy values so the app can start in tests without real secrets.
@SpringBootTest
@TestPropertySource(properties = {
		"jwt.secret=test-secret-that-is-at-least-32-characters",
		"serpapi.api-key=test",
		"spring.mail.password=test"
})
class HackjkluApplicationTests {

	@Test
	void contextLoads() {
	}

}
