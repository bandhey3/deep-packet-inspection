package com.tsf.dpi.notificationservice.service;

import com.tsf.dpi.common.dto.AlertEvent;
import com.tsf.dpi.notificationservice.entity.NotificationLog;
import com.tsf.dpi.notificationservice.entity.NotificationStatus;
import com.tsf.dpi.notificationservice.repository.NotificationRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import okhttp3.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

@Service
@RequiredArgsConstructor
@Slf4j
public class SmsNotificationService {

    private final NotificationRepository notificationRepository;

    @Value("${notification.sms.api-key:}")
    private String apiKey;

    @Value("${notification.sms.recipient:}")
    private String recipientPhone;

    private final OkHttpClient client = new OkHttpClient();

    @Async
    public void notify(AlertEvent event) {
        log.info("Triggering SMS notification for alertId: {}", event.getAlertId());

        if (apiKey == null || apiKey.isBlank() || recipientPhone == null || recipientPhone.isBlank()) {
            log.warn("Fast2SMS configuration missing — skipping SMS for alertId: {}", event.getAlertId());
            return;
        }

        String message = buildSmsMessage(event);
        NotificationStatus status = NotificationStatus.FAILED;
        String errorMessage = null;

        try {
            MediaType mediaType = MediaType.parse("application/json");

            // ✅ JSON request body
            String jsonBody = String.format(
                    "{\"route\":\"q\",\"message\":\"%s\",\"numbers\":\"%s\",\"flash\":\"1\",\"sms_details\":\"1\"}",
                    message,
                    recipientPhone
            );

            RequestBody body = RequestBody.create(mediaType, jsonBody);

            Request request = new Request.Builder()
                    .url("https://www.fast2sms.com/dev/bulkV2")
                    .post(body)
                    .addHeader("accept", "application/json")
                    .addHeader("authorization", apiKey)
                    .addHeader("content-type", "application/json")
                    .build();

            Response response = client.newCall(request).execute();

            String responseBody = response.body() != null ? response.body().string() : null;

            log.info("Fast2SMS API response for alertId {}: {}", event.getAlertId(), responseBody);

            if (response.isSuccessful() && responseBody != null && responseBody.contains("\"return\":true")) {
                status = NotificationStatus.SUCCESS;
                log.info("SMS successfully sent — alertId: {}, to: {}, severity: {}",
                        event.getAlertId(), recipientPhone, event.getSeverity());
            } else {
                errorMessage = responseBody;
                log.warn("SMS failed — alertId: {}, response: {}", event.getAlertId(), responseBody);
            }

        } catch (Exception e) {
            errorMessage = e.getMessage();
            log.error("SMS send failed — alertId: {}: {}", event.getAlertId(), e.getMessage());
        }

        // ✅ Save to DB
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

    private String buildSmsMessage(AlertEvent event) {

        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("HH:mm dd-MM");

        String time = event.getDetectedAt() != null
                ? event.getDetectedAt().format(formatter)
                : "NA";

        return String.format(
                "ALERT %s | %s | %s -> %s | %s",
                event.getSeverity(),          // CRITICAL
                event.getThreatType(),        // SQL_INJECTION
                event.getSourceIp(),          // SRC
                event.getDestinationIp(),     // DST
                time                          // formatted time
        );
    }
}