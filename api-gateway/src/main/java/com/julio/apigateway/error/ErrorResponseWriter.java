package com.julio.apigateway.error;

import com.julio.apigateway.filter.TraceIdFilter;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.server.reactive.ServerHttpResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;
import tools.jackson.databind.json.JsonMapper;

import java.time.Instant;

@Component
@RequiredArgsConstructor
public class ErrorResponseWriter {
    private final JsonMapper jsonMapper;

    public Mono<Void> write(ServerWebExchange exchange, HttpStatus status, String code, String message) {
        String traceId = exchange.getAttribute(TraceIdFilter.TRACE_ID_ATTRIBUTE);
        ErrorResponse body = new ErrorResponse(Instant.now(), status.value(), code, message, traceId);

        ServerHttpResponse response = exchange.getResponse();
        response.setStatusCode(status);
        response.getHeaders().setContentType(MediaType.APPLICATION_JSON);
        byte[] bytes = jsonMapper.writeValueAsBytes(body);
        return response.writeWith(Mono.just(response.bufferFactory().wrap(bytes)));
    }
}
