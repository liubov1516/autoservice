package com.example.autoservice.web;

import com.example.autoservice.integration.error.NotificationCircuitOpenException;
import com.example.autoservice.integration.error.NotificationNotFoundException;
import com.example.autoservice.integration.error.NotificationServiceUnavailableException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

// Єдине місце, де наші винятки стають HTTP-відповідями: 404 і 503.
// Контролери й сервіси ніколи не бачать FeignException / RestClientException / StatusRuntimeException
// та типів Resilience4j.
@RestControllerAdvice
public class NotificationExceptionHandler {

    @ExceptionHandler(NotificationNotFoundException.class)
    public ResponseEntity<ProblemDetail> handleNotFound(NotificationNotFoundException e) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND)
                .body(ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, e.getMessage()));
    }

    @ExceptionHandler(NotificationServiceUnavailableException.class)
    public ResponseEntity<ProblemDetail> handleUnavailable(NotificationServiceUnavailableException e) {
        return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE)
                .body(ProblemDetail.forStatusAndDetail(HttpStatus.SERVICE_UNAVAILABLE, e.getMessage()));
    }

    // Лаба №10: вимикач розімкнений - 503 із поясненням причини
    @ExceptionHandler(NotificationCircuitOpenException.class)
    public ResponseEntity<ProblemDetail> handleCircuitOpen(NotificationCircuitOpenException e) {
        return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE)
                .body(ProblemDetail.forStatusAndDetail(HttpStatus.SERVICE_UNAVAILABLE, e.getMessage()));
    }
}
