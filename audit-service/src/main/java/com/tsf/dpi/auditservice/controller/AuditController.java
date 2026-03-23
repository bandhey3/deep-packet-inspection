package com.tsf.dpi.auditservice.controller;

import com.tsf.dpi.auditservice.dto.AuditLogResponse;
import com.tsf.dpi.auditservice.service.AuditService;
import com.tsf.dpi.common.enums.ActionType;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.List;

@Slf4j
@RestController
@RequestMapping("/api/audit")
@RequiredArgsConstructor
public class AuditController {

    private final AuditService auditService;

    /**
     * GET /api/audit
     * Supports optional filters — only one filter applied at a time.
     * Extend with Specification/Criteria API if multi-filter queries needed later.
     */
    @GetMapping
    public ResponseEntity<List<AuditLogResponse>> getAuditLogs(
            @RequestParam(required = false) String entityType,
            @RequestParam(required = false) String entityId,
            @RequestParam(required = false) ActionType action,
            @RequestParam(required = false) String sourceService,
            @RequestParam(required = false) String ip,
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime from,
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime to) {

        if (entityType != null)    return ResponseEntity.ok(auditService.getByEntityType(entityType));
        if (entityId != null)      return ResponseEntity.ok(auditService.getByEntityId(entityId));
        if (action != null)        return ResponseEntity.ok(auditService.getByAction(action));
        if (sourceService != null) return ResponseEntity.ok(auditService.getBySourceService(sourceService));
        if (ip != null)            return ResponseEntity.ok(auditService.searchByIp(ip));
        if (from != null && to != null) return ResponseEntity.ok(auditService.getByDateRange(from, to));

        return ResponseEntity.ok(auditService.getAll());
    }

    @GetMapping("/{id}")
    public ResponseEntity<AuditLogResponse> getById(@PathVariable Long id) {
        return ResponseEntity.ok(auditService.getById(id));
    }
}