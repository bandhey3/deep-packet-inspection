package com.tsf.dpi.common.util;

import com.tsf.dpi.common.dto.AlertEvent;
import com.tsf.dpi.common.enums.Severity;
import com.tsf.dpi.common.enums.ThreatType;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class JsonUtilTest {

    @Test
    void toJson_serialisesObject() {
        var event = AlertEvent.builder()
                .alertId(UUID.randomUUID())
                .sourceIp("192.168.1.1")
                .threatType(ThreatType.SQL_INJECTION)
                .severity(Severity.HIGH)
                .detectedAt(LocalDateTime.now())
                .build();

        String json = JsonUtil.toJson(event);

        assertThat(json).contains("sourceIp");
        assertThat(json).contains("SQL_INJECTION");
        assertThat(json).contains("HIGH");
    }

    @Test
    void fromJson_deserialisesObject() {
        String json = """
                {
                  "sourceIp": "10.0.0.1",
                  "destinationIp": "10.0.0.2",
                  "threatType": "XSS",
                  "severity": "MEDIUM"
                }
                """;

        AlertEvent event = JsonUtil.fromJson(json, AlertEvent.class);

        assertThat(event.getSourceIp()).isEqualTo("10.0.0.1");
        assertThat(event.getThreatType()).isEqualTo(ThreatType.XSS);
        assertThat(event.getSeverity()).isEqualTo(Severity.MEDIUM);
    }

    @Test
    void fromJson_throwsOnInvalidJson() {
        assertThatThrownBy(() -> JsonUtil.fromJson("not-json", AlertEvent.class))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Deserialization failed");
    }

    @Test
    void tryFromJson_returnsEmptyOnInvalidJson() {
        Optional<AlertEvent> result = JsonUtil.tryFromJson("not-json", AlertEvent.class);
        assertThat(result).isEmpty();
    }

    @Test
    void tryFromJson_returnsPresentOnValidJson() {
        String json = """
                {"sourceIp": "1.2.3.4", "severity": "LOW", "threatType": "CLEAN"}
                """;
        Optional<AlertEvent> result = JsonUtil.tryFromJson(json, AlertEvent.class);
        assertThat(result).isPresent();
        assertThat(result.get().getSourceIp()).isEqualTo("1.2.3.4");
    }

    @Test
    void roundTrip_preservesData() {
        var original = AlertEvent.builder()
                .alertId(UUID.randomUUID())
                .sourceIp("172.16.0.1")
                .threatType(ThreatType.DDOS)
                .severity(Severity.CRITICAL)
                .description("DDoS attack detected")
                .detectedAt(LocalDateTime.of(2024, 1, 15, 10, 30, 0))
                .build();

        String json = JsonUtil.toJson(original);
        AlertEvent restored = JsonUtil.fromJson(json, AlertEvent.class);

        assertThat(restored.getAlertId()).isEqualTo(original.getAlertId());
        assertThat(restored.getSourceIp()).isEqualTo(original.getSourceIp());
        assertThat(restored.getThreatType()).isEqualTo(original.getThreatType());
        assertThat(restored.getSeverity()).isEqualTo(original.getSeverity());
        assertThat(restored.getDetectedAt()).isEqualTo(original.getDetectedAt());
    }
}