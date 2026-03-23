package com.tsf.dpi.common.dto;

import com.tsf.dpi.common.enums.ActionType;
import com.tsf.dpi.common.enums.Severity;
import com.tsf.dpi.common.enums.ThreatType;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class InspectionResponse {

    private boolean threatDetected;
    private ThreatType threatType;
    private Severity severity;
    private Double threatScore;
    private ActionType actionTaken;
    private LocalDateTime processedAt;
}