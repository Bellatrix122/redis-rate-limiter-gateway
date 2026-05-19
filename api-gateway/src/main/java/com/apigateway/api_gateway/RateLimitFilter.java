package com.apigateway.api_gateway;

import org.springframework.cloud.gateway.filter.GatewayFilter;
import org.springframework.cloud.gateway.filter.factory.AbstractGatewayFilterFactory;
import org.springframework.data.redis.core.ReactiveRedisTemplate;
import org.springframework.http.HttpStatus;
import org.springframework.http.server.reactive.ServerHttpResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import java.time.Duration;

@Component
public class RateLimitFilter extends AbstractGatewayFilterFactory<RateLimitFilter.Config> {

    private final ReactiveRedisTemplate<String, String> redisTemplate;

    private static final int MAX_REQUESTS = 50;  // max requests
    private static final int WINDOW_SECONDS = 60; // per 60 seconds (1 minute)

    public RateLimitFilter(ReactiveRedisTemplate<String, String> redisTemplate) {
        super(Config.class);
        this.redisTemplate = redisTemplate;
    }

    @Override
    public GatewayFilter apply(Config config) {
        return (exchange, chain) -> {

            // Get username from header (set by AuthFilter)
            String username = exchange.getRequest().getHeaders().getFirst("X-User-Id");

            // If no username (public endpoints), use IP address
            if (username == null) {
                username = exchange.getRequest().getRemoteAddress().getAddress().getHostAddress();
            }

            // Create Redis key
            long currentWindow = System.currentTimeMillis() / 1000 / WINDOW_SECONDS;
            String key = "rate_limit:" + username + ":" + currentWindow;

            // Increment counter in Redis
            return redisTemplate.opsForValue()
                    .increment(key)
                    .flatMap(count -> {
                        // Set expiry on first request in this window
                        if (count == 1) {
                            redisTemplate.expire(key, Duration.ofSeconds(WINDOW_SECONDS)).subscribe();
                        }

                        // Check if limit exceeded
                        if (count > MAX_REQUESTS) {
                            return onError(exchange, "Rate limit exceeded. Try again later.", HttpStatus.TOO_MANY_REQUESTS);
                        }

                        // Add rate limit headers to response
                        exchange.getResponse().getHeaders().add("X-RateLimit-Limit", String.valueOf(MAX_REQUESTS));
                        exchange.getResponse().getHeaders().add("X-RateLimit-Remaining", String.valueOf(MAX_REQUESTS - count));

                        // Continue to next filter
                        return chain.filter(exchange);
                    });
        };
    }

    private Mono<Void> onError(ServerWebExchange exchange, String err, HttpStatus httpStatus) {
        ServerHttpResponse response = exchange.getResponse();
        response.setStatusCode(httpStatus);
        return response.setComplete();
    }

    public static class Config {
        // Configuration properties
    }
}