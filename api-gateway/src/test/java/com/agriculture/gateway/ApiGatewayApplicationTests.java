package com.agriculture.gateway;

import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.reactive.AutoConfigureWebTestClient;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpHeaders;
import org.springframework.test.web.reactive.server.WebTestClient;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.Date;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@AutoConfigureWebTestClient
class ApiGatewayApplicationTests {

	private static final String JWT_SECRET = "test-only-secret-key-at-least-32-bytes-long";

	@Autowired
	private WebTestClient webTestClient;

	@Test
	void contextLoads() {
	}

	@Test
	void adminEndpointRejectsMissingToken() {
		webTestClient.get().uri("/api/admin/test")
				.exchange()
				.expectStatus().isUnauthorized();
	}

	@Test
	void validAdminTokenCanReachAdminEndpoint() {
		webTestClient.get().uri("/api/admin/test")
				.header(HttpHeaders.AUTHORIZATION, "Bearer " + token("alice", "ADMIN"))
				.exchange()
				.expectStatus().isOk()
				.expectBody(String.class)
				.isEqualTo("Welcome Admin! Admin access granted.");
	}

	@Test
	void farmerTokenCannotAccessAdminEndpoint() {
		webTestClient.get().uri("/api/admin/test")
				.header(HttpHeaders.AUTHORIZATION, "Bearer " + token("farmer", "FARMER"))
				.exchange()
				.expectStatus().isForbidden();
	}

	@Test
	void rejectsMalformedToken() {
		webTestClient.get().uri("/api/admin/test")
				.header(HttpHeaders.AUTHORIZATION, "Bearer not-a-jwt")
				.exchange()
				.expectStatus().isUnauthorized();
	}

	private String token(String username, String role) {
		SecretKey key = Keys.hmacShaKeyFor(JWT_SECRET.getBytes(StandardCharsets.UTF_8));
		long now = System.currentTimeMillis();
		return Jwts.builder()
				.subject(username)
				.claim("role", role)
				.issuedAt(new Date(now))
				.expiration(new Date(now + 60_000))
				.signWith(key)
				.compact();
	}
}
