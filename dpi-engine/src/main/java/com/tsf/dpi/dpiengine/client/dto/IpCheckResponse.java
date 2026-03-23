package com.tsf.dpi.dpiengine.client.dto;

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
    private String reason;
}