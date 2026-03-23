package com.tsf.dpi.notificationservice.controller;

import com.tsf.dpi.notificationservice.dto.NotificationLogResponse;
import com.tsf.dpi.notificationservice.service.NotificationService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@Slf4j
@RestController
@RequestMapping("/api/notifications")
@RequiredArgsConstructor
public class NotificationController {

    private final NotificationService notificationService;

    @GetMapping
    public ResponseEntity<List<NotificationLogResponse>> getAll(
            @RequestParam(required = false) String channel,
            @RequestParam(required = false) String status) {   // String not enum

        if (channel != null) {
            return ResponseEntity.ok(notificationService.getByChannel(channel));
        }
        if (status != null) {
            return ResponseEntity.ok(notificationService.getByStatus(status));
        }
        return ResponseEntity.ok(notificationService.getAll());
    }

    @GetMapping("/alert/{alertId}")
    public ResponseEntity<List<NotificationLogResponse>> getByAlertId(
            @PathVariable UUID alertId) {
        return ResponseEntity.ok(notificationService.getByAlertId(alertId));
    }
}