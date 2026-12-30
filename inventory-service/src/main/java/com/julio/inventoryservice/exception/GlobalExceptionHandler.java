package com.julio.inventoryservice.exception;

import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.bind.support.WebExchangeBindException;
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import org.springframework.web.server.ServerWebExchange;
import org.springframework.web.server.ServerWebInputException;
import reactor.core.publisher.Mono;

import java.util.stream.Collectors;

@RestControllerAdvice
@Slf4j
public class GlobalExceptionHandler {
    private static final String TRACE_ID_HEADER = "X-Trace-Id";

    private Mono<ResponseEntity<ErrorResponse>> build(ErrorCode code, String message, ServerWebExchange exchange) {
        return Mono.just(ResponseEntity
                .status(code.getHttpStatus())
                .body(ErrorResponse.of(code, message, traceId(exchange))));
    }
    private String traceId(ServerWebExchange exchange) {
        return exchange.getRequest().getHeaders().getFirst(TRACE_ID_HEADER);
    }

    @ExceptionHandler(BusinessException.class)
    public Mono<ResponseEntity<ErrorResponse>> handleBusiness(BusinessException e, ServerWebExchange exchange) {
        log.warn("Business error [{}]: {}", e.getErrorCode(), e.getMessage());
        return build(e.getErrorCode(), e.getMessage(), exchange);
    }

    @ExceptionHandler(WebExchangeBindException.class)
    public Mono<ResponseEntity<ErrorResponse>> handleBodyValidation(WebExchangeBindException e, ServerWebExchange exchange) {
        String message = e.getFieldErrors().stream()
                .map(error -> error.getField() + ": " + error.getDefaultMessage())
                .collect(Collectors.joining("; "));
        return build(ErrorCode.VALIDATION_ERROR, message, exchange);
    }

    @ExceptionHandler(HandlerMethodValidationException.class)
    public Mono<ResponseEntity<ErrorResponse>> handleParamValidation(HandlerMethodValidationException ex, ServerWebExchange exchange) {
        String message = ex.getParameterValidationResults().stream()
                .flatMap(result -> result.getResolvableErrors().stream()
                        .map(error -> result.getMethodParameter().getParameterName() + ": " + error.getDefaultMessage()))
                .collect(Collectors.joining("; "));
        return build(ErrorCode.VALIDATION_ERROR, message, exchange);
    }

    @ExceptionHandler(ServerWebInputException.class)
    public Mono<ResponseEntity<ErrorResponse>> handleBadInput(ServerWebInputException e, ServerWebExchange exchange) {
        return build(ErrorCode.VALIDATION_ERROR, "Request inválido: " + e.getReason(), exchange);
    }

    @ExceptionHandler(Exception.class)
    public Mono<ResponseEntity<ErrorResponse>> handleUnexpected(Exception e, ServerWebExchange exchange) {
        log.error("Unexpected error", e);
        return build(ErrorCode.INTERNAL_ERROR, "Error interno del servidor", exchange);
    }
}
