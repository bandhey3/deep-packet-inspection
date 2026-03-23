package com.tsf.dpi.alertservice.dto;

import com.tsf.dpi.common.enums.Severity;
import com.tsf.dpi.common.enums.ThreatType;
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
public class AlertResponse {

    private Long id;
    private UUID alertId;
    private String sourceIp;
    private String destinationIp;
    private ThreatType threatType;
    private Severity severity;
    private String description;
    private LocalDateTime detectedAt;
    private LocalDateTime createdAt;
    private boolean notified;
}