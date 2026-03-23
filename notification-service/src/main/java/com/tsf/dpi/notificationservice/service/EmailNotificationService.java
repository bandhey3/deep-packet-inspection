package com.tsf.dpi.notificationservice.service;

import com.tsf.dpi.common.dto.AlertEvent;
import com.tsf.dpi.notificationservice.entity.NotificationLog;
import com.tsf.dpi.notificationservice.entity.NotificationStatus;
import com.tsf.dpi.notificationservice.repository.NotificationRepository;
import jakarta.mail.internet.MimeMessage;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;

@Slf4j
@Service
@RequiredArgsConstructor
public class EmailNotificationService {

    private final JavaMailSender mailSender;
    private final NotificationRepository notificationRepository;

    @Value("${notification.email.recipient}")
    private String recipient;

    @Value("${notification.email.from}")
    private String from;

    /**
     * Sends an alert email asynchronously — never blocks the Kafka consumer thread.
     * Logs every attempt (success or failure) to notification_logs table.
     */
    @Async
    public void notify(AlertEvent event) {
        String subject = buildSubject(event);
        String body    = buildBody(event);
        NotificationStatus status = NotificationStatus.FAILED;
        String errorMessage = null;

        try {
            MimeMessage message = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(message, true, "UTF-8");

            helper.setFrom(from);
            helper.setTo(recipient);
            helper.setSubject(subject);
            helper.setText(body, true);

            mailSender.send(message);
            status = NotificationStatus.SUCCESS;

            log.info("Email sent — alertId: {}, severity: {}, sourceIp: {}",
                    event.getAlertId(), event.getSeverity(), event.getSourceIp());

        } catch (Exception e) {
            errorMessage = e.getMessage();
            log.error("Email failed — alertId: {}: {}", event.getAlertId(), e.getMessage());
        }

        // persist log regardless of success/failure
        notificationRepository.save(NotificationLog.builder()
                .alertId(event.getAlertId())
                .channel("EMAIL")
                .recipient(recipient)
                .subject(subject)
                .message(body.substring(0, Math.min(body.length(), 2000)))
                .status(status)
                .errorMessage(errorMessage)
                .sourceIp(event.getSourceIp())
                .threatType(event.getThreatType())
                .severity(event.getSeverity())
                .sentAt(status == NotificationStatus.SUCCESS ? LocalDateTime.now() : null)
                .build());
    }

    private String buildSubject(AlertEvent event) {
        return String.format("[DPI %s ALERT] %s detected from %s",
                event.getSeverity(),
                event.getThreatType(),
                event.getSourceIp());
    }

    private String buildBody(AlertEvent event) {
        String color = severityColor(event);
        return String.format("""
                <html><body>
                <h2 style="color:%s;">DPI Security Alert</h2>
                <table border="1" cellpadding="8" style="border-collapse:collapse;">
                  <tr><td><b>Alert ID</b></td><td>%s</td></tr>
                  <tr><td><b>Severity</b></td><td style="color:%s;"><b>%s</b></td></tr>
                  <tr><td><b>Threat Type</b></td><td>%s</td></tr>
                  <tr><td><b>Source IP</b></td><td>%s</td></tr>
                  <tr><td><b>Destination IP</b></td><td>%s</td></tr>
                  <tr><td><b>Description</b></td><td>%s</td></tr>
                  <tr><td><b>Detected At</b></td><td>%s</td></tr>
                </table>
                <p>Please investigate immediately.</p>
                </body></html>
                """,
                color,
                event.getAlertId(),
                color, event.getSeverity(),
                event.getThreatType(),
                event.getSourceIp(),
                event.getDestinationIp(),
                event.getDescription(),
                event.getDetectedAt());
    }

    private String severityColor(AlertEvent event) {
        return switch (event.getSeverity()) {
            case CRITICAL -> "#8B0000";
            case HIGH     -> "#FF4500";
            case MEDIUM   -> "#FF8C00";
            case LOW      -> "#228B22";
        };
    }
}