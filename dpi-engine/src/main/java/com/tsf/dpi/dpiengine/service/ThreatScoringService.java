package com.tsf.dpi.dpiengine.service;

import com.tsf.dpi.common.enums.ActionType;
import com.tsf.dpi.common.enums.Severity;
import com.tsf.dpi.dpiengine.model.InspectionResult;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

@Slf4j
@Service
public class ThreatScoringService {

    // Score thresholds — tune these per deployment
    private static final double CRITICAL_THRESHOLD = 0.90;
    private static final double HIGH_THRESHOLD      = 0.70;
    private static final double MEDIUM_THRESHOLD    = 0.40;

    /**
     * Re-derives Severity and ActionType from the raw threatScore.
     * Detectors set an initial score; this service normalises it
     * so all scores follow the same scale regardless of which detector fired.
     */
    public InspectionResult score(InspectionResult result) {
        if (!result.isThreatDetected()) {
            return result;
        }

        double score = result.getThreatScore() != null ? result.getThreatScore() : 0.5;

        Severity severity;
        ActionType action;

        if (score >= CRITICAL_THRESHOLD) {
            severity = Severity.CRITICAL;
            action   = ActionType.BLOCK;
        } else if (score >= HIGH_THRESHOLD) {
            severity = Severity.HIGH;
            action   = ActionType.BLOCK;
        } else if (score >= MEDIUM_THRESHOLD) {
            severity = Severity.MEDIUM;
            action   = ActionType.ALERT;
        } else {
            severity = Severity.LOW;
            action   = ActionType.LOG;
        }

        log.debug("Scored threat — type: {}, score: {}, severity: {}, action: {}",
                result.getThreatType(), score, severity, action);

        result.setSeverity(severity);
        result.setActionTaken(action);
        return result;
    }
}