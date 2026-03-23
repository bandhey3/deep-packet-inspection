package com.tsf.dpi.alertservice.notification;

import com.tsf.dpi.alertservice.entity.Alert;
import lombok.RequiredArgsConstructor;
import jakarta.mail.internet.MimeMessage;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

@Slf4j
@Service
@RequiredArgsConstructor
public class EmailNotificationService {

    private final JavaMailSender mailSender;

    @Value("${alert.notification.recipient}")
    private String recipient;

    @Value("${alert.notification.from}")
    private String from;

    /**
     * Sends an alert email asynchronously — never blocks the Kafka consumer thread.
     * @return true if sent successfully, false on failure
     */
//    @Async
//    public boolean sendAlert(Alert alert) {
//        try {
//            MimeMessage message = mailSender.createMimeMessage();
//            MimeMessageHelper helper = new MimeMessageHelper(message, true, "UTF-8");
//
//            helper.setFrom(from);
//            helper.setTo(recipient);
//            helper.setSubject(buildSubject(alert));
//            helper.setText(buildBody(alert), true);
//
//            mailSender.send(message);
//            log.info("Alert email sent — alertId: {}, severity: {}, sourceIp: {}",
//                    alert.getAlertId(), alert.getSeverity(), alert.getSourceIp());
//            return true;
//
//        } catch (Exception e) {
//            log.error("Failed to send alert email for alertId {}: {}",
//                    alert.getAlertId(), e.getMessage());
//            return false;
//        }
//    }

    @Async
    public void sendAlert(Alert alert) {
        try {
            MimeMessage message = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(message, true, "UTF-8");

            helper.setFrom(from);
            helper.setTo(recipient);
            helper.setSubject(buildSubject(alert));
            helper.setText(buildBody(alert), true);

            mailSender.send(message);

            log.info("Alert email sent — alertId: {}, severity: {}, sourceIp: {}",
                    alert.getAlertId(), alert.getSeverity(), alert.getSourceIp());

        } catch (Exception e) {
            log.error("Failed to send alert email for alertId {}: {}",
                    alert.getAlertId(), e.getMessage());
        }
    }

    private String buildSubject(Alert alert) {
        return String.format("[DPI %s ALERT] %s detected from %s",
                alert.getSeverity(),
                alert.getThreatType(),
                alert.getSourceIp());
    }

    private String buildBody(Alert alert) {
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
                severityColor(alert),
                alert.getAlertId(),
                severityColor(alert), alert.getSeverity(),
                alert.getThreatType(),
                alert.getSourceIp(),
                alert.getDestinationIp(),
                alert.getDescription(),
                alert.getDetectedAt()
        );
    }

    private String severityColor(Alert alert) {
        return switch (alert.getSeverity()) {
            case CRITICAL -> "#8B0000";
            case HIGH     -> "#FF4500";
            case MEDIUM   -> "#FF8C00";
            case LOW      -> "#228B22";
        };
    }
}