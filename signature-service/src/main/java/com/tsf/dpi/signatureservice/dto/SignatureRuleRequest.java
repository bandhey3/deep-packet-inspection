package com.tsf.dpi.signatureservice.dto;

import com.tsf.dpi.common.enums.Severity;
import com.tsf.dpi.common.enums.ThreatType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SignatureRuleRequest {

    @NotBlank(message = "Rule name is required")
    private String name;

    @NotBlank(message = "Pattern is required")
    private String pattern;

    @NotNull(message = "Threat type is required")
    private ThreatType threatType;

    @NotNull(message = "Severity is required")
    private Severity severity;

    private String protocol;
    private String description;
    private boolean active = true;
}