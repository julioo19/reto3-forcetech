package com.julio.inventoryservice.aspect;

import lombok.extern.slf4j.Slf4j;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

@Aspect
@Component
@Slf4j
public class ServiceLoggingAspect {
    @Around("execution(* com.julio.inventoryservice.service..*(..))")
    public Object logExecution(ProceedingJoinPoint joinPoint) throws Throwable {
        String method = joinPoint.getSignature().getDeclaringType().getSimpleName()
                + "." + joinPoint.getSignature().getName();

        var result = joinPoint.proceed();

        if (result instanceof Mono<?> mono) {
            return Mono.defer(() -> {
                long start = System.nanoTime();
                return mono
                        .doOnSuccess(v -> log.info("{} OK en {} ms", method, elapsed(start)))
                        .doOnError(ex -> log.warn("{} falló en {} ms: {}", method, elapsed(start), ex.getMessage()));
            });
        }
        if (result instanceof Flux<?> flux) {
            return Flux.defer(() -> {
                long start = System.nanoTime();
                return flux
                        .doOnComplete(() -> log.info("{} OK en {} ms", method, elapsed(start)))
                        .doOnError(ex -> log.warn("{} falló en {} ms: {}", method, elapsed(start), ex.getMessage()));
            });
        }
        return result;
    }

    private long elapsed(long start) {
        return (System.nanoTime() - start) / 1_000_000;
    }
}
