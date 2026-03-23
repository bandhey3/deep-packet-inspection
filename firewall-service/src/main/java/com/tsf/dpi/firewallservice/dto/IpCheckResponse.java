package com.tsf.dpi.firewallservice.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class IpCheckResponse {

    private String ip;
    private boolean blocked;
    private String reason;  // null if not blocked
}