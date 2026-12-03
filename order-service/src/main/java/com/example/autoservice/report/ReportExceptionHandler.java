package com.example.autoservice.report;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.MediaType;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.server.ResponseStatusException;

// Помилки звітів завжди повертаються як JSON (problem+json), навіть якщо клієнт просив application/pdf:
// файл віддається лише при успіху, при збої - зрозуміла помилка.
@RestControllerAdvice(assignableTypes = {OrderDocumentController.class, AdminReportController.class})
public class ReportExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(ReportExceptionHandler.class);

    @ExceptionHandler(ReportGenerationException.class)
    public ResponseEntity<ProblemDetail> generationFailed(ReportGenerationException e) {
        log.error("Не вдалося сформувати документ", e);
        return problem(HttpStatus.INTERNAL_SERVER_ERROR, "Не вдалося сформувати документ. Спробуйте пізніше.");
    }

    @ExceptionHandler(ReportTooLargeException.class)
    public ResponseEntity<ProblemDetail> tooLarge(ReportTooLargeException e) {
        return problem(HttpStatus.UNPROCESSABLE_ENTITY, e.getMessage());
    }

    @ExceptionHandler(ResponseStatusException.class)
    public ResponseEntity<ProblemDetail> status(ResponseStatusException e) {
        return problem(e.getStatusCode(), e.getReason());
    }

    private static ResponseEntity<ProblemDetail> problem(HttpStatusCode status, String detail) {
        return ResponseEntity.status(status)
                .contentType(MediaType.APPLICATION_PROBLEM_JSON)
                .body(ProblemDetail.forStatusAndDetail(status, detail));
    }
}
