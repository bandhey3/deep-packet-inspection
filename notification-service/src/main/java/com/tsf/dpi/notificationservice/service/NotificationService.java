package com.tsf.dpi.notificationservice.service;

import com.tsf.dpi.common.dto.AlertEvent;
import com.tsf.dpi.notificationservice.dto.NotificationLogResponse;
import com.tsf.dpi.notificationservice.entity.NotificationLog;
import com.tsf.dpi.notificationservice.entity.NotificationStatus;
import com.tsf.dpi.notificationservice.repository.NotificationRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class NotificationService {

    private final EmailNotificationService emailNotificationService;
    private final SmsNotificationService   smsNotificationService;
    private final NotificationRepository   notificationRepository;

    public void process(AlertEvent event) {
        log.info("Processing notification — alertId: {}, severity: {}, type: {}",
                event.getAlertId(), event.getSeverity(), event.getThreatType());

        switch (event.getSeverity()) {
            case CRITICAL -> {
                smsNotificationService.notify(event);
                emailNotificationService.notify(event);
            }
            case HIGH, MEDIUM -> emailNotificationService.notify(event);
            case LOW -> log.debug("LOW severity — no notification for alertId: {}",
                    event.getAlertId());
        }
    }

    @Transactional(readOnly = true)
    public List<NotificationLogResponse> getAll() {
        return notificationRepository.findAll()
                .stream().map(this::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public List<NotificationLogResponse> getByAlertId(UUID alertId) {
        return notificationRepository.findByAlertId(alertId)
                .stream().map(this::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public List<NotificationLogResponse> getByChannel(String channel) {
        return notificationRepository.findByChannel(channel.toUpperCase())
                .stream().map(this::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public List<NotificationLogResponse> getByStatus(String status) {
        // FIX: convert String → enum — JPA matches entity field type (NotificationStatus), not String
        NotificationStatus enumStatus = NotificationStatus.valueOf(status.toUpperCase());
        return notificationRepository.findByStatus(enumStatus)
                .stream().map(this::toResponse).toList();
    }

    private NotificationLogResponse toResponse(NotificationLog log) {
        return NotificationLogResponse.builder()
                .id(log.getId())
                .alertId(log.getAlertId())
                .channel(log.getChannel())
                .recipient(log.getRecipient())
                .message(log.getMessage())
                .severity(log.getSeverity())
                .threatType(log.getThreatType())
                .sourceIp(log.getSourceIp())
                .status(log.getStatus())
                .errorMessage(log.getErrorMessage())
                .sentAt(log.getSentAt())
                .build();
    }
}