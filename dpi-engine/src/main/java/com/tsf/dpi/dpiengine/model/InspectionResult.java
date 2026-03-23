package com.tsf.dpi.dpiengine.model;

import com.tsf.dpi.common.enums.ActionType;
import com.tsf.dpi.common.enums.Severity;
import com.tsf.dpi.common.enums.ThreatType;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * Internal model — pipeline result before being converted to InspectionResponse DTO.
 * Carries richer data than the public response (e.g. threatScore, matchedRule).
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class InspectionResult {

    private boolean threatDetected;
    private ThreatType threatType;
    private Severity severity;
    private Double threatScore;
    private ActionType actionTaken;
    private String matchedRule;
    private String description;

    @Builder.Default
    private LocalDateTime processedAt = LocalDateTime.now();

    // convenience factory for clean packets
    public static InspectionResult clean() {
        return InspectionResult.builder()
                .threatDetected(false)
                .threatType(ThreatType.CLEAN)
                .threatScore(0.0)
                .actionTaken(ActionType.ALLOW)
                .build();
    }
}