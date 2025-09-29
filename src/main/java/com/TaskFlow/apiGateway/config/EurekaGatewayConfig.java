package com.TaskFlow.apiGateway.config;

import org.springframework.cloud.client.discovery.DiscoveryClient;
import org.springframework.cloud.gateway.discovery.DiscoveryClientRouteDefinitionLocator;
import org.springframework.cloud.gateway.discovery.DiscoveryLocatorProperties;
import org.springframework.cloud.gateway.filter.FilterDefinition;
import org.springframework.cloud.gateway.handler.predicate.PredicateDefinition;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.ArrayList;
import java.util.List;

@Configuration
public class EurekaGatewayConfig {

    /**
     * Configuración avanzada de descubrimiento para el Gateway
     * DIFERENTE de microservicios normales: Gateway necesita descubrir y enrutar
     */
    @Bean
    public DiscoveryClientRouteDefinitionLocator discoveryClientRouteLocator(
            DiscoveryClient discoveryClient, 
            DiscoveryLocatorProperties properties) {
        
        // Configuración específica para Gateway
        properties.setEnabled(true);
        properties.setLowerCaseServiceId(true);
        
        // Filtros automáticos que se aplican a servicios descubiertos
        List<FilterDefinition> filters = new ArrayList<>();
        
        // StripPrefix automático para rutas dinámicas
        FilterDefinition stripPrefix = new FilterDefinition();
        stripPrefix.setName("StripPrefix");
        stripPrefix.addArg("parts", "2");
        filters.add(stripPrefix);
        
        // Rate limiting automático para servicios descubiertos
        FilterDefinition rateLimit = new FilterDefinition();
        rateLimit.setName("RequestRateLimiter");
        rateLimit.addArg("redis-rate-limiter.replenishRate", "10");
        rateLimit.addArg("redis-rate-limiter.burstCapacity", "20");
        filters.add(rateLimit);
        
        properties.setFilters(filters);
        
        // Predicados personalizados para rutas automáticas
        List<PredicateDefinition> predicates = new ArrayList<>();
        PredicateDefinition pathPredicate = new PredicateDefinition();
        pathPredicate.setName("Path");
        pathPredicate.addArg("pattern", "'/api/' + serviceId.toLowerCase() + '/**'");
        predicates.add(pathPredicate);
        
        properties.setPredicates(predicates);
        
        return new DiscoveryClientRouteDefinitionLocator(discoveryClient, properties);
    }
}