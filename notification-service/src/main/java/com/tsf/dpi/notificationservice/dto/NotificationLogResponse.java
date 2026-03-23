package com.tsf.dpi.notificationservice.dto;

import com.tsf.dpi.common.enums.Severity;
import com.tsf.dpi.common.enums.ThreatType;
import com.tsf.dpi.notificationservice.entity.NotificationStatus;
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
public class NotificationLogResponse {

    private Long id;
    private UUID alertId;
    private String channel;
    private String recipient;
    private String subject;
    private String message;
    private NotificationStatus status;        // "SUCCESS", "FAILED", "PENDING" — String not enum
    private String errorMessage;
    private String sourceIp;
    private ThreatType threatType;
    private Severity severity;
    private LocalDateTime createdAt;
    private LocalDateTime sentAt;
}