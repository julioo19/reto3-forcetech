package com.julio.orderservice.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.core.context.ReactiveSecurityContextHolder;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.web.reactive.function.client.ClientRequest;
import org.springframework.web.reactive.function.client.ExchangeFilterFunction;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Mono;

@Configuration
public class WebClientConfig {
    private static final String TRACE_HEADER = "X-Trace-Id";
    @Bean
    public WebClient inventoryWebClient(WebClient.Builder builder,
                                        @Value("${inventory.base-url}") String baseUrl) {
        return builder
                .baseUrl(baseUrl)
                .filter(bearerTokenRelay())
                .filter(traceIdRelay())
                .build();
    }

    private ExchangeFilterFunction bearerTokenRelay() {
        return (request, next) -> ReactiveSecurityContextHolder.getContext()
                .mapNotNull(SecurityContext::getAuthentication)
                .filter(JwtAuthenticationToken.class::isInstance)
                .cast(JwtAuthenticationToken.class)
                .map(auth -> auth.getToken().getTokenValue())
                .map(token -> ClientRequest.from(request)
                        .headers(headers -> headers.setBearerAuth(token))

                        .build())
                .defaultIfEmpty(request)
                .flatMap(next::exchange);
    }

    private ExchangeFilterFunction traceIdRelay() {
        return (request, next) -> Mono.deferContextual(ctx -> {
            ClientRequest withTrace = ctx.getOrEmpty(TraceContextConfig.TRACE_ID)
                    .map(id -> ClientRequest.from(request)
                            .header(TRACE_HEADER, id.toString())
                            .build())
                    .orElse(request);
            return next.exchange(withTrace);
        });
    }
}
