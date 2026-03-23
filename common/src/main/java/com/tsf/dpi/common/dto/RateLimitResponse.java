package com.tsf.dpi.common.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class RateLimitResponse {

    private boolean allowed;
    private long remainingRequests;
    private long resetTimeInSeconds;
}