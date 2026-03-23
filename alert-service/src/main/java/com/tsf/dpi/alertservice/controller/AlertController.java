package com.tsf.dpi.alertservice.controller;

import com.tsf.dpi.alertservice.dto.AlertResponse;
import com.tsf.dpi.alertservice.service.AlertService;
import com.tsf.dpi.common.enums.Severity;
import com.tsf.dpi.common.enums.ThreatType;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.List;

@Slf4j
@RestController
@RequestMapping("/api/alerts")
@RequiredArgsConstructor
public class AlertController {

    private final AlertService alertService;

    @GetMapping
    public ResponseEntity<List<AlertResponse>> getAlerts(
            @RequestParam(required = false) Severity severity,
            @RequestParam(required = false) ThreatType threatType,
            @RequestParam(required = false) String sourceIp,
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime from,
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime to) {

        if (severity != null) {
            return ResponseEntity.ok(alertService.getAlertsBySeverity(severity));
        }
        if (threatType != null) {
            return ResponseEntity.ok(alertService.getAlertsByThreatType(threatType));
        }
        if (sourceIp != null) {
            return ResponseEntity.ok(alertService.getAlertsBySourceIp(sourceIp));
        }
        if (from != null && to != null) {
            return ResponseEntity.ok(alertService.getAlertsByDateRange(from, to));
        }
        return ResponseEntity.ok(alertService.getAllAlerts());
    }

    @GetMapping("/{id}")
    public ResponseEntity<AlertResponse> getAlertById(@PathVariable Long id) {
        return ResponseEntity.ok(alertService.getAlertById(id));
    }
}