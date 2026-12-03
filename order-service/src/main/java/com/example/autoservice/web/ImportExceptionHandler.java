package com.example.autoservice.web;

import com.example.autoservice.batch.ImportConflictException;
import com.example.autoservice.batch.ImportExecutionNotFoundException;
import com.example.autoservice.batch.ImportFileNotFoundException;
import com.example.autoservice.batch.InvalidImportFileException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

// Помилки запуску імпорту -> HTTP: 409 (повтор), 400 (небезпечне ім'я файлу), 404 (немає файлу / виконання).
@RestControllerAdvice
public class ImportExceptionHandler {

    @ExceptionHandler(ImportConflictException.class)
    public ResponseEntity<ProblemDetail> conflict(ImportConflictException e) {
        return problem(HttpStatus.CONFLICT, e.getMessage());
    }

    @ExceptionHandler(InvalidImportFileException.class)
    public ResponseEntity<ProblemDetail> badFile(InvalidImportFileException e) {
        return problem(HttpStatus.BAD_REQUEST, e.getMessage());
    }

    @ExceptionHandler({ImportFileNotFoundException.class, ImportExecutionNotFoundException.class})
    public ResponseEntity<ProblemDetail> notFound(RuntimeException e) {
        return problem(HttpStatus.NOT_FOUND, e.getMessage());
    }

    private static ResponseEntity<ProblemDetail> problem(HttpStatus status, String detail) {
        return ResponseEntity.status(status).body(ProblemDetail.forStatusAndDetail(status, detail));
    }
}
