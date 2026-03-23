package com.tsf.dpi.firewallservice.service;

import com.tsf.dpi.common.exception.ResourceNotFoundException;
import com.tsf.dpi.common.exception.ValidationException;
import com.tsf.dpi.firewallservice.dto.BlockRequest;
import com.tsf.dpi.firewallservice.entity.BlockedIp;
import com.tsf.dpi.firewallservice.repository.BlockedIpRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.Optional;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class FirewallServiceTest {

    @Mock
    BlockedIpRepository blockedIpRepository;
    @InjectMocks FirewallService firewallService;

    // ── checkIp ───────────────────────────────────────────────────────────────

    @Test
    void checkIp_returnsBlocked_whenActiveBlockExists() {
        var block = BlockedIp.builder()
                .ip("1.2.3.4").reason("DDoS").blockedBy("dpi-engine").active(true).build();

        when(blockedIpRepository.findActiveByIp(eq("1.2.3.4"), any(LocalDateTime.class)))
                .thenReturn(Optional.of(block));

        var response = firewallService.checkIp("1.2.3.4");

        assertThat(response.isBlocked()).isTrue();
        assertThat(response.getIp()).isEqualTo("1.2.3.4");
        assertThat(response.getReason()).isEqualTo("DDoS");
    }

    @Test
    void checkIp_returnsNotBlocked_whenNoActiveBlock() {
        when(blockedIpRepository.findActiveByIp(eq("9.9.9.9"), any(LocalDateTime.class)))
                .thenReturn(Optional.empty());

        var response = firewallService.checkIp("9.9.9.9");

        assertThat(response.isBlocked()).isFalse();
        assertThat(response.getReason()).isNull();
    }

    // ── blockIp ───────────────────────────────────────────────────────────────

    @Test
    void blockIp_savesNewBlock_whenIpNotPreviouslyBlocked() {
        when(blockedIpRepository.findByIp("5.5.5.5")).thenReturn(Optional.empty());

        var saved = BlockedIp.builder()
                .id(1L).ip("5.5.5.5").reason("Port scan")
                .blockedBy("dpi-engine").active(true).build();
        when(blockedIpRepository.save(any(BlockedIp.class))).thenReturn(saved);

        var request = BlockRequest.builder()
                .ip("5.5.5.5").reason("Port scan").blockedBy("dpi-engine").build();

        var response = firewallService.blockIp(request);

        assertThat(response.getIp()).isEqualTo("5.5.5.5");
        assertThat(response.isActive()).isTrue();
        verify(blockedIpRepository).save(any(BlockedIp.class));
    }

    @Test
    void blockIp_throwsValidation_whenIpAlreadyActivelyBlocked() {
        var existing = BlockedIp.builder()
                .ip("6.6.6.6").reason("existing").blockedBy("system").active(true).build();
        when(blockedIpRepository.findByIp("6.6.6.6")).thenReturn(Optional.of(existing));

        var request = BlockRequest.builder()
                .ip("6.6.6.6").reason("new reason").blockedBy("dpi-engine").build();

        assertThatThrownBy(() -> firewallService.blockIp(request))
                .isInstanceOf(ValidationException.class)
                .hasMessageContaining("already blocked");
    }

    // ── unblockIp ─────────────────────────────────────────────────────────────

    @Test
    void unblockIp_deactivatesBlock() {
        var block = BlockedIp.builder()
                .id(1L).ip("7.7.7.7").reason("test").blockedBy("system").active(true).build();
        when(blockedIpRepository.findByIp("7.7.7.7")).thenReturn(Optional.of(block));
        when(blockedIpRepository.save(any())).thenReturn(block);

        firewallService.unblockIp("7.7.7.7");

        assertThat(block.isActive()).isFalse();
        verify(blockedIpRepository).save(block);
    }

    @Test
    void unblockIp_throwsNotFound_whenIpNeverBlocked() {
        when(blockedIpRepository.findByIp("8.8.8.8")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> firewallService.unblockIp("8.8.8.8"))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("BlockedIp");
    }

    @Test
    void unblockIp_throwsValidation_whenIpAlreadyInactive() {
        var inactive = BlockedIp.builder()
                .ip("9.9.9.9").reason("old").blockedBy("system").active(false).build();
        when(blockedIpRepository.findByIp("9.9.9.9")).thenReturn(Optional.of(inactive));

        assertThatThrownBy(() -> firewallService.unblockIp("9.9.9.9"))
                .isInstanceOf(ValidationException.class)
                .hasMessageContaining("not currently blocked");
    }

    // ── cleanupExpiredBlocks ──────────────────────────────────────────────────

    @Test
    void cleanupExpiredBlocks_callsRepositoryWithCurrentTime() {
        when(blockedIpRepository.deactivateExpiredBlocks(any(LocalDateTime.class)))
                .thenReturn(3);

        firewallService.cleanupExpiredBlocks();

        verify(blockedIpRepository).deactivateExpiredBlocks(any(LocalDateTime.class));
    }
}