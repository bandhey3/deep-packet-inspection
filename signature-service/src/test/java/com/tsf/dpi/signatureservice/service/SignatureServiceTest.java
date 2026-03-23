package com.tsf.dpi.signatureservice.service;

import com.tsf.dpi.common.enums.Severity;
import com.tsf.dpi.common.enums.ThreatType;
import com.tsf.dpi.common.exception.ResourceNotFoundException;
import com.tsf.dpi.common.exception.ValidationException;
import com.tsf.dpi.signatureservice.dto.SignatureMatchRequest;
import com.tsf.dpi.signatureservice.dto.SignatureRuleRequest;
import com.tsf.dpi.signatureservice.entity.SignatureRule;
import com.tsf.dpi.signatureservice.repository.SignatureRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class SignatureServiceTest {

    @Mock
    SignatureRepository signatureRepository;
    @InjectMocks SignatureService signatureService;

    // ── match ─────────────────────────────────────────────────────────────────

    @Test
    void match_returnsMatchedResponse_whenPayloadMatchesRule() {
        var rule = SignatureRule.builder()
                .id(1L)
                .name("SQL Injection Basic")
                .pattern("(select|union|insert|drop)\\s")
                .threatType(ThreatType.SQL_INJECTION)
                .severity(Severity.HIGH)
                .active(true)
                .build();

        when(signatureRepository.findByActiveTrue()).thenReturn(List.of(rule));

        var request = SignatureMatchRequest.builder()
                .payload("SELECT * FROM users WHERE 1=1")
                .build();

        var response = signatureService.match(request);

        assertThat(response.isMatched()).isTrue();
        assertThat(response.getThreatType()).isEqualTo(ThreatType.SQL_INJECTION);
        assertThat(response.getSeverity()).isEqualTo(Severity.HIGH);
        assertThat(response.getMatchedRuleName()).isEqualTo("SQL Injection Basic");
    }

    @Test
    void match_returnsClean_whenNoRuleMatches() {
        when(signatureRepository.findByActiveTrue()).thenReturn(List.of());

        var request = SignatureMatchRequest.builder()
                .payload("GET /index.html HTTP/1.1")
                .build();

        var response = signatureService.match(request);

        assertThat(response.isMatched()).isFalse();
        assertThat(response.getThreatType()).isEqualTo(ThreatType.CLEAN);
    }

    @Test
    void match_filtersActiveRulesByProtocol_whenProtocolProvided() {
        var request = SignatureMatchRequest.builder()
                .payload("some payload")
                .protocol("HTTP")
                .build();

        when(signatureRepository.findByActiveTrueAndProtocol("HTTP")).thenReturn(List.of());

        signatureService.match(request);

        verify(signatureRepository).findByActiveTrueAndProtocol("HTTP");
        verify(signatureRepository, never()).findByActiveTrue();
    }

    @Test
    void match_skipsRule_withInvalidRegex() {
        var badRule = SignatureRule.builder()
                .id(1L).name("bad rule").pattern("[invalid(")
                .threatType(ThreatType.XSS).severity(Severity.LOW).active(true).build();

        when(signatureRepository.findByActiveTrue()).thenReturn(List.of(badRule));

        var request = SignatureMatchRequest.builder().payload("any payload").build();

        // should not throw — bad regex is logged and skipped
        var response = signatureService.match(request);
        assertThat(response.isMatched()).isFalse();
    }

    // ── createRule ────────────────────────────────────────────────────────────

    @Test
    void createRule_throwsValidation_whenNameAlreadyExists() {
        when(signatureRepository.existsByName("SQL Injection Basic")).thenReturn(true);

        var request = SignatureRuleRequest.builder()
                .name("SQL Injection Basic")
                .pattern("select")
                .threatType(ThreatType.SQL_INJECTION)
                .severity(Severity.HIGH)
                .build();

        assertThatThrownBy(() -> signatureService.createRule(request))
                .isInstanceOf(ValidationException.class)
                .hasMessageContaining("already exists");
    }

    @Test
    void createRule_throwsValidation_whenPatternIsInvalidRegex() {
        when(signatureRepository.existsByName(any())).thenReturn(false);

        var request = SignatureRuleRequest.builder()
                .name("Bad Rule").pattern("[invalid(")
                .threatType(ThreatType.XSS).severity(Severity.LOW).build();

        assertThatThrownBy(() -> signatureService.createRule(request))
                .isInstanceOf(ValidationException.class)
                .hasMessageContaining("Invalid regex pattern");
    }

    // ── getRuleById ───────────────────────────────────────────────────────────

    @Test
    void getRuleById_throwsNotFound_whenRuleDoesNotExist() {
        when(signatureRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> signatureService.getRuleById(99L))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("SignatureRule");
    }
}