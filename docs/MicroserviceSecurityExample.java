# Ejemplo de SecurityConfig para MICROSERVICIOS (NO para Gateway)
# Archivo: src/main/java/com/TaskFlow/productService/config/SecurityConfig.java

package com.TaskFlow.productService.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

@Configuration
@EnableWebSecurity
public class SecurityConfig {

    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        http
            .csrf(csrf -> csrf.disable())
            .authorizeHttpRequests(authz -> authz
                // Solo permitir requests que vengan del Gateway
                .requestMatchers("/actuator/**").permitAll()
                .anyRequest().authenticated()
            )
            // NO validar JWT aquí - confiar en headers del Gateway
            .addFilterBefore(new GatewayHeaderFilter(), UsernamePasswordAuthenticationFilter.class);
            
        return http.build();
    }
}

// Filtro simple que lee headers del Gateway
class GatewayHeaderFilter extends OncePerRequestFilter {
    
    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, 
                                  FilterChain filterChain) throws ServletException, IOException {
        
        String gatewayValidation = request.getHeader("X-Gateway-Validation");
        String userId = request.getHeader("X-User-Id");
        String userRole = request.getHeader("X-User-Role");
        
        // Solo procesar si viene del Gateway
        if ("passed".equals(gatewayValidation) && userId != null) {
            // Crear contexto de seguridad basado en headers
            UserContext.setCurrentUser(userId, userRole);
        } else {
            // Rechazar request que no viene del Gateway
            response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
            return;
        }
        
        filterChain.doFilter(request, response);
    }
}