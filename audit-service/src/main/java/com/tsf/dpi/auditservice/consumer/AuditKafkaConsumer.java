package com.tsf.dpi.auditservice.consumer;

import com.tsf.dpi.auditservice.service.AuditService;
import com.tsf.dpi.common.dto.AuditEvent;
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
public class AuditKafkaConsumer {

    private final AuditService auditService;

    /**
     * Consumes AuditEvent from audit-events topic.
     * Published by: dpi-engine (every packet inspection), firewall-service (IP blocks).
     *
     * audit-events has 1 partition — guarantees strict ordering of audit entries
     * per the architecture decision made in infrastructure/kafka/topics.sh.
     */
    @KafkaListener(
            topics  = "${kafka.topics.audit:audit-events}",
            groupId = "${spring.kafka.consumer.group-id:audit-service-group}"
    )
    public void consume(
            @Payload AuditEvent event,
            @Header(KafkaHeaders.RECEIVED_TOPIC) String topic,
            @Header(KafkaHeaders.RECEIVED_PARTITION) int partition,
            @Header(KafkaHeaders.OFFSET) long offset) {

        log.info("Received AuditEvent — topic: {}, partition: {}, offset: {}, " +
                        "eventId: {}, entity: {}/{}, action: {}, src: {}",
                topic, partition, offset,
                event.getEventId(), event.getEntityType(), event.getEntityId(),
                event.getActionType(), event.getSourceService());

        try {
            auditService.save(event);
        } catch (Exception e) {
            log.error("Failed to persist AuditEvent {} — {}",
                    event.getEventId(), e.getMessage(), e);
        }
    }
}