package com.TaskFlow.apiGateway.controller;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.HashMap;
import java.util.Map;

@RestController
@RequestMapping("/fallback")
public class FallbackController {

    @GetMapping("/auth")
    public ResponseEntity<Map<String, Object>> authFallback() {
        return createFallbackResponse("auth-service", "Authentication service is temporarily unavailable");
    }

    @GetMapping("/category")
    public ResponseEntity<Map<String, Object>> categoryFallback() {
        return createFallbackResponse("category-service", "Category service is temporarily unavailable");
    }

    @GetMapping("/product")
    public ResponseEntity<Map<String, Object>> productFallback() {
        return createFallbackResponse("product-service", "Product service is temporarily unavailable");
    }

    @GetMapping("/{service}")
    public ResponseEntity<Map<String, Object>> genericFallback(@PathVariable String service) {
        return createFallbackResponse(service, service + " is temporarily unavailable");
    }

    private ResponseEntity<Map<String, Object>> createFallbackResponse(String service, String message) {
        Map<String, Object> response = new HashMap<>();
        response.put("error", true);
        response.put("service", service);
        response.put("message", message);
        response.put("timestamp", System.currentTimeMillis());
        response.put("suggestion", "Please try again later or contact support if the problem persists");
        
        return new ResponseEntity<>(response, HttpStatus.SERVICE_UNAVAILABLE);
    }
}