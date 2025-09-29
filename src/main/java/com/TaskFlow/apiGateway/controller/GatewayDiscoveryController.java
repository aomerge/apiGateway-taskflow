package com.TaskFlow.apiGateway.controller;

import org.springframework.cloud.client.ServiceInstance;
import org.springframework.cloud.client.discovery.DiscoveryClient;
import org.springframework.cloud.gateway.route.Route;
import org.springframework.cloud.gateway.route.RouteLocator;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/gateway")
public class GatewayDiscoveryController {

    private final DiscoveryClient discoveryClient;
    private final RouteLocator routeLocator;

    public GatewayDiscoveryController(DiscoveryClient discoveryClient, RouteLocator routeLocator) {
        this.discoveryClient = discoveryClient;
        this.routeLocator = routeLocator;
    }

    /**
     * Muestra TODOS los servicios que el Gateway puede descubrir
     * DIFERENTE de microservicio normal: Gateway necesita ver TODOS los servicios
     */
    @GetMapping("/services")
    public Map<String, Object> getDiscoveredServices() {
        Map<String, Object> response = new HashMap<>();
        List<String> services = discoveryClient.getServices();
        
        response.put("total_services", services.size());
        response.put("services", services);
        response.put("gateway_role", "SERVICE_DISCOVERY_AND_ROUTING");
        response.put("explanation", "Gateway descubre TODOS los servicios para poder enrutarlos");
        
        return response;
    }

    /**
     * Muestra las instancias de un servicio específico para load balancing
     * CLAVE: Gateway necesita esta info para lb://SERVICE-NAME
     */
    @GetMapping("/services/{serviceName}/instances")
    public Map<String, Object> getServiceInstances(@PathVariable String serviceName) {
        Map<String, Object> response = new HashMap<>();
        List<ServiceInstance> instances = discoveryClient.getInstances(serviceName.toUpperCase());
        
        response.put("service", serviceName);
        response.put("instances_count", instances.size());
        response.put("instances", instances.stream().map(instance -> {
            Map<String, Object> instanceInfo = new HashMap<>();
            instanceInfo.put("host", instance.getHost());
            instanceInfo.put("port", instance.getPort());
            instanceInfo.put("uri", instance.getUri());
            instanceInfo.put("metadata", instance.getMetadata());
            return instanceInfo;
        }).toList());
        
        response.put("load_balancing", "lb://" + serviceName.toUpperCase());
        response.put("gateway_benefit", "Gateway automáticamente balancea carga entre estas instancias");
        
        return response;
    }

    /**
     * Muestra las rutas activas del Gateway
     * ÚNICO DEL GATEWAY: Solo el Gateway maneja rutas
     */
    @GetMapping("/routes")
    public Map<String, Object> getActiveRoutes() {
        Map<String, Object> response = new HashMap<>();
        
        List<Route> routes = routeLocator.getRoutes().collectList().block();
        
        response.put("total_routes", routes != null ? routes.size() : 0);
        response.put("routes", routes != null ? routes.stream().map(route -> {
            Map<String, Object> routeInfo = new HashMap<>();
            routeInfo.put("id", route.getId());
            routeInfo.put("uri", route.getUri().toString());
            routeInfo.put("predicates", route.getPredicates().toString());
            routeInfo.put("filters", route.getFilters().stream().map(f -> f.toString()).toList());
            return routeInfo;
        }).toList() : List.of());
        
        response.put("gateway_role", "ROUTING_MANAGER");
        response.put("explanation", "Solo el Gateway maneja rutas - los microservicios NO");
        
        return response;
    }

    /**
     * Health check específico del Gateway
     */
    @GetMapping("/health")
    public Map<String, Object> getGatewayHealth() {
        Map<String, Object> response = new HashMap<>();
        List<String> services = discoveryClient.getServices();
        
        long healthyServices = services.stream()
            .mapToLong(service -> discoveryClient.getInstances(service).size())
            .sum();
        
        response.put("gateway_status", "UP");
        response.put("discovered_services", services.size());
        response.put("total_service_instances", healthyServices);
        response.put("eureka_connection", discoveryClient != null ? "CONNECTED" : "DISCONNECTED");
        response.put("gateway_role", "ENTRY_POINT_AND_LOAD_BALANCER");
        
        return response;
    }
}