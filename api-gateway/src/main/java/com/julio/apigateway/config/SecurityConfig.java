package com.julio.apigateway.config;

import com.julio.apigateway.error.ErrorResponseWriter;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpStatus;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.reactive.EnableWebFluxSecurity;
import org.springframework.security.config.web.server.ServerHttpSecurity;
import org.springframework.security.web.server.SecurityWebFilterChain;
import org.springframework.security.web.server.ServerAuthenticationEntryPoint;

@Configuration
@EnableWebFluxSecurity
@RequiredArgsConstructor
public class SecurityConfig {

    private final ErrorResponseWriter errorResponseWriter;

    @Bean
    public SecurityWebFilterChain securityWebFilterChain(ServerHttpSecurity http) {
        return http
                .csrf(ServerHttpSecurity.CsrfSpec::disable)
                .authorizeExchange(ex -> ex
                        .pathMatchers("/actuator/health",
                                "/swagger-ui.html", "/swagger-ui/**", "/webjars/**",
                                "/v3/api-docs/**", "/order-service/v3/api-docs", "/inventory-service/v3/api-docs")
                        .permitAll()
                        .anyExchange().authenticated())
                .oauth2ResourceServer(oauth -> oauth
                        .jwt(Customizer.withDefaults())
                        .authenticationEntryPoint(authenticationEntryPoint()))
                .exceptionHandling(ex -> ex
                        .authenticationEntryPoint(authenticationEntryPoint())
                        .accessDeniedHandler((exchange, denied) ->
                                errorResponseWriter.write(exchange, HttpStatus.FORBIDDEN, "FORBIDDEN", "Acceso denegado")))
                .build();
    }

    private ServerAuthenticationEntryPoint authenticationEntryPoint() {
        return (exchange, ex) -> {
            boolean expired = ex.getMessage() != null && ex.getMessage().toLowerCase().contains("expired");
            return errorResponseWriter.write(exchange, HttpStatus.UNAUTHORIZED,
                    expired ? "TOKEN_EXPIRED" : "UNAUTHORIZED",
                    expired ? "El token ha expirado" : "Token ausente o inválido");
        };
    }
}