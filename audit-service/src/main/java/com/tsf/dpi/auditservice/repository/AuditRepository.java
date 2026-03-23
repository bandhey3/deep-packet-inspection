package com.tsf.dpi.auditservice.repository;

import com.tsf.dpi.auditservice.entity.AuditLog;
import com.tsf.dpi.common.enums.ActionType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface AuditRepository extends JpaRepository<AuditLog, Long> {

    // deduplication check
    boolean existsByEventId(UUID eventId);

    Optional<AuditLog> findByEventId(UUID eventId);

    // REST query filters
    List<AuditLog> findByEntityTypeOrderByTimestampDesc(String entityType);
    List<AuditLog> findByEntityIdOrderByTimestampDesc(String entityId);
    List<AuditLog> findByActionTypeOrderByTimestampDesc(ActionType actionType);
    List<AuditLog> findBySourceServiceOrderByTimestampDesc(String sourceService);
    List<AuditLog> findByTimestampBetweenOrderByTimestampDesc(
            LocalDateTime from, LocalDateTime to);

    // full trail for a specific IP across all event types
    List<AuditLog> findByEntityIdContainingOrderByTimestampDesc(String entityIdFragment);
}