package com.example.api_gateway.security;

import com.example.api_gateway.dto.TokenValidationResponse;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.core.Ordered;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.WebClient;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import java.util.Set;

@Component
public class AuthFilter implements GlobalFilter, Ordered {

    private final WebClient webClient;

    // Change if needed (docker later we will change hostnames)
    private static final String AUTH_VALIDATE_URL = "http://auth-service:5001/auth/validate-token";
    private static final Set<HttpMethod> ADMIN_METHODS =
            Set.of(HttpMethod.DELETE);

    public AuthFilter(WebClient.Builder builder) {
        this.webClient = builder.build();
    }

    @Override
    public Mono<Void> filter(ServerWebExchange exchange,
                             org.springframework.cloud.gateway.filter.GatewayFilterChain chain) {

        String path = exchange.getRequest().getURI().getPath();

        // 1) Allow auth endpoints without token
        if (path.startsWith("/auth")) {
            return chain.filter(exchange);
        }

        // 2) Only protect /products (add other services later similarly)
        if (!path.startsWith("/products")) {
            return chain.filter(exchange);
        }

        // 3) Read token
        String authHeader = exchange.getRequest().getHeaders().getFirst("Authorization");
        if (authHeader == null || !authHeader.startsWith("Bearer ")) {
            exchange.getResponse().setStatusCode(HttpStatus.UNAUTHORIZED);
            return exchange.getResponse().setComplete();
        }

        // 4) Call auth-service to validate token
        return webClient.get()
                .uri(AUTH_VALIDATE_URL)
                .header("Authorization", authHeader)
                .retrieve()
                .onStatus(status -> status.is4xxClientError() || status.is5xxServerError(),
                        resp -> Mono.error(new RuntimeException("Token invalid")))
                .bodyToMono(TokenValidationResponse.class)
                .flatMap(resp -> {
                    if (resp == null || !resp.isValid()) {
                        exchange.getResponse().setStatusCode(HttpStatus.UNAUTHORIZED);
                        return exchange.getResponse().setComplete();
                    }

                    // 5) Role enforcement: ADMIN only for POST/PUT/DELETE on /products/**
                    HttpMethod method = exchange.getRequest().getMethod();
                    if (method != null && ADMIN_METHODS.contains(method)) {
                        String role = resp.getRole();
                        if (role == null || !role.equalsIgnoreCase("ADMIN")) {
                            exchange.getResponse().setStatusCode(HttpStatus.FORBIDDEN);
                            return exchange.getResponse().setComplete();
                        }
                    }

                    // 6) Inject headers for downstream services
                    ServerWebExchange mutated = exchange.mutate()
                            .request(r -> r.header("X-User-Id", String.valueOf(resp.getUserId()))
                                    .header("X-User-Role", String.valueOf(resp.getRole())))
                            .build();

                    return chain.filter(mutated);
                })
                .onErrorResume(e -> {
                    exchange.getResponse().setStatusCode(HttpStatus.UNAUTHORIZED);
                    return exchange.getResponse().setComplete();
                });
    }

    @Override
    public int getOrder() {
        return -1; // run early
    }
}