package com.example.autoservice.controller;

import com.example.autoservice.batch.ImportStatus;
import com.example.autoservice.batch.PartsImportService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.net.URI;

// Запуск CSV-імпорту через REST. Лише ADMIN (SecurityFilterChain: /api/admin/** + @PreAuthorize).
//   POST /api/admin/imports/parts?fileName=parts-sample.csv[&allowRerun=true]  -> 202 + id виконання
//   GET  /api/admin/imports/{executionId}                                       -> статус і лічильники
@RestController
@RequestMapping("/api/admin/imports")
@PreAuthorize("hasRole('ADMIN')")
public class ImportApiController {

    public record ImportStarted(long executionId, String statusUrl) {
    }

    private final PartsImportService importService;

    public ImportApiController(PartsImportService importService) {
        this.importService = importService;
    }

    @PostMapping("/parts")
    public ResponseEntity<ImportStarted> start(@RequestParam("fileName") String fileName,
                                               @RequestParam(name = "allowRerun", defaultValue = "false") boolean allowRerun) {
        long executionId = importService.start(fileName, allowRerun);
        String statusUrl = "/api/admin/imports/" + executionId;
        return ResponseEntity.accepted().location(URI.create(statusUrl)).body(new ImportStarted(executionId, statusUrl));
    }

    @GetMapping("/{executionId}")
    public ImportStatus status(@PathVariable("executionId") long executionId) {
        return importService.status(executionId);
    }
}
