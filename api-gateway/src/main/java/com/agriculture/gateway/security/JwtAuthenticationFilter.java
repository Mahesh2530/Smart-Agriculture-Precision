package com.agriculture.gateway.security;

import io.jsonwebtoken.Claims;
import org.springframework.http.HttpMethod;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.core.io.buffer.DataBuffer;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import org.springframework.web.server.WebFilter;
import org.springframework.web.server.WebFilterChain;

import reactor.core.publisher.Mono;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;

/**
 * WebFilter (not GlobalFilter) so it protects both proxied routes and controllers
 * hosted directly in the gateway, such as /api/admin/**.
 */
@Component
@Order(Ordered.HIGHEST_PRECEDENCE + 10)
public class JwtAuthenticationFilter implements WebFilter {

    @Value("${jwt.secret}")
    private String secret;

    private SecretKey getKey() {
        return Keys.hmacShaKeyFor(
                secret.getBytes(StandardCharsets.UTF_8)
        );
    }

    @Override
    public Mono<Void> filter(
            ServerWebExchange exchange,
            WebFilterChain chain) {

        String path = exchange.getRequest()
                .getURI()
                .getPath();


        if (exchange.getRequest().getMethod() == HttpMethod.OPTIONS
                || path.startsWith("/api/auth/")
                || path.startsWith("/actuator/")) {
            return chain.filter(exchange);
        }

        // Get Authorization header
        String authHeader = exchange.getRequest()
                .getHeaders()
                .getFirst(HttpHeaders.AUTHORIZATION);


        // JWT missing
        if (authHeader == null ||
                !authHeader.startsWith("Bearer ")) {

            return unauthorized(
                    exchange,
                    "Missing JWT token"
            );
        }

        // Remove "Bearer "
        String token = authHeader.substring(7);

        try {

            // Validate JWT
            Claims claims = Jwts.parser()
                    .verifyWith(getKey())
                    .build()
                    .parseSignedClaims(token)
                    .getPayload();

            String username = claims.getSubject();
            String role = claims.get("role", String.class);


            // Store user information
            exchange.getAttributes()
                    .put("username", username);

            exchange.getAttributes()
                    .put("role", role);

            // Role-specific namespaces. Other /api endpoints require a valid JWT.
            if (username == null || username.isBlank()) {
                return unauthorized(exchange, "Invalid JWT subject");
            }
            if (path.startsWith("/api/admin/") && !"ADMIN".equalsIgnoreCase(role)) {
                return forbidden(exchange, "Admin access required");
            }
            if (path.startsWith("/api/farmer/") && !"FARMER".equalsIgnoreCase(role)) {
                return forbidden(exchange, "Farmer access required");
            }
            if (!"ADMIN".equalsIgnoreCase(role) && !"FARMER".equalsIgnoreCase(role)) {
                return forbidden(exchange, "Unsupported user role");
            }

            // Overwrite identity headers only after validating the signed token.
            var authenticatedRequest = exchange.getRequest().mutate()
                    .headers(headers -> {
                        headers.remove("X-Auth-Username");
                        headers.remove("X-Auth-Role");
                        headers.set("X-Auth-Username", username);
                        headers.set("X-Auth-Role", role.toUpperCase());
                    }).build();
            return chain.filter(exchange.mutate().request(authenticatedRequest).build());

        } catch (Exception e) {


            return unauthorized(
                    exchange,
                    "Invalid or expired JWT token"
            );
        }
    }

    private Mono<Void> unauthorized(
            ServerWebExchange exchange,
            String message) {

        exchange.getResponse()
                .setStatusCode(HttpStatus.UNAUTHORIZED);

        exchange.getResponse()
                .getHeaders()
                .add(
                        HttpHeaders.CONTENT_TYPE,
                        "application/json"
                );

        String response =
                "{\"error\":\"" + message + "\"}";

        DataBuffer buffer = exchange.getResponse()
                .bufferFactory()
                .wrap(
                        response.getBytes(
                                StandardCharsets.UTF_8
                        )
                );

        return exchange.getResponse()
                .writeWith(Mono.just(buffer));
    }

    private Mono<Void> forbidden(
            ServerWebExchange exchange,
            String message) {

        exchange.getResponse()
                .setStatusCode(HttpStatus.FORBIDDEN);

        exchange.getResponse()
                .getHeaders()
                .add(
                        HttpHeaders.CONTENT_TYPE,
                        "application/json"
                );

        String response =
                "{\"error\":\"" + message + "\"}";

        DataBuffer buffer = exchange.getResponse()
                .bufferFactory()
                .wrap(
                        response.getBytes(
                                StandardCharsets.UTF_8
                        )
                );

        return exchange.getResponse()
                .writeWith(Mono.just(buffer));
    }
}