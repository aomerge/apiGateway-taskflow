package com.TaskFlow.apiGateway.config;

import org.springframework.cloud.gateway.route.RouteLocator;
import org.springframework.cloud.gateway.route.builder.RouteLocatorBuilder;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class GatewayConfig {

    private final AuthenticationFilter authenticationFilter;
    private final RateLimitingFilter rateLimitingFilter;
    private final MetricsFilter metricsFilter;

    public GatewayConfig(AuthenticationFilter authenticationFilter, 
                        RateLimitingFilter rateLimitingFilter,
                        MetricsFilter metricsFilter) {
        this.authenticationFilter = authenticationFilter;
        this.rateLimitingFilter = rateLimitingFilter;
        this.metricsFilter = metricsFilter;
    }

    @Bean
    public RouteLocator gatewayRoutes(RouteLocatorBuilder builder) {
        return builder.routes()
                // Auth Service - Rutas públicas sin autenticación
                .route("auth-public", r -> r.path("/api/auth/login", "/api/auth/register")
                        .filters(f -> f
                                .filter(rateLimitingFilter.apply(new RateLimitingFilter.Config()))
                                .filter(metricsFilter.apply(new MetricsFilter.Config()))
                                .stripPrefix(2))
                        .uri("lb://AUTH-TASKFLOW"))
                
                // Auth Service - Rutas protegidas
                .route("auth-protected", r -> r.path("/api/auth/**")
                        .filters(f -> f
                                .filter(authenticationFilter.apply(new AuthenticationFilter.Config()))
                                .filter(rateLimitingFilter.apply(new RateLimitingFilter.Config()))
                                .filter(metricsFilter.apply(new MetricsFilter.Config()))
                                .stripPrefix(2)
                                .circuitBreaker(cb -> cb
                                        .setName("auth-circuit-breaker")
                                        .setFallbackUri("forward:/fallback/auth")))
                        .uri("lb://AUTH-TASKFLOW"))

                // Product Service
                .route("product-service", r -> r.path("/api/products/**")
                        .filters(f -> f
                                .filter(authenticationFilter.apply(new AuthenticationFilter.Config()))
                                .filter(rateLimitingFilter.apply(createRateLimitConfig(200)))
                                .filter(metricsFilter.apply(new MetricsFilter.Config()))
                                .stripPrefix(2)
                                .circuitBreaker(cb -> cb
                                        .setName("product-circuit-breaker")
                                        .setFallbackUri("forward:/fallback/product"))
                                .retry(retryConfig -> retryConfig
                                        .setRetries(3)
                                        .setBackoff(java.time.Duration.ofMillis(100), 
                                                   java.time.Duration.ofMillis(1000), 
                                                   2, true)))
                        .uri("lb://PRODUCT-TASKFLOW"))

                // Category Service
                .route("category-service", r -> r.path("/api/categories/**")
                        .filters(f -> f
                                .filter(authenticationFilter.apply(new AuthenticationFilter.Config()))
                                .filter(rateLimitingFilter.apply(new RateLimitingFilter.Config()))
                                .filter(metricsFilter.apply(new MetricsFilter.Config()))
                                .stripPrefix(2)
                                .circuitBreaker(cb -> cb
                                        .setName("category-circuit-breaker")
                                        .setFallbackUri("forward:/fallback/category")))
                        .uri("lb://CATEGORY-TASKFLOW"))

                // Sales Service
                .route("sales-service", r -> r.path("/api/sales/**")
                        .filters(f -> f
                                .filter(authenticationFilter.apply(new AuthenticationFilter.Config()))
                                .filter(rateLimitingFilter.apply(createRateLimitConfig(50)))
                                .filter(metricsFilter.apply(new MetricsFilter.Config()))
                                .stripPrefix(2)
                                .addRequestHeader("X-Service-Name", "sales-service")
                                .addResponseHeader("X-Response-Time", String.valueOf(System.currentTimeMillis())))
                        .uri("lb://SALES-TASKFLOW"))

                // Shopping Cart Service
                .route("cart-service", r -> r.path("/api/cart/**")
                        .filters(f -> f
                                .filter(authenticationFilter.apply(new AuthenticationFilter.Config()))
                                .filter(rateLimitingFilter.apply(new RateLimitingFilter.Config()))
                                .filter(metricsFilter.apply(new MetricsFilter.Config()))
                                .stripPrefix(2))
                        .uri("lb://SHOPPING-CART-TASKFLOW"))

                // Owner Service
                .route("owner-service", r -> r.path("/api/owners/**")
                        .filters(f -> f
                                .filter(authenticationFilter.apply(new AuthenticationFilter.Config()))
                                .filter(rateLimitingFilter.apply(new RateLimitingFilter.Config()))
                                .filter(metricsFilter.apply(new MetricsFilter.Config()))
                                .stripPrefix(2))
                        .uri("lb://OWNER-TASKFLOW"))

                // Image Service
                .route("image-service", r -> r.path("/api/images/**")
                        .filters(f -> f
                                .filter(authenticationFilter.apply(new AuthenticationFilter.Config()))
                                .filter(rateLimitingFilter.apply(createRateLimitConfig(300)))
                                .filter(metricsFilter.apply(new MetricsFilter.Config()))
                                .stripPrefix(2))
                        .uri("lb://IMG-PRODUCT-TASKFLOW"))

                .build();
    }

    private RateLimitingFilter.Config createRateLimitConfig(int requestsPerMinute) {
        RateLimitingFilter.Config config = new RateLimitingFilter.Config();
        config.setRequestsPerMinute(requestsPerMinute);
        return config;
    }
}