package com.tsf.dpi.dpiengine.capture;

import com.tsf.dpi.common.dto.InspectionRequest;
import com.tsf.dpi.dpiengine.model.InspectionPacket;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;

@Component
public class PacketMapper {

    /**
     * Maps an InspectionRequest DTO to internal InspectionPacket.
     * Used by PacketCaptureService (REST path).
     */
    public InspectionPacket toPacket(InspectionRequest request) {
        return InspectionPacket.builder()
                .sourceIp(request.getSourceIp())
                .destinationIp(request.getDestinationIp())
                .sourcePort(request.getSourcePort())
                .destinationPort(request.getDestinationPort())
                .protocol(request.getProtocol())
                .payload(request.getPayload())
                .build();
    }

    /**
     * Maps raw packet fields to internal InspectionPacket.
     * Used by PacketListener (virtual thread / capture path).
     * byte[] payload is decoded as UTF-8 — non-printable bytes become replacement chars.
     */
    public InspectionPacket map(String srcIp,
                                String dstIp,
                                Integer srcPort,
                                Integer dstPort,
                                String protocol,
                                byte[] payload) {
        return InspectionPacket.builder()
                .sourceIp(srcIp)
                .destinationIp(dstIp)
                .sourcePort(srcPort)
                .destinationPort(dstPort)
                .protocol(protocol)
                .payload(payload != null
                        ? new String(payload, StandardCharsets.UTF_8)
                        : null)
                .build();
    }
}