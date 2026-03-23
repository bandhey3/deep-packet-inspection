package com.tsf.dpi.dpiengine.service;

import com.tsf.dpi.common.enums.ActionType;
import com.tsf.dpi.common.enums.Severity;
import com.tsf.dpi.common.enums.ThreatType;
import com.tsf.dpi.dpiengine.model.InspectionResult;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import static org.assertj.core.api.Assertions.assertThat;

class ThreatScoringServiceTest {

    private ThreatScoringService service;

    @BeforeEach
    void setUp() { service = new ThreatScoringService(); }

    @ParameterizedTest(name = "score={0} → severity={1}, action={2}")
    @CsvSource({
            "0.95, CRITICAL, BLOCK",
            "0.91, CRITICAL, BLOCK",
            "0.75, HIGH,     BLOCK",
            "0.70, HIGH,     BLOCK",
            "0.55, MEDIUM,   ALERT",
            "0.40, MEDIUM,   ALERT",
            "0.20, LOW,      LOG",
            "0.10, LOW,      LOG"
    })
    void score_mapsScoreToCorrectSeverityAndAction(
            double score, Severity expectedSeverity, ActionType expectedAction) {

        var result = InspectionResult.builder()
                .threatDetected(true)
                .threatType(ThreatType.SQL_INJECTION)
                .threatScore(score)
                .build();

        var scored = service.score(result);

        assertThat(scored.getSeverity()).isEqualTo(expectedSeverity);
        assertThat(scored.getActionTaken()).isEqualTo(expectedAction);
    }
}