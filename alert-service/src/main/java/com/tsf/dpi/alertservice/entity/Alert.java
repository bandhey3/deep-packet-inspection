package com.tsf.dpi.alertservice.entity;

import com.tsf.dpi.common.enums.Severity;
import com.tsf.dpi.common.enums.ThreatType;
import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(name = "alerts",
        indexes = {
                @Index(name = "idx_alert_severity",   columnList = "severity"),
                @Index(name = "idx_alert_source_ip",  columnList = "sourceIp"),
                @Index(name = "idx_alert_detected_at", columnList = "detectedAt")
        })
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Alert {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true)
    private UUID alertId;

    @Column(nullable = false)
    private String sourceIp;

    private String destinationIp;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private ThreatType threatType;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Severity severity;

    @Column(length = 1000)
    private String description;

    @Column(nullable = false)
    private LocalDateTime detectedAt;

    @Column(nullable = false, updatable = false)
    @Builder.Default
    private LocalDateTime createdAt = LocalDateTime.now();

    // true once email notification has been sent
    @Column(nullable = false)
    @Builder.Default
    private boolean notified = false;
}