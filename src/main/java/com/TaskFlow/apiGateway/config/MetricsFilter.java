package com.TaskFlow.apiGateway.config;

import io.micrometer.core.instrument.MeterRegistry;
import org.springframework.cloud.gateway.filter.GatewayFilter;
import org.springframework.cloud.gateway.filter.factory.AbstractGatewayFilterFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import java.time.LocalDateTime;

@Component
public class MetricsFilter extends AbstractGatewayFilterFactory<MetricsFilter.Config> {

    private final MeterRegistry meterRegistry;

    public MetricsFilter(MeterRegistry meterRegistry) {
        super(Config.class);
        this.meterRegistry = meterRegistry;
    }

    @Override
    public GatewayFilter apply(Config config) {
        return (exchange, chain) -> {
            long startTime = System.currentTimeMillis();
            String serviceName = extractServiceName(exchange);
            String method = exchange.getRequest().getMethod().name();

            return chain.filter(exchange)
                    .then(Mono.fromRunnable(() -> {
                        long duration = System.currentTimeMillis() - startTime;
                        int statusCode = exchange.getResponse().getStatusCode().value();

                        // Métricas de tiempo de respuesta
                        meterRegistry.timer("gateway.request.duration",
                                "service", serviceName,
                                "method", method,
                                "status", String.valueOf(statusCode))
                                .record(duration, java.util.concurrent.TimeUnit.MILLISECONDS);

                        // Contador de requests
                        meterRegistry.counter("gateway.requests.total",
                                "service", serviceName,
                                "method", method,
                                "status", String.valueOf(statusCode))
                                .increment();
                    }));
        };
    }

    private String extractServiceName(ServerWebExchange exchange) {
        String path = exchange.getRequest().getURI().getPath();
        if (path.startsWith("/api/auth")) return "auth-service";
        if (path.startsWith("/api/products")) return "product-service";
        if (path.startsWith("/api/categories")) return "category-service";
        if (path.startsWith("/api/sales")) return "sales-service";
        if (path.startsWith("/api/cart")) return "cart-service";
        if (path.startsWith("/api/owners")) return "owner-service";
        if (path.startsWith("/api/images")) return "image-service";
        return "unknown-service";
    }

    public static class Config {
        // Configuración del filtro si es necesaria
    }
}