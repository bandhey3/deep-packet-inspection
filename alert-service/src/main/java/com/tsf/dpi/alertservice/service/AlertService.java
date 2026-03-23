package com.tsf.dpi.alertservice.service;

import com.tsf.dpi.alertservice.dto.AlertResponse;
import com.tsf.dpi.alertservice.entity.Alert;
import com.tsf.dpi.alertservice.notification.EmailNotificationService;
import com.tsf.dpi.alertservice.repository.AlertRepository;
import com.tsf.dpi.common.dto.AlertEvent;
import com.tsf.dpi.common.enums.Severity;
import com.tsf.dpi.common.enums.ThreatType;
import com.tsf.dpi.common.exception.ResourceNotFoundException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class AlertService {

    private final AlertRepository alertRepository;
    private final EmailNotificationService emailNotificationService;

    // ── Called by Kafka consumer ──────────────────────────────────────────────

    @Transactional
    public void processAlert(AlertEvent event) {
        // idempotency — skip if already processed
        if (alertRepository.existsByAlertId(event.getAlertId())) {
            log.debug("Duplicate alertId {} — skipping", event.getAlertId());
            return;
        }

        Alert alert = Alert.builder()
                .alertId(event.getAlertId())
                .sourceIp(event.getSourceIp())
                .destinationIp(event.getDestinationIp())
                .threatType(event.getThreatType())
                .severity(event.getSeverity())
                .description(event.getDescription())
                .detectedAt(event.getDetectedAt())
                .build();

        Alert saved = alertRepository.save(alert);
        log.info("Alert saved — id: {}, type: {}, severity: {}, src: {}",
                saved.getAlertId(), saved.getThreatType(),
                saved.getSeverity(), saved.getSourceIp());

        // fire email for HIGH and CRITICAL immediately
        if (shouldNotify(saved)) {
            emailNotificationService.sendAlert(saved);
            saved.setNotified(true);
            alertRepository.save(saved);
        }
    }

    // ── REST queries ──────────────────────────────────────────────────────────

    @Transactional(readOnly = true)
    public List<AlertResponse> getAllAlerts() {
        return alertRepository.findAll()
                .stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public AlertResponse getAlertById(Long id) {
        return toResponse(findById(id));
    }

    @Transactional(readOnly = true)
    public List<AlertResponse> getAlertsBySeverity(Severity severity) {
        return alertRepository.findBySeverityOrderByDetectedAtDesc(severity)
                .stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<AlertResponse> getAlertsByThreatType(ThreatType threatType) {
        return alertRepository.findByThreatTypeOrderByDetectedAtDesc(threatType)
                .stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<AlertResponse> getAlertsBySourceIp(String sourceIp) {
        return alertRepository.findBySourceIpOrderByDetectedAtDesc(sourceIp)
                .stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<AlertResponse> getAlertsByDateRange(LocalDateTime from, LocalDateTime to) {
        return alertRepository.findByDetectedAtBetweenOrderByDetectedAtDesc(from, to)
                .stream()
                .map(this::toResponse)
                .toList();
    }

    // ── Helpers ───────────────────────────────────────────────────────────────

    private boolean shouldNotify(Alert alert) {
        return alert.getSeverity() == Severity.HIGH
                || alert.getSeverity() == Severity.CRITICAL;
    }

    private Alert findById(Long id) {
        return alertRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Alert", "id", id));
    }

    private AlertResponse toResponse(Alert alert) {
        return AlertResponse.builder()
                .id(alert.getId())
                .alertId(alert.getAlertId())
                .sourceIp(alert.getSourceIp())
                .destinationIp(alert.getDestinationIp())
                .threatType(alert.getThreatType())
                .severity(alert.getSeverity())
                .description(alert.getDescription())
                .detectedAt(alert.getDetectedAt())
                .createdAt(alert.getCreatedAt())
                .notified(alert.isNotified())
                .build();
    }
}