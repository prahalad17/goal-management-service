package com.lifetrack.gms.exception;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.slf4j.MDC;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import org.springframework.http.HttpStatus;

/** Stable, machine-readable error contract shared by MVC and Spring Security. */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class ApiErrorResponse {
    private boolean success;
    private String code;
    private String message;
    private Instant timestamp;
    private String requestId;
    private Map<String, List<String>> fieldErrors;
    private String type;
    private String title;
    private int status;
    private String detail;

    public static ApiErrorResponse of(String code, String message) {
        return of(code, message, HttpStatus.INTERNAL_SERVER_ERROR);
    }

    public static ApiErrorResponse of(String code, String message, HttpStatus status) {
        ApiErrorResponse body = new ApiErrorResponse(false, code, message, Instant.now(), MDC.get("requestId"), null,
                "about:blank", status.getReasonPhrase(), status.value(), message);
        return body;
    }

    public static ApiErrorResponse validation(Map<String, List<String>> fieldErrors) {
        ApiErrorResponse body = of("VALIDATION_FAILED", "Request validation failed", HttpStatus.BAD_REQUEST);
        body.fieldErrors = fieldErrors;
        return body;
    }
}
