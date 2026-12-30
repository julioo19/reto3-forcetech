package com.julio.apigateway.error;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.webflux.error.ErrorWebExceptionHandler;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import java.net.ConnectException;


@Slf4j
@Component
@Order(-2)
@RequiredArgsConstructor
public class GatewayErrorHandler implements ErrorWebExceptionHandler {
    private final ErrorResponseWriter errorResponseWriter;

    @Override
    public Mono<Void> handle(ServerWebExchange exchange, Throwable ex) {
        if (exchange.getResponse().isCommitted()) {
            return Mono.error(ex);
        }
        if (ex instanceof ResponseStatusException rse && rse.getStatusCode().value() == 404) {
            return errorResponseWriter.write(exchange, HttpStatus.NOT_FOUND, "NOT_FOUND", "Recurso no encontrado");
        }
        if (ex instanceof ConnectException
                || (ex instanceof ResponseStatusException rse && rse.getStatusCode().is5xxServerError())) {
            log.error("Servicio de destino no disponible: {}", ex.getMessage());
            return errorResponseWriter.write(exchange, HttpStatus.SERVICE_UNAVAILABLE,
                    "SERVICE_UNAVAILABLE", "Servicio no disponible");
        }
        log.error("Error inesperado en el Gateway", ex);
        return errorResponseWriter.write(exchange, HttpStatus.INTERNAL_SERVER_ERROR,
                "INTERNAL_ERROR", "Error interno del servidor");
    }
}
