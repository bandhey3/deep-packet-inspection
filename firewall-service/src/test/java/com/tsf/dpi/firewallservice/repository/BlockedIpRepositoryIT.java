package com.tsf.dpi.firewallservice.repository;

import com.tsf.dpi.firewallservice.entity.BlockedIp;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.time.LocalDateTime;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest
@Testcontainers
class BlockedIpRepositoryIT {

    @Container
    static PostgreSQLContainer<?> postgres =
            new PostgreSQLContainer<>("postgres:15");

    @DynamicPropertySource
    static void overrideProps(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url",      postgres::getJdbcUrl);
        registry.add("spring.datasource.username", postgres::getUsername);
        registry.add("spring.datasource.password", postgres::getPassword);
    }

    @Autowired
    BlockedIpRepository blockedIpRepository;

    @BeforeEach
    void setUp() {
        blockedIpRepository.deleteAll();
    }

    @Test
    void findActiveByIp_returnsBlock_whenActiveAndNotExpired() {
        blockedIpRepository.save(BlockedIp.builder()
                .ip("1.2.3.4").reason("DDoS").blockedBy("dpi-engine")
                .active(true).expiresAt(LocalDateTime.now().plusHours(1))
                .build());

        Optional<BlockedIp> result =
                blockedIpRepository.findActiveByIp("1.2.3.4", LocalDateTime.now());

        assertThat(result).isPresent();
        assertThat(result.get().getIp()).isEqualTo("1.2.3.4");
    }

    @Test
    void findActiveByIp_returnsEmpty_whenBlockExpired() {
        blockedIpRepository.save(BlockedIp.builder()
                .ip("2.2.2.2").reason("expired").blockedBy("dpi-engine")
                .active(true).expiresAt(LocalDateTime.now().minusHours(1))
                .build());

        Optional<BlockedIp> result =
                blockedIpRepository.findActiveByIp("2.2.2.2", LocalDateTime.now());

        assertThat(result).isEmpty();
    }

    @Test
    void findActiveByIp_returnsBlock_whenNoPermanentBlock() {
        blockedIpRepository.save(BlockedIp.builder()
                .ip("3.3.3.3").reason("permanent").blockedBy("admin")
                .active(true).expiresAt(null)
                .build());

        Optional<BlockedIp> result =
                blockedIpRepository.findActiveByIp("3.3.3.3", LocalDateTime.now());

        assertThat(result).isPresent();
    }

    @Test
    void findActiveByIp_returnsEmpty_whenBlockInactive() {
        blockedIpRepository.save(BlockedIp.builder()
                .ip("4.4.4.4").reason("unblocked").blockedBy("admin")
                .active(false)
                .build());

        Optional<BlockedIp> result =
                blockedIpRepository.findActiveByIp("4.4.4.4", LocalDateTime.now());

        assertThat(result).isEmpty();
    }

    @Test
    void deactivateExpiredBlocks_deactivatesOnlyExpiredRows() {
        blockedIpRepository.save(BlockedIp.builder()
                .ip("5.5.5.5").reason("expired").blockedBy("system")
                .active(true).expiresAt(LocalDateTime.now().minusMinutes(1))
                .build());
        blockedIpRepository.save(BlockedIp.builder()
                .ip("6.6.6.6").reason("not expired").blockedBy("system")
                .active(true).expiresAt(LocalDateTime.now().plusHours(2))
                .build());

        int count = blockedIpRepository.deactivateExpiredBlocks(LocalDateTime.now());

        assertThat(count).isEqualTo(1);
        assertThat(blockedIpRepository.findByIp("5.5.5.5").get().isActive()).isFalse();
        assertThat(blockedIpRepository.findByIp("6.6.6.6").get().isActive()).isTrue();
    }
}