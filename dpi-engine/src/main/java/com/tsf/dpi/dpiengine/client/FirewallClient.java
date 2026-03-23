package com.tsf.dpi.dpiengine.client;

import com.tsf.dpi.dpiengine.client.dto.BlockRequest;
import com.tsf.dpi.dpiengine.client.dto.BlockedIpResponse;
import com.tsf.dpi.dpiengine.client.dto.IpCheckResponse;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.*;

@FeignClient(name = "firewall-service", fallback = FirewallClientFallback.class)
public interface FirewallClient {

    @GetMapping("/api/firewall/check/{ip}")
    IpCheckResponse checkIp(@PathVariable("ip") String ip);

    @PostMapping("/api/firewall/block")
    BlockedIpResponse blockIp(@RequestBody BlockRequest request);
}