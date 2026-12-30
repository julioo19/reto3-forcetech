package com.julio.apigateway.filter;

import com.julio.apigateway.config.TraceContextConfig;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import org.springframework.web.server.WebFilter;
import org.springframework.web.server.WebFilterChain;
import reactor.core.publisher.Mono;
import reactor.util.context.Context;

import java.util.UUID;
import java.util.regex.Pattern;

@Component
@Order(Ordered.HIGHEST_PRECEDENCE)
public class TraceIdFilter implements WebFilter {

    public static final String TRACE_ID_HEADER = "X-Trace-Id";
    public static final String TRACE_ID_ATTRIBUTE = "traceId";
    private static final Pattern VALID_TRACE_ID = Pattern.compile("^[A-Za-z0-9-]{1,64}$");

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, WebFilterChain chain) {
        String incoming = exchange.getRequest().getHeaders().getFirst(TRACE_ID_HEADER);
        String traceId = (incoming != null && VALID_TRACE_ID.matcher(incoming).matches())
                ? incoming
                : UUID.randomUUID().toString();

        ServerWebExchange mutated = exchange.mutate()
                .request(request -> request.headers(headers -> headers.set(TRACE_ID_HEADER, traceId)))
                .build();
        mutated.getAttributes().put(TRACE_ID_ATTRIBUTE, traceId);
        mutated.getResponse().getHeaders().set(TRACE_ID_HEADER, traceId);

        return chain.filter(mutated)
                .contextWrite(Context.of(TraceContextConfig.TRACE_ID, traceId));
    }
}
