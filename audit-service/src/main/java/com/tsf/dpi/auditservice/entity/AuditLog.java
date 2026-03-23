package com.tsf.dpi.auditservice.entity;

import com.tsf.dpi.common.enums.ActionType;
import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(name = "audit_logs",
        indexes = {
                @Index(name = "idx_audit_entity_type",  columnList = "entityType"),
                @Index(name = "idx_audit_entity_id",    columnList = "entityId"),
                @Index(name = "idx_audit_action",       columnList = "actionType"),
                @Index(name = "idx_audit_timestamp",    columnList = "timestamp"),
                @Index(name = "idx_audit_source_svc",   columnList = "sourceService")
        })
@Getter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AuditLog {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // matches AuditEvent.eventId from common — deduplication key
    @Column(nullable = false, unique = true)
    private UUID eventId;

    // what kind of resource: PACKET, IP, SIGNATURE, ALERT
    @Column(nullable = false, length = 50)
    private String entityType;

    // the specific resource identifier: sourceIp:port, signatureId, alertId
    @Column(nullable = false)
    private String entityId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private ActionType actionType;

    @Column(nullable = false)
    private LocalDateTime timestamp;

    @Column(length = 500)
    private String description;

    // which microservice produced this event
    @Column(nullable = false, length = 50)
    private String sourceService;

    // when this log was written to the DB — differs from event timestamp
    @Column(nullable = false, updatable = false)
    @Builder.Default
    private LocalDateTime createdAt = LocalDateTime.now();

    // AuditLog is intentionally immutable — no @Setter, no @PreUpdate
}