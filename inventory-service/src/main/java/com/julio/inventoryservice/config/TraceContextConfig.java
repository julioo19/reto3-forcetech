package com.julio.inventoryservice.config;

import io.micrometer.context.ContextRegistry;
import jakarta.annotation.PostConstruct;
import org.slf4j.MDC;
import org.springframework.context.annotation.Configuration;
import reactor.core.publisher.Hooks;

@Configuration
public class TraceContextConfig {
    public static final String TRACE_ID = "traceId";

    @PostConstruct
    void registerMdcAccessor() {
        Hooks.enableAutomaticContextPropagation();
        ContextRegistry.getInstance().registerThreadLocalAccessor(
                TRACE_ID,
                () -> MDC.get(TRACE_ID),
                value -> MDC.put(TRACE_ID, value),
                () -> MDC.remove(TRACE_ID));
    }
}
