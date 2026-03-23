package com.tsf.dpi.firewallservice.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class BlockRequest {

    @NotBlank(message = "IP address is required")
    private String ip;

    @NotBlank(message = "Reason is required")
    private String reason;

    @NotBlank(message = "BlockedBy is required")
    private String blockedBy;

    // null = permanent block
    private LocalDateTime expiresAt;
}