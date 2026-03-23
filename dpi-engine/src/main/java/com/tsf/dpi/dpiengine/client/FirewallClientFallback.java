package com.tsf.dpi.dpiengine.client;

import com.tsf.dpi.dpiengine.client.dto.BlockRequest;
import com.tsf.dpi.dpiengine.client.dto.BlockedIpResponse;
import com.tsf.dpi.dpiengine.client.dto.IpCheckResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

@Slf4j
@Component
public class FirewallClientFallback implements FirewallClient {

    @Override
    public IpCheckResponse checkIp(String ip) {
        log.warn("FirewallClient fallback — firewall-service unavailable, assuming not blocked");
        return IpCheckResponse.builder()
                .ip(ip)
                .blocked(false)
                .build();
    }

    @Override
    public BlockedIpResponse blockIp(BlockRequest request) {
        log.error("FirewallClient fallback — could not block IP {}", request.getIp());
        return BlockedIpResponse.builder()
                .ip(request.getIp())
                .active(false)
                .build();
    }
}