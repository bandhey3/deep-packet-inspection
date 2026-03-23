package com.tsf.dpi.notificationservice.service;

import com.tsf.dpi.common.dto.AlertEvent;
import com.tsf.dpi.notificationservice.entity.NotificationLog;
import com.tsf.dpi.notificationservice.entity.NotificationStatus;
import com.tsf.dpi.notificationservice.repository.NotificationRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.reactive.function.client.WebClient;

import java.time.LocalDateTime;
import java.util.List;



@Service
@RequiredArgsConstructor
@Slf4j
public class SmsNotificationService {

    private final NotificationRepository notificationRepository;
    private final WebClient.Builder webClientBuilder;

    @Value("${notification.sms.api-key:}")
    private String apiKey;

    @Value("${notification.sms.recipient:}")
    private String recipientPhone;

    // Base URL only (important)
    @Value("${notification.sms.api-url:https://www.fast2sms.com}")
    private String baseUrl;

    @Async
    public void notify(AlertEvent event) {
        if (apiKey == null || apiKey.isBlank()) {
            log.warn("Fast2SMS API key not configured — skipping SMS for alertId: {}",
                    event.getAlertId());
            return;
        }

        String message = buildSmsMessage(event);
        NotificationStatus status = NotificationStatus.FAILED;
        String errorMessage = null;

        try {
            WebClient client = webClientBuilder.baseUrl(baseUrl).build();

            String response = client.get()
                    .uri(uriBuilder -> uriBuilder
                            .path("/dev/bulkV2")
                            .queryParam("authorization", apiKey)
                            .queryParam("route", "q")
                            .queryParam("numbers", recipientPhone)
                            .queryParam("message", message)
                            .queryParam("flash", "0")
                            .build())
                    .retrieve()
                    .bodyToMono(String.class)
                    .block();

            if (response != null && response.contains("\"return\":true")) {
                status = NotificationStatus.SUCCESS;
                log.info("SMS sent via Fast2SMS — alertId: {}, to: {}, severity: {}",
                        event.getAlertId(), recipientPhone, event.getSeverity());
            } else {
                errorMessage = "Fast2SMS returned: " + response;
                log.warn("SMS failed — alertId: {}, response: {}",
                        event.getAlertId(), response);
            }

        } catch (Exception e) {
            errorMessage = e.getMessage();
            log.error("SMS send failed — alertId: {}: {}", event.getAlertId(), e.getMessage());
        }

        notificationRepository.save(NotificationLog.builder()
                .alertId(event.getAlertId())
                .channel("SMS")
                .recipient(recipientPhone)
                .subject("DPI Alert: " + event.getThreatType())
                .message(message)
                .status(status)
                .errorMessage(errorMessage)
                .sourceIp(event.getSourceIp())
                .threatType(event.getThreatType())
                .severity(event.getSeverity())
                .sentAt(status == NotificationStatus.SUCCESS ? LocalDateTime.now() : null)
                .build());
    }

    @Transactional(readOnly = true)
    public List<NotificationLog> getFailedSms() {
        return notificationRepository
                .findByStatusAndChannelOrderByCreatedAtAsc(NotificationStatus.FAILED, "SMS");
    }

    @Transactional(readOnly = true)
    public List<NotificationLog> getSentSms() {
        return notificationRepository
                .findByStatusAndChannelOrderByCreatedAtAsc(NotificationStatus.SUCCESS, "SMS");
    }

    private String buildSmsMessage(AlertEvent event) {
        return String.format("DPI ALERT [%s] %s detected from %s. ID: %s",
                event.getSeverity(),
                event.getThreatType(),
                event.getSourceIp(),
                event.getAlertId().toString().substring(0, 8));
    }
}