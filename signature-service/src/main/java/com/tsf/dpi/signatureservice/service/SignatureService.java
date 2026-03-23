package com.tsf.dpi.signatureservice.service;

import com.tsf.dpi.common.enums.ThreatType;
import com.tsf.dpi.common.exception.ResourceNotFoundException;
import com.tsf.dpi.common.exception.ValidationException;
import com.tsf.dpi.signatureservice.dto.SignatureMatchRequest;
import com.tsf.dpi.signatureservice.dto.SignatureMatchResponse;
import com.tsf.dpi.signatureservice.dto.SignatureRuleRequest;
import com.tsf.dpi.signatureservice.dto.SignatureRuleResponse;
import com.tsf.dpi.signatureservice.entity.SignatureRule;
import com.tsf.dpi.signatureservice.repository.SignatureRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.regex.Pattern;
import java.util.regex.PatternSyntaxException;

@Slf4j
@Service
@RequiredArgsConstructor
public class SignatureService {

    private final SignatureRepository signatureRepository;

    // ── Pattern matching ──────────────────────────────────────────────────────

    @Transactional(readOnly = true)
    public SignatureMatchResponse match(SignatureMatchRequest request) {
        log.debug("Matching payload against signatures — protocol: {}", request.getProtocol());

        List<SignatureRule> rules = request.getProtocol() != null
                ? signatureRepository.findByActiveTrueAndProtocol(request.getProtocol())
                : signatureRepository.findByActiveTrue();

        for (SignatureRule rule : rules) {
            try {
                if (Pattern.compile(rule.getPattern(), Pattern.CASE_INSENSITIVE)
                        .matcher(request.getPayload())
                        .find()) {

                    log.info("Signature match — rule: '{}', threatType: {}, severity: {}",
                            rule.getName(), rule.getThreatType(), rule.getSeverity());

                    return SignatureMatchResponse.builder()
                            .matched(true)
                            .threatType(rule.getThreatType())
                            .severity(rule.getSeverity())
                            .matchedRuleName(rule.getName())
                            .matchedPattern(rule.getPattern())
                            .build();
                }
            } catch (PatternSyntaxException e) {
                log.warn("Invalid regex in rule '{}': {}", rule.getName(), e.getMessage());
            }
        }

        log.debug("No signature match found for payload");
        return SignatureMatchResponse.builder()
                .matched(false)
                .threatType(ThreatType.CLEAN)
                .build();
    }

    // ── Rule management ───────────────────────────────────────────────────────

    @Transactional(readOnly = true)
    public List<SignatureRuleResponse> getAllRules() {
        return signatureRepository.findAll()
                .stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public SignatureRuleResponse getRuleById(Long id) {
        return toResponse(findById(id));
    }

    @Transactional(readOnly = true)
    public List<SignatureRuleResponse> getRulesByThreatType(ThreatType threatType) {
        return signatureRepository.findByThreatType(threatType)
                .stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional
    public SignatureRuleResponse createRule(SignatureRuleRequest request) {
        if (signatureRepository.existsByName(request.getName())) {
            throw new ValidationException(
                    "Signature rule with name '" + request.getName() + "' already exists");
        }
        validatePattern(request.getPattern());

        SignatureRule rule = SignatureRule.builder()
                .name(request.getName())
                .pattern(request.getPattern())
                .threatType(request.getThreatType())
                .severity(request.getSeverity())
                .protocol(request.getProtocol())
                .description(request.getDescription())
                .active(request.isActive())
                .build();

        SignatureRule saved = signatureRepository.save(rule);
        log.info("Created signature rule '{}' — threatType: {}", saved.getName(), saved.getThreatType());
        return toResponse(saved);
    }

    @Transactional
    public SignatureRuleResponse updateRule(Long id, SignatureRuleRequest request) {
        SignatureRule rule = findById(id);

        if (!rule.getName().equals(request.getName())
                && signatureRepository.existsByName(request.getName())) {
            throw new ValidationException(
                    "Signature rule with name '" + request.getName() + "' already exists");
        }
        validatePattern(request.getPattern());

        rule.setName(request.getName());
        rule.setPattern(request.getPattern());
        rule.setThreatType(request.getThreatType());
        rule.setSeverity(request.getSeverity());
        rule.setProtocol(request.getProtocol());
        rule.setDescription(request.getDescription());
        rule.setActive(request.isActive());

        log.info("Updated signature rule id={}", id);
        return toResponse(signatureRepository.save(rule));
    }

    @Transactional
    public void deleteRule(Long id) {
        SignatureRule rule = findById(id);
        signatureRepository.delete(rule);
        log.info("Deleted signature rule '{}' id={}", rule.getName(), id);
    }

    @Transactional
    public SignatureRuleResponse toggleActive(Long id) {
        SignatureRule rule = findById(id);
        rule.setActive(!rule.isActive());
        log.info("Rule '{}' id={} active={}", rule.getName(), id, rule.isActive());
        return toResponse(signatureRepository.save(rule));
    }

    // ── Private helpers ───────────────────────────────────────────────────────

    private SignatureRule findById(Long id) {
        return signatureRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("SignatureRule", "id", id));
    }

    private void validatePattern(String pattern) {
        try {
            Pattern.compile(pattern);
        } catch (PatternSyntaxException e) {
            throw new ValidationException("Invalid regex pattern: " + e.getMessage());
        }
    }

    private SignatureRuleResponse toResponse(SignatureRule rule) {
        return SignatureRuleResponse.builder()
                .id(rule.getId())
                .name(rule.getName())
                .pattern(rule.getPattern())
                .threatType(rule.getThreatType())
                .severity(rule.getSeverity())
                .protocol(rule.getProtocol())
                .description(rule.getDescription())
                .active(rule.isActive())
                .createdAt(rule.getCreatedAt())
                .updatedAt(rule.getUpdatedAt())
                .build();
    }
}