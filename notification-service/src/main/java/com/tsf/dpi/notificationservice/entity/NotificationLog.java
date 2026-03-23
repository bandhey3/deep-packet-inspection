package com.tsf.dpi.notificationservice.entity;

import com.tsf.dpi.common.enums.Severity;
import com.tsf.dpi.common.enums.ThreatType;
import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(name = "notification_logs",
        indexes = {
                @Index(name = "idx_notif_channel",    columnList = "channel"),
                @Index(name = "idx_notif_status",     columnList = "status"),
                @Index(name = "idx_notif_alert_id",   columnList = "alertId"),
                @Index(name = "idx_notif_created_at", columnList = "createdAt")
        })
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class NotificationLog {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private UUID alertId;

    @Column(nullable = false)
    private String channel;       // EMAIL | SMS

    @Column(nullable = false)
    private String recipient;

    @Column(nullable = false)
    private String subject;

    @Column(length = 2000)
    private String message;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private NotificationStatus status;

    private String errorMessage;  // populated on failure

    @Column(nullable = false)
    private String sourceIp;

    @Enumerated(EnumType.STRING)
    private ThreatType threatType;

    @Enumerated(EnumType.STRING)
    private Severity severity;

    @Column(nullable = false, updatable = false)
    @Builder.Default
    private LocalDateTime createdAt = LocalDateTime.now();

    private LocalDateTime sentAt;

}