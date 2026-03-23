package com.tsf.dpi.signatureservice.repository;

import com.tsf.dpi.common.enums.Severity;
import com.tsf.dpi.common.enums.ThreatType;
import com.tsf.dpi.signatureservice.entity.SignatureRule;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest
@Testcontainers
class SignatureRepositoryIT {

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
    SignatureRepository signatureRepository;

    @BeforeEach
    void setUp() {
        signatureRepository.deleteAll();
        signatureRepository.saveAll(List.of(
                SignatureRule.builder().name("SQL Rule")
                        .pattern("select").threatType(ThreatType.SQL_INJECTION)
                        .severity(Severity.HIGH).active(true).build(),
                SignatureRule.builder().name("XSS Rule")
                        .pattern("<script>").threatType(ThreatType.XSS)
                        .severity(Severity.MEDIUM).active(true).build(),
                SignatureRule.builder().name("Inactive Rule")
                        .pattern("drop table").threatType(ThreatType.SQL_INJECTION)
                        .severity(Severity.CRITICAL).active(false).build()
        ));
    }

    @Test
    void findByActiveTrue_returnsOnlyActiveRules() {
        List<SignatureRule> active = signatureRepository.findByActiveTrue();
        assertThat(active).hasSize(2);
        assertThat(active).allMatch(SignatureRule::isActive);
    }

    @Test
    void findByActiveFalse_returnsInactiveRules() {
        List<SignatureRule> inactive = signatureRepository.findByActiveFalse();
        assertThat(inactive).hasSize(1);
        assertThat(inactive.get(0).getName()).isEqualTo("Inactive Rule");
    }

    @Test
    void findByThreatType_returnsMatchingRules() {
        List<SignatureRule> sqlRules = signatureRepository.findByThreatType(ThreatType.SQL_INJECTION);
        assertThat(sqlRules).hasSize(2);
    }

    @Test
    void existsByName_returnsTrueForExistingRule() {
        assertThat(signatureRepository.existsByName("SQL Rule")).isTrue();
        assertThat(signatureRepository.existsByName("nonexistent")).isFalse();
    }

    @Test
    void findByActiveTrueAndProtocol_returnsProtocolFilteredRules() {
        signatureRepository.save(
                SignatureRule.builder().name("HTTP Rule")
                        .pattern("GET /admin").threatType(ThreatType.PATH_TRAVERSAL)
                        .severity(Severity.MEDIUM).protocol("HTTP").active(true).build()
        );

        List<SignatureRule> httpRules =
                signatureRepository.findByActiveTrueAndProtocol("HTTP");

        assertThat(httpRules).hasSize(1);
        assertThat(httpRules.get(0).getName()).isEqualTo("HTTP Rule");
    }
}