package com.tsf.dpi.notificationservice.service;

import com.tsf.dpi.common.dto.AlertEvent;
import com.tsf.dpi.common.enums.Severity;
import com.tsf.dpi.common.enums.ThreatType;
import com.tsf.dpi.notificationservice.entity.NotificationLog;
import com.tsf.dpi.notificationservice.entity.NotificationStatus;
import com.tsf.dpi.notificationservice.repository.NotificationRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class NotificationServiceTest {

    @Mock EmailNotificationService emailNotificationService;
    @Mock SmsNotificationService   smsNotificationService;
    @Mock NotificationRepository   notificationRepository;

    @InjectMocks NotificationService notificationService;

    // ── process() routing tests ───────────────────────────────────────────────

    @Test
    void process_sendsBothEmailAndSms_forCritical() {
        notificationService.process(event(Severity.CRITICAL));

        verify(emailNotificationService).notify(any());
        verify(smsNotificationService).notify(any());
    }

    @Test
    void process_sendsEmailOnly_forHigh() {
        notificationService.process(event(Severity.HIGH));

        verify(emailNotificationService).notify(any());
        verify(smsNotificationService, never()).notify(any());
    }

    @Test
    void process_sendsEmailOnly_forMedium() {
        notificationService.process(event(Severity.MEDIUM));

        verify(emailNotificationService).notify(any());
        verify(smsNotificationService, never()).notify(any());
    }

    @Test
    void process_sendsNothing_forLow() {
        notificationService.process(event(Severity.LOW));

        verify(emailNotificationService, never()).notify(any());
        verify(smsNotificationService, never()).notify(any());
    }

    @Test
    void process_passesCorrectEvent_toEmailService() {
        AlertEvent event = event(Severity.HIGH);

        notificationService.process(event);

        verify(emailNotificationService).notify(event);
    }

    @Test
    void process_passesCorrectEvent_toBothServicesForCritical() {
        AlertEvent event = event(Severity.CRITICAL);

        notificationService.process(event);

        verify(emailNotificationService).notify(event);
        verify(smsNotificationService).notify(event);
    }

    // ── getAll() tests ────────────────────────────────────────────────────────

    @Test
    void getAll_returnsAllLogs_mappedToResponse() {
        when(notificationRepository.findAll()).thenReturn(List.of(
                log(UUID.randomUUID(), "EMAIL", NotificationStatus.SUCCESS),
                log(UUID.randomUUID(), "SMS",   NotificationStatus.FAILED)
        ));

        var result = notificationService.getAll();

        assertThat(result).hasSize(2);
        assertThat(result.get(0).getChannel()).isEqualTo("EMAIL");
        assertThat(result.get(0).getStatus()).isEqualTo("SUCCESS");
        assertThat(result.get(1).getChannel()).isEqualTo("SMS");
        assertThat(result.get(1).getStatus()).isEqualTo("FAILED");
    }

    @Test
    void getAll_returnsEmptyList_whenNoLogs() {
        when(notificationRepository.findAll()).thenReturn(List.of());

        var result = notificationService.getAll();

        assertThat(result).isEmpty();
    }

    // ── getByChannel() tests ──────────────────────────────────────────────────

    @Test
    void getByChannel_returnsOnlyEmailLogs() {
        UUID alertId = UUID.randomUUID();
        when(notificationRepository.findByChannel("EMAIL"))
                .thenReturn(List.of(log(alertId, "EMAIL", NotificationStatus.SUCCESS)));

        var result = notificationService.getByChannel("email");  // lowercase → toUpperCase

        assertThat(result).hasSize(1);
        assertThat(result.get(0).getChannel()).isEqualTo("EMAIL");
    }

    @Test
    void getByChannel_returnsOnlySmslogs() {
        UUID alertId = UUID.randomUUID();
        when(notificationRepository.findByChannel("SMS"))
                .thenReturn(List.of(log(alertId, "SMS", NotificationStatus.FAILED)));

        var result = notificationService.getByChannel("SMS");

        assertThat(result).hasSize(1);
        assertThat(result.get(0).getChannel()).isEqualTo("SMS");
        assertThat(result.get(0).getStatus()).isEqualTo("FAILED");
    }

    // ── getByStatus() tests ───────────────────────────────────────────────────

    @Test
    void getByStatus_returnsSuccessLogs() {
        when(notificationRepository.findByStatus(NotificationStatus.SUCCESS))
                .thenReturn(List.of(
                        log(UUID.randomUUID(), "EMAIL", NotificationStatus.SUCCESS),
                        log(UUID.randomUUID(), "SMS",   NotificationStatus.SUCCESS)
                ));

        var result = notificationService.getByStatus("SUCCESS");

        assertThat(result).hasSize(2);
        assertThat(result).allMatch(r -> "SUCCESS".equals(r.getStatus()));
    }

    @Test
    void getByStatus_returnsFailedLogs() {
        when(notificationRepository.findByStatus(NotificationStatus.FAILED))
                .thenReturn(List.of(log(UUID.randomUUID(), "SMS", NotificationStatus.FAILED)));

        var result = notificationService.getByStatus("failed");  // lowercase → valueOf

        assertThat(result).hasSize(1);
        assertThat(result.get(0).getStatus()).isEqualTo("FAILED");
    }

    // ── getByAlertId() tests ──────────────────────────────────────────────────

    @Test
    void getByAlertId_returnsLogsForGivenAlert() {
        UUID alertId = UUID.randomUUID();
        when(notificationRepository.findByAlertId(alertId))
                .thenReturn(List.of(
                        log(alertId, "EMAIL", NotificationStatus.SUCCESS),
                        log(alertId, "SMS",   NotificationStatus.SUCCESS)
                ));

        var result = notificationService.getByAlertId(alertId);

        assertThat(result).hasSize(2);
        assertThat(result).allMatch(r -> alertId.equals(r.getAlertId()));
    }

    @Test
    void getByAlertId_returnsEmpty_whenNoLogsForAlert() {
        UUID alertId = UUID.randomUUID();
        when(notificationRepository.findByAlertId(alertId)).thenReturn(List.of());

        var result = notificationService.getByAlertId(alertId);

        assertThat(result).isEmpty();
    }

    // ── helpers ───────────────────────────────────────────────────────────────

    private AlertEvent event(Severity severity) {
        return AlertEvent.builder()
                .alertId(UUID.randomUUID())
                .sourceIp("1.2.3.4")
                .destinationIp("10.0.0.1")
                .threatType(ThreatType.SQL_INJECTION)
                .severity(severity)
                .description("Test alert")
                .detectedAt(LocalDateTime.now())
                .build();
    }

    private NotificationLog log(UUID alertId, String channel, NotificationStatus status) {
        return NotificationLog.builder()
                .id(1L)
                .alertId(alertId)
                .channel(channel)
                .recipient("test@company.com")
                .subject("DPI Alert")
                .message("Test message")
                .status(status)
                .sourceIp("1.2.3.4")
                .threatType(ThreatType.SQL_INJECTION)
                .severity(Severity.HIGH)
                .createdAt(LocalDateTime.now())
                .build();
    }
}