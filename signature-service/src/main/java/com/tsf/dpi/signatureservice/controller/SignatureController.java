package com.tsf.dpi.signatureservice.controller;

import com.tsf.dpi.common.enums.ThreatType;
import com.tsf.dpi.signatureservice.dto.SignatureMatchRequest;
import com.tsf.dpi.signatureservice.dto.SignatureMatchResponse;
import com.tsf.dpi.signatureservice.dto.SignatureRuleRequest;
import com.tsf.dpi.signatureservice.dto.SignatureRuleResponse;
import com.tsf.dpi.signatureservice.service.SignatureService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Slf4j
@RestController
@RequestMapping("/api/signatures")
@RequiredArgsConstructor
public class SignatureController {

    private final SignatureService signatureService;

    // ── Called by dpi-engine via Feign ────────────────────────────────────────

    @PostMapping("/match")
    public ResponseEntity<SignatureMatchResponse> match(
            @Valid @RequestBody SignatureMatchRequest request) {
        log.debug("POST /api/signatures/match");
        return ResponseEntity.ok(signatureService.match(request));
    }

    // ── Rule management ───────────────────────────────────────────────────────

    @GetMapping
    public ResponseEntity<List<SignatureRuleResponse>> getAllRules(
            @RequestParam(required = false) ThreatType threatType) {
        if (threatType != null) {
            return ResponseEntity.ok(signatureService.getRulesByThreatType(threatType));
        }
        return ResponseEntity.ok(signatureService.getAllRules());
    }

    @GetMapping("/{id}")
    public ResponseEntity<SignatureRuleResponse> getRuleById(@PathVariable Long id) {
        return ResponseEntity.ok(signatureService.getRuleById(id));
    }

    @PostMapping
    public ResponseEntity<SignatureRuleResponse> createRule(
            @Valid @RequestBody SignatureRuleRequest request) {
        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(signatureService.createRule(request));
    }

    @PutMapping("/{id}")
    public ResponseEntity<SignatureRuleResponse> updateRule(
            @PathVariable Long id,
            @Valid @RequestBody SignatureRuleRequest request) {
        return ResponseEntity.ok(signatureService.updateRule(id, request));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteRule(@PathVariable Long id) {
        signatureService.deleteRule(id);
        return ResponseEntity.noContent().build();
    }

    @PatchMapping("/{id}/toggle")
    public ResponseEntity<SignatureRuleResponse> toggleActive(@PathVariable Long id) {
        return ResponseEntity.ok(signatureService.toggleActive(id));
    }
}