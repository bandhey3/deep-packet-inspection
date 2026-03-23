package com.tsf.dpi.ratelimiterservice.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class RateLimitRequest {

    @NotBlank(message = "IP address is required")
    private String ip;

    // optional — allows per-endpoint rate limiting
    private String endpoint;
}