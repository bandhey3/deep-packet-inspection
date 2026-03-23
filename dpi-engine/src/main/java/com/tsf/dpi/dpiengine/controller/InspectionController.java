package com.tsf.dpi.dpiengine.controller;

import com.tsf.dpi.common.dto.InspectionRequest;
import com.tsf.dpi.common.dto.InspectionResponse;
import com.tsf.dpi.dpiengine.capture.PacketCaptureService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Slf4j
@RestController
@RequestMapping("/api/inspect")
@RequiredArgsConstructor
public class InspectionController {

    private final PacketCaptureService packetCaptureService;

    /**
     * POST /api/inspect
     * Entry point for all packet inspection requests.
     * Called directly by external clients through the api-gateway.
     */
    @PostMapping
    public ResponseEntity<InspectionResponse> inspect(
            @Valid @RequestBody InspectionRequest request) {
        log.debug("POST /api/inspect — src: {}, dst: {}",
                request.getSourceIp(), request.getDestinationIp());
        return ResponseEntity.ok(packetCaptureService.capture(request));
    }
}