package com.tsf.dpi.firewallservice.service;

import com.tsf.dpi.common.exception.ResourceNotFoundException;
import com.tsf.dpi.common.exception.ValidationException;
import com.tsf.dpi.firewallservice.dto.BlockRequest;
import com.tsf.dpi.firewallservice.dto.BlockedIpResponse;
import com.tsf.dpi.firewallservice.dto.IpCheckResponse;
import com.tsf.dpi.firewallservice.entity.BlockedIp;
import com.tsf.dpi.firewallservice.repository.BlockedIpRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class FirewallService {

    private final BlockedIpRepository blockedIpRepository;

    // ── Called by dpi-engine via Feign ────────────────────────────────────────

    @Transactional(readOnly = true)
    public IpCheckResponse checkIp(String ip) {
        return blockedIpRepository
                .findActiveByIp(ip, LocalDateTime.now())
                .map(blocked -> IpCheckResponse.builder()
                        .ip(ip)
                        .blocked(true)
                        .reason(blocked.getReason())
                        .build())
                .orElseGet(() -> IpCheckResponse.builder()
                        .ip(ip)
                        .blocked(false)
                        .build());
    }

    @Transactional
    public BlockedIpResponse blockIp(BlockRequest request) {
        // if already blocked — update reason and reset expiry
        blockedIpRepository.findByIp(request.getIp()).ifPresent(existing -> {
            if (existing.isActive()) {
                throw new ValidationException(
                        "IP " + request.getIp() + " is already blocked");
            }
            // re-activate a previously unblocked IP
            existing.setActive(true);
            existing.setReason(request.getReason());
            existing.setBlockedBy(request.getBlockedBy());
            existing.setExpiresAt(request.getExpiresAt());
            log.info("Re-activated block for IP {}", request.getIp());
            blockedIpRepository.save(existing);
            return;
        });

        BlockedIp blocked = BlockedIp.builder()
                .ip(request.getIp())
                .reason(request.getReason())
                .blockedBy(request.getBlockedBy())
                .expiresAt(request.getExpiresAt())
                .build();

        BlockedIp saved = blockedIpRepository.save(blocked);
        log.info("Blocked IP {} — reason: '{}', expires: {}",
                request.getIp(), request.getReason(), request.getExpiresAt());
        return toResponse(saved);
    }

    @Transactional
    public void unblockIp(String ip) {
        BlockedIp blocked = blockedIpRepository.findByIp(ip)
                .orElseThrow(() -> new ResourceNotFoundException("BlockedIp", "ip", ip));

        if (!blocked.isActive()) {
            throw new ValidationException("IP " + ip + " is not currently blocked");
        }

        blocked.setActive(false);
        blockedIpRepository.save(blocked);
        log.info("Unblocked IP {}", ip);
    }

    // ── REST queries ──────────────────────────────────────────────────────────

    @Transactional(readOnly = true)
    public List<BlockedIpResponse> getAllActiveBlocks() {
        return blockedIpRepository.findByActiveTrue()
                .stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<BlockedIpResponse> getAllBlocks() {
        return blockedIpRepository.findAll()
                .stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public BlockedIpResponse getBlockByIp(String ip) {
        return toResponse(
                blockedIpRepository.findByIp(ip)
                        .orElseThrow(() -> new ResourceNotFoundException("BlockedIp", "ip", ip))
        );
    }

    // ── Scheduled expiry cleanup ──────────────────────────────────────────────
    // Runs every 5 minutes — deactivates blocks whose expiresAt has passed
    // Prevents the /check endpoint from having to filter in memory

    @Scheduled(fixedRateString = "${firewall.expiry-check-ms:300000}")
    @Transactional
    public void cleanupExpiredBlocks() {
        int count = blockedIpRepository.deactivateExpiredBlocks(LocalDateTime.now());
        if (count > 0) {
            log.info("Deactivated {} expired IP blocks", count);
        }
    }

    // ── Mapper ────────────────────────────────────────────────────────────────

    private BlockedIpResponse toResponse(BlockedIp b) {
        return BlockedIpResponse.builder()
                .id(b.getId())
                .ip(b.getIp())
                .reason(b.getReason())
                .blockedBy(b.getBlockedBy())
                .blockedAt(b.getBlockedAt())
                .expiresAt(b.getExpiresAt())
                .active(b.isActive())
                .build();
    }
}