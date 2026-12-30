package com.julio.apigateway.filter;

import org.junit.jupiter.api.Test;
import org.springframework.mock.http.server.reactive.MockServerHttpRequest;
import org.springframework.mock.web.server.MockServerWebExchange;
import org.springframework.web.server.ServerWebExchange;
import org.springframework.web.server.WebFilterChain;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

import java.util.UUID;
import java.util.concurrent.atomic.AtomicReference;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
class TraceIdFilterTest {
    private static final String HEADER = "X-Trace-Id";
    private final TraceIdFilter filter = new TraceIdFilter();

    private ServerWebExchange run(MockServerWebExchange exchange) {
        AtomicReference<ServerWebExchange> forwarded = new AtomicReference<>();
        WebFilterChain chain = ex -> {
            forwarded.set(ex);
            return Mono.empty();
        };

        StepVerifier.create(filter.filter(exchange, chain))
                .verifyComplete();

        return forwarded.get();
    }

    @Test
    void validIncomingTraceIdIsKept() {
        MockServerWebExchange exchange = MockServerWebExchange.from(
                MockServerHttpRequest.get("/api/v1/orders").header(HEADER, "demo-123"));

        ServerWebExchange forwarded = run(exchange);

        assertThat(forwarded.getRequest().getHeaders().getFirst(HEADER)).isEqualTo("demo-123");
        assertThat(exchange.getResponse().getHeaders().getFirst(HEADER)).isEqualTo("demo-123");
    }

    @Test
    void missingTraceIdGeneratesUuid() {
        MockServerWebExchange exchange = MockServerWebExchange.from(
                MockServerHttpRequest.get("/api/v1/orders"));

        ServerWebExchange forwarded = run(exchange);
        String traceId = forwarded.getRequest().getHeaders().getFirst(HEADER);

        assertThatCode(() -> UUID.fromString(traceId)).doesNotThrowAnyException();
        assertThat(exchange.getResponse().getHeaders().getFirst(HEADER)).isEqualTo(traceId);
    }

    @Test
    void invalidTraceIdIsReplaced() {
        MockServerWebExchange exchange = MockServerWebExchange.from(
                MockServerHttpRequest.get("/api/v1/orders").header(HEADER, "<script>alert(1)</script>"));

        ServerWebExchange forwarded = run(exchange);
        String traceId = forwarded.getRequest().getHeaders().getFirst(HEADER);

        assertThat(traceId).isNotEqualTo("<script>alert(1)</script>");
        assertThatCode(() -> UUID.fromString(traceId)).doesNotThrowAnyException();
    }
}
