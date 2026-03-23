package com.tsf.dpi.auditservice.dto;

import com.tsf.dpi.common.enums.ActionType;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AuditLogResponse {

    private Long id;
    private UUID eventId;
    private String entityType;
    private String entityId;
    private ActionType actionType;
    private LocalDateTime timestamp;
    private String description;
    private String sourceService;
    private LocalDateTime createdAt;
}