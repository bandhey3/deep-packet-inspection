package com.tsf.dpi.signatureservice.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SignatureMatchRequest {

    @NotBlank(message = "Payload is required")
    private String payload;

    private String protocol;
    private String sourceIp;
    private String destinationIp;
}