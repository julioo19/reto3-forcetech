package com.julio.orderservice.exception;

import java.time.Instant;

public record ErrorResponse (
    Instant timestamp,
    int status,
    String code,
    String message,
    String traceId
) {
    public static ErrorResponse of(ErrorCode errorCode, String message, String traceId) {
        return new ErrorResponse(
                Instant.now(),
                errorCode.getHttpStatus().value(),
                errorCode.name(),
                message,
                traceId
        );
    }
}
