package com.tsf.dpi.common.dto;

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
public class InspectionRequest {

    @NotBlank(message = "Source IP is required")
    private String sourceIp;

    @NotBlank(message = "Destination IP is required")
    private String destinationIp;

    @NotNull(message = "Source port is required")
    private Integer sourcePort;

    @NotNull(message = "Destination port is required")
    private Integer destinationPort;

    @NotBlank(message = "Protocol is required")
    private String protocol;

    private String payload;
}