package com.tsf.dpi.dpiengine.capture;

import com.tsf.dpi.common.dto.InspectionRequest;
import com.tsf.dpi.common.dto.InspectionResponse;
import com.tsf.dpi.common.exception.InvalidPayloadException;
import com.tsf.dpi.dpiengine.model.InspectionPacket;
import com.tsf.dpi.dpiengine.service.InspectionService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

@Slf4j
@Service
@RequiredArgsConstructor
public class PacketCaptureService {

    private final PacketMapper packetMapper;
    private final InspectionService inspectionService;

    private static final int MAX_PAYLOAD_BYTES = 65535;

    public InspectionResponse capture(InspectionRequest request) {
        validateRequest(request);

        InspectionPacket packet = packetMapper.toPacket(request);

        log.debug("Captured packet — src: {}:{} → dst: {}:{} protocol: {}",
                packet.getSourceIp(), packet.getSourcePort(),
                packet.getDestinationIp(), packet.getDestinationPort(),
                packet.getProtocol());

        return inspectionService.inspect(packet);
    }

    private void validateRequest(InspectionRequest request) {
        if (request.getPayload() != null
                && request.getPayload().length() > MAX_PAYLOAD_BYTES) {
            throw new InvalidPayloadException(
                    "Payload exceeds maximum allowed size of " + MAX_PAYLOAD_BYTES + " bytes");
        }

        if (request.getSourcePort() != null
                && (request.getSourcePort() < 0 || request.getSourcePort() > 65535)) {
            throw new InvalidPayloadException("Invalid source port: " + request.getSourcePort());
        }

        if (request.getDestinationPort() != null
                && (request.getDestinationPort() < 0 || request.getDestinationPort() > 65535)) {
            throw new InvalidPayloadException(
                    "Invalid destination port: " + request.getDestinationPort());
        }
    }
}