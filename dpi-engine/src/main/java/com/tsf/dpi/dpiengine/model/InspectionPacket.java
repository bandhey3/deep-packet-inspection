package com.tsf.dpi.dpiengine.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * Internal model — never serialised to REST or Kafka.
 * Built from InspectionRequest, enriched through the detection pipeline.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class InspectionPacket {

    private String sourceIp;
    private String destinationIp;
    private Integer sourcePort;
    private Integer destinationPort;
    private String protocol;
    private String payload;

    @Builder.Default
    private LocalDateTime receivedAt = LocalDateTime.now();
}