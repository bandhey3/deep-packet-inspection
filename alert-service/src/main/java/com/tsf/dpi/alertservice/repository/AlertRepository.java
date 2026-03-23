package com.tsf.dpi.alertservice.repository;

import com.tsf.dpi.alertservice.entity.Alert;
import com.tsf.dpi.common.enums.Severity;
import com.tsf.dpi.common.enums.ThreatType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface AlertRepository extends JpaRepository<Alert, Long> {

    Optional<Alert> findByAlertId(UUID alertId);

    // duplicate prevention — don't save same alertId twice
    boolean existsByAlertId(UUID alertId);

    // REST query filters
    List<Alert> findBySeverityOrderByDetectedAtDesc(Severity severity);
    List<Alert> findByThreatTypeOrderByDetectedAtDesc(ThreatType threatType);
    List<Alert> findBySourceIpOrderByDetectedAtDesc(String sourceIp);
    List<Alert> findByDetectedAtBetweenOrderByDetectedAtDesc(
            LocalDateTime from, LocalDateTime to);

    // notification job — find HIGH/CRITICAL alerts not yet emailed
    List<Alert> findBySeverityInAndNotifiedFalse(List<Severity> severities);
}