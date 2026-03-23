package com.tsf.dpi.dpiengine.client;

import com.tsf.dpi.dpiengine.client.dto.SignatureMatchRequest;
import com.tsf.dpi.dpiengine.client.dto.SignatureMatchResponse;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;

@FeignClient(name = "signature-service", fallback = SignatureClientFallback.class)
public interface SignatureClient {

    @PostMapping("/api/signatures/match")
    SignatureMatchResponse match(@RequestBody SignatureMatchRequest request);
}