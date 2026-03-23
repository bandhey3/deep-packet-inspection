package com.tsf.dpi.firewallservice.controller;

import com.tsf.dpi.firewallservice.dto.BlockRequest;
import com.tsf.dpi.firewallservice.dto.BlockedIpResponse;
import com.tsf.dpi.firewallservice.dto.IpCheckResponse;
import com.tsf.dpi.firewallservice.service.FirewallService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Slf4j
@RestController
@RequestMapping("/api/firewall")
@RequiredArgsConstructor
public class FirewallController {

    private final FirewallService firewallService;

    // ── Called by dpi-engine via Feign ────────────────────────────────────────

    @GetMapping("/check/{ip}")
    public ResponseEntity<IpCheckResponse> checkIp(@PathVariable String ip) {
        log.debug("GET /api/firewall/check/{}", ip);
        return ResponseEntity.ok(firewallService.checkIp(ip));
    }

    @PostMapping("/block")
    public ResponseEntity<BlockedIpResponse> blockIp(
            @Valid @RequestBody BlockRequest request) {
        log.info("POST /api/firewall/block — ip: {}", request.getIp());
        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(firewallService.blockIp(request));
    }

    // ── REST management ───────────────────────────────────────────────────────

    @DeleteMapping("/unblock/{ip}")
    public ResponseEntity<Void> unblockIp(@PathVariable String ip) {
        log.info("DELETE /api/firewall/unblock/{}", ip);
        firewallService.unblockIp(ip);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/blocked")
    public ResponseEntity<List<BlockedIpResponse>> getActiveBlocks() {
        return ResponseEntity.ok(firewallService.getAllActiveBlocks());
    }

    @GetMapping("/blocked/all")
    public ResponseEntity<List<BlockedIpResponse>> getAllBlocks() {
        return ResponseEntity.ok(firewallService.getAllBlocks());
    }

    @GetMapping("/blocked/{ip}")
    public ResponseEntity<BlockedIpResponse> getBlockByIp(@PathVariable String ip) {
        return ResponseEntity.ok(firewallService.getBlockByIp(ip));
    }
}