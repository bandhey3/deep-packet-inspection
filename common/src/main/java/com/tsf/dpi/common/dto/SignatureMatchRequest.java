package com.tsf.dpi.common.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SignatureMatchRequest {
    private String payload;
    private String protocol;
    private String sourceIp;
    private String destinationIp;
}