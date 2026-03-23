package com.tsf.dpi.alertservice.service;

import com.tsf.dpi.alertservice.entity.Alert;
import com.tsf.dpi.alertservice.notification.EmailNotificationService;
import com.tsf.dpi.alertservice.repository.AlertRepository;
import com.tsf.dpi.common.dto.AlertEvent;
import com.tsf.dpi.common.enums.Severity;
import com.tsf.dpi.common.enums.ThreatType;
import com.tsf.dpi.common.exception.ResourceNotFoundException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AlertServiceTest {

    @Mock AlertRepository alertRepository;
    @Mock EmailNotificationService emailNotificationService;
    @InjectMocks AlertService alertService;

    // ── processAlert ─────────────────────────────────────────────────────────

    @Test
    void processAlert_savesAndSendsEmail_forHighSeverity() {
        UUID alertId = UUID.randomUUID();
        when(alertRepository.existsByAlertId(alertId)).thenReturn(false);

        Alert saved = Alert.builder()
                .id(1L).alertId(alertId)
                .sourceIp("1.2.3.4")
                .threatType(ThreatType.SQL_INJECTION)
                .severity(Severity.HIGH)
                .detectedAt(LocalDateTime.now())
                .notified(false)
                .build();
        when(alertRepository.save(any())).thenReturn(saved);

        alertService.processAlert(buildEvent(alertId, Severity.HIGH));

        verify(alertRepository, times(2)).save(any()); // once to save, once to set notified
        verify(emailNotificationService).sendAlert(any(Alert.class));
    }

    @Test
    void processAlert_savesAndSendsEmail_forCriticalSeverity() {
        UUID alertId = UUID.randomUUID();
        when(alertRepository.existsByAlertId(alertId)).thenReturn(false);

        Alert saved = Alert.builder()
                .id(1L).alertId(alertId)
                .sourceIp("5.5.5.5")
                .threatType(ThreatType.DDOS)
                .severity(Severity.CRITICAL)
                .detectedAt(LocalDateTime.now())
                .notified(false)
                .build();
        when(alertRepository.save(any())).thenReturn(saved);

        alertService.processAlert(buildEvent(alertId, Severity.CRITICAL));

        verify(emailNotificationService).sendAlert(any());
    }

    @Test
    void processAlert_savesButDoesNotEmail_forLowSeverity() {
        UUID alertId = UUID.randomUUID();
        when(alertRepository.existsByAlertId(alertId)).thenReturn(false);

        Alert saved = Alert.builder()
                .id(1L).alertId(alertId)
                .sourceIp("2.2.2.2")
                .threatType(ThreatType.ANOMALY)
                .severity(Severity.LOW)
                .detectedAt(LocalDateTime.now())
                .notified(false)
                .build();
        when(alertRepository.save(any())).thenReturn(saved);

        alertService.processAlert(buildEvent(alertId, Severity.LOW));

        verify(alertRepository, times(1)).save(any()); // only initial save
        verify(emailNotificationService, never()).sendAlert(any());
    }

    @Test
    void processAlert_skips_whenAlertIdAlreadyExists() {
        UUID alertId = UUID.randomUUID();
        when(alertRepository.existsByAlertId(alertId)).thenReturn(true);

        alertService.processAlert(buildEvent(alertId, Severity.HIGH));

        verify(alertRepository, never()).save(any());
        verify(emailNotificationService, never()).sendAlert(any());
    }

    @Test
    void getAlertById_throwsNotFound_whenAlertDoesNotExist() {
        when(alertRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> alertService.getAlertById(99L))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("Alert");
    }

    // ── helpers ───────────────────────────────────────────────────────────────

    private AlertEvent buildEvent(UUID alertId, Severity severity) {
        return AlertEvent.builder()
                .alertId(alertId)
                .sourceIp("1.2.3.4")
                .destinationIp("10.0.0.1")
                .threatType(ThreatType.SQL_INJECTION)
                .severity(severity)
                .description("Test alert")
                .detectedAt(LocalDateTime.now())
                .build();
    }
}