package com.example.autoservice.controller;

import com.example.autoservice.audit.AuditHistoryService;
import com.example.autoservice.audit.RevisionView;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

// Лаба №11: історія змін - лише для ADMIN. Два рівні захисту: SecurityFilterChain (/api/admin/** -> ROLE_ADMIN)
// і @PreAuthorize на самому контролері.
// Приклад: GET /api/admin/history/orders/5 | /parts/12 | /mechanics/3
@RestController
@RequestMapping("/api/admin/history")
@PreAuthorize("hasRole('ADMIN')")
public class HistoryApiController {

    private final AuditHistoryService history;

    public HistoryApiController(AuditHistoryService history) {
        this.history = history;
    }

    @GetMapping("/{type}/{id}")
    public List<RevisionView> history(@PathVariable("type") String type, @PathVariable("id") Long id) {
        return history.history(type, id);
    }
}
