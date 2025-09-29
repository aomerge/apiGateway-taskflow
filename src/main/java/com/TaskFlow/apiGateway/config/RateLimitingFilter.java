package com.TaskFlow.apiGateway.config;

import io.github.bucket4j.Bandwidth;
import io.github.bucket4j.Bucket;
import io.github.bucket4j.Refill;
import org.springframework.cloud.gateway.filter.GatewayFilter;
import org.springframework.cloud.gateway.filter.factory.AbstractGatewayFilterFactory;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import java.time.Duration;
import java.util.concurrent.ConcurrentHashMap;

@Component
public class RateLimitingFilter extends AbstractGatewayFilterFactory<RateLimitingFilter.Config> {

    private final ConcurrentHashMap<String, Bucket> buckets = new ConcurrentHashMap<>();

    public RateLimitingFilter() {
        super(Config.class);
    }

    @Override
    public GatewayFilter apply(Config config) {
        return (exchange, chain) -> {
            String clientId = getClientId(exchange);
            Bucket bucket = getBucket(clientId, config);

            if (bucket.tryConsume(1)) {
                return chain.filter(exchange);
            } else {
                exchange.getResponse().setStatusCode(HttpStatus.TOO_MANY_REQUESTS);
                exchange.getResponse().getHeaders().add("X-Rate-Limit-Retry-After", "60");
                exchange.getResponse().getHeaders().add("X-Rate-Limit-Remaining", "0");
                return exchange.getResponse().setComplete();
            }
        };
    }

    private String getClientId(ServerWebExchange exchange) {
        // Usar IP como identificador por defecto, con fallback seguro
        String clientIp = exchange.getRequest().getRemoteAddress() != null ? 
            exchange.getRequest().getRemoteAddress().getAddress().getHostAddress() : "unknown";
        
        // También considerar el header X-User-Id si está disponible para rate limiting por usuario
        String userId = exchange.getRequest().getHeaders().getFirst("X-User-Id");
        return userId != null ? "user:" + userId : "ip:" + clientIp;
    }

    private Bucket getBucket(String clientId, Config config) {
        return buckets.computeIfAbsent(clientId, key -> {
            // Configuración compatible con Bucket4j 7.6.0
            Bandwidth limit = Bandwidth.classic(
                config.getRequestsPerMinute(), 
                Refill.intervally(config.getRequestsPerMinute(), Duration.ofMinutes(1))
            );
            
            return Bucket.builder()
                    .addLimit(limit)
                    .build();
        });
    }

    public static class Config {
        private int requestsPerMinute = 100; // Límite por defecto

        public int getRequestsPerMinute() {
            return requestsPerMinute;
        }

        public void setRequestsPerMinute(int requestsPerMinute) {
            this.requestsPerMinute = requestsPerMinute;
        }
    }
}