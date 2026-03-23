package com.tsf.dpi.firewallservice.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class BlockedIpResponse {

    private Long id;
    private String ip;
    private String reason;
    private String blockedBy;
    private LocalDateTime blockedAt;
    private LocalDateTime expiresAt;
    private boolean active;
}