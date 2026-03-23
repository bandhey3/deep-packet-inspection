package com.tsf.dpi.firewallservice.entity;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

@Entity
@Table(name = "blocked_ips",
        indexes = @Index(name = "idx_blocked_ip_address", columnList = "ip"))
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class BlockedIp {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 45)  // 45 = max IPv6 length
    private String ip;

    @Column(nullable = false)
    private String reason;

    @Column(nullable = false)
    private String blockedBy;   // service or user that triggered the block

    @Column(nullable = false, updatable = false)
    @Builder.Default
    private LocalDateTime blockedAt = LocalDateTime.now();

    private LocalDateTime expiresAt;    // null = permanent block

    @Column(nullable = false)
    @Builder.Default
    private boolean active = true;
}