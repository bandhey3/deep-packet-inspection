package com.tsf.dpi.signatureservice.dto;

import com.tsf.dpi.common.enums.Severity;
import com.tsf.dpi.common.enums.ThreatType;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SignatureMatchResponse {

    private boolean matched;
    private ThreatType threatType;
    private Severity severity;
    private String matchedRuleName;
    private String matchedPattern;
}