package com.tsf.dpi.auditservice.service;

import com.tsf.dpi.auditservice.dto.AuditLogResponse;
import com.tsf.dpi.auditservice.entity.AuditLog;
import com.tsf.dpi.auditservice.repository.AuditRepository;
import com.tsf.dpi.common.dto.AuditEvent;
import com.tsf.dpi.common.enums.ActionType;
import com.tsf.dpi.common.exception.ResourceNotFoundException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class AuditService {

    private final AuditRepository auditRepository;

    // ── Called by Kafka consumer ──────────────────────────────────────────────

    @Transactional
    public void save(AuditEvent event) {
        // idempotency — skip duplicates (Kafka at-least-once delivery)
        if (auditRepository.existsByEventId(event.getEventId())) {
            log.debug("Duplicate eventId {} — skipping", event.getEventId());
            return;
        }

        AuditLog auditLog = AuditLog.builder()
                .eventId(event.getEventId())
                .entityType(event.getEntityType())
                .entityId(event.getEntityId())
                .actionType(event.getActionType())
                .timestamp(event.getTimestamp())
                .description(event.getDescription())
                .sourceService(event.getSourceService())
                .build();

        AuditLog saved = auditRepository.save(auditLog);

        log.info("AuditLog saved — eventId: {}, entity: {}/{}, action: {}, src: {}",
                event.getEventId(), saved.getEntityType(), saved.getEntityId(),
                saved.getActionType(), saved.getSourceService());
    }

    // ── REST queries ──────────────────────────────────────────────────────────

    @Transactional(readOnly = true)
    public List<AuditLogResponse> getAll() {
        return auditRepository.findAll()
                .stream().map(this::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public AuditLogResponse getById(Long id) {
        return toResponse(
                auditRepository.findById(id)
                        .orElseThrow(() -> new ResourceNotFoundException("AuditLog", "id", id))
        );
    }

    @Transactional(readOnly = true)
    public List<AuditLogResponse> getByEntityType(String entityType) {
        return auditRepository.findByEntityTypeOrderByTimestampDesc(entityType)
                .stream().map(this::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public List<AuditLogResponse> getByEntityId(String entityId) {
        return auditRepository.findByEntityIdOrderByTimestampDesc(entityId)
                .stream().map(this::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public List<AuditLogResponse> getByAction(ActionType actionType) {
        return auditRepository.findByActionTypeOrderByTimestampDesc(actionType)
                .stream().map(this::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public List<AuditLogResponse> getBySourceService(String sourceService) {
        return auditRepository.findBySourceServiceOrderByTimestampDesc(sourceService)
                .stream().map(this::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public List<AuditLogResponse> getByDateRange(LocalDateTime from, LocalDateTime to) {
        return auditRepository.findByTimestampBetweenOrderByTimestampDesc(from, to)
                .stream().map(this::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public List<AuditLogResponse> searchByIp(String ip) {
        return auditRepository.findByEntityIdContainingOrderByTimestampDesc(ip)
                .stream().map(this::toResponse).toList();
    }

    // ── Mapper ────────────────────────────────────────────────────────────────

    private AuditLogResponse toResponse(AuditLog a) {
        return AuditLogResponse.builder()
                .id(a.getId())
                .eventId(a.getEventId())
                .entityType(a.getEntityType())
                .entityId(a.getEntityId())
                .actionType(a.getActionType())
                .timestamp(a.getTimestamp())
                .description(a.getDescription())
                .sourceService(a.getSourceService())
                .createdAt(a.getCreatedAt())
                .build();
    }
}