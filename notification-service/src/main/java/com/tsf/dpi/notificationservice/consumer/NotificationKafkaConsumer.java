package com.tsf.dpi.notificationservice.consumer;

import com.tsf.dpi.common.dto.AlertEvent;
import com.tsf.dpi.notificationservice.service.NotificationService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.support.KafkaHeaders;
import org.springframework.messaging.handler.annotation.Header;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class NotificationKafkaConsumer {

    private final NotificationService notificationService;

    /**
     * Consumes dpi-threat-events — triggers email for HIGH/CRITICAL,
     * SMS (Fast2SMS) for CRITICAL only.
     */
    @KafkaListener(
            topics  = "${kafka.topics.threat:dpi-threat-events}",
            groupId = "${spring.kafka.consumer.group-id:notification-service-group}"
    )
    public void consumeThreatEvent(
            @Payload AlertEvent event,
            @Header(KafkaHeaders.RECEIVED_TOPIC) String topic,
            @Header(KafkaHeaders.RECEIVED_PARTITION) int partition,
            @Header(KafkaHeaders.OFFSET) long offset) {

        log.info("Received AlertEvent — topic: {}, partition: {}, offset: {}, " +
                        "alertId: {}, severity: {}",
                topic, partition, offset, event.getAlertId(), event.getSeverity());

        try {
            notificationService.process(event);   // FIX: was handleAlert(), correct is process()
        } catch (Exception e) {
            log.error("Failed to process AlertEvent {} — {}",
                    event.getAlertId(), e.getMessage(), e);
        }
    }

    /**
     * Consumes fraud-detection-events — same notification pipeline.
     * Different topic, same group-id = offsets tracked together.
     */
    @KafkaListener(
            topics  = "${kafka.topics.fraud:fraud-detection-events}",
            groupId = "${spring.kafka.consumer.group-id:notification-service-group}"
    )
    public void consumeFraudEvent(
            @Payload AlertEvent event,
            @Header(KafkaHeaders.RECEIVED_TOPIC) String topic,
            @Header(KafkaHeaders.OFFSET) long offset) {

        log.info("Received FraudEvent — topic: {}, offset: {}, alertId: {}",
                topic, offset, event.getAlertId());

        try {
            notificationService.process(event);   // FIX: was handleAlert(), correct is process()
        } catch (Exception e) {
            log.error("Failed to process FraudEvent {} — {}",
                    event.getAlertId(), e.getMessage(), e);
        }
    }
}