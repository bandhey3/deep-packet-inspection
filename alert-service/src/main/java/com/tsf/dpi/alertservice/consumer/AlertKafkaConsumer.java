package com.tsf.dpi.alertservice.consumer;

import com.tsf.dpi.alertservice.service.AlertService;
import com.tsf.dpi.common.dto.AlertEvent;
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
public class AlertKafkaConsumer {

    private final AlertService alertService;

    /**
     * Consumes AlertEvent from dpi-threat-events.
     * Topic name and group-id come from application.yml — no hardcoding.
     *
     * Kafka key = sourceIp (set by dpi-engine) — ensures all events
     * from the same IP land on the same partition and are processed in order.
     */
    @KafkaListener(
            topics   = "${kafka.topics.alert:dpi-threat-events}",
            groupId  = "${spring.kafka.consumer.group-id:alert-service-group}"
    )
    public void consume(
            @Payload AlertEvent event,
            @Header(KafkaHeaders.RECEIVED_TOPIC) String topic,
            @Header(KafkaHeaders.RECEIVED_PARTITION) int partition,
            @Header(KafkaHeaders.OFFSET) long offset) {

        log.info("Received AlertEvent — topic: {}, partition: {}, offset: {}, " +
                        "alertId: {}, severity: {}, type: {}",
                topic, partition, offset,
                event.getAlertId(), event.getSeverity(), event.getThreatType());

        try {
            alertService.processAlert(event);
        } catch (Exception e) {
            // log and continue — don't crash the consumer thread
            // in production this would go to a dead-letter topic
            log.error("Failed to process AlertEvent {} — {}", event.getAlertId(), e.getMessage(), e);
        }
    }
}