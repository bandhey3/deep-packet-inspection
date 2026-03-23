package com.tsf.dpi.auditservice.service;

import com.tsf.dpi.auditservice.repository.AuditRepository;
import com.tsf.dpi.common.dto.AuditEvent;
import com.tsf.dpi.common.enums.ActionType;
import com.tsf.dpi.common.exception.ResourceNotFoundException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AuditServiceTest {

    @Mock
    AuditRepository auditRepository;
    @InjectMocks AuditService auditService;

    @Test
    void save_persistsAuditLog_whenEventIdIsNew() {
        UUID eventId = UUID.randomUUID();
        when(auditRepository.existsByEventId(eventId)).thenReturn(false);

        auditService.save(buildEvent(eventId));

        verify(auditRepository).save(any());
    }

    @Test
    void save_skips_whenEventIdAlreadyExists() {
        UUID eventId = UUID.randomUUID();
        when(auditRepository.existsByEventId(eventId)).thenReturn(true);

        auditService.save(buildEvent(eventId));

        verify(auditRepository, never()).save(any());
    }

    @Test
    void getById_throwsNotFound_whenLogDoesNotExist() {
        when(auditRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> auditService.getById(99L))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("AuditLog");
    }

    private AuditEvent buildEvent(UUID eventId) {
        return AuditEvent.builder()
                .eventId(eventId)
                .entityType("PACKET")
                .entityId("1.2.3.4:54321")
                .actionType(ActionType.BLOCK)
                .timestamp(LocalDateTime.now())
                .description("SQL injection blocked")
                .sourceService("dpi-engine")
                .build();
    }
}