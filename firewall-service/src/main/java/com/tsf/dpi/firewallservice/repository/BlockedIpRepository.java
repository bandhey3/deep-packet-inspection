package com.tsf.dpi.firewallservice.repository;

import com.tsf.dpi.firewallservice.entity.BlockedIp;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public interface BlockedIpRepository extends JpaRepository<BlockedIp, Long> {

    Optional<BlockedIp> findByIp(String ip);

    // dpi-engine calls this to check if an IP is actively blocked
    // also checks expiry — expired blocks are treated as not blocked
    @Query("""
           SELECT b FROM BlockedIp b
           WHERE b.ip = :ip
             AND b.active = true
             AND (b.expiresAt IS NULL OR b.expiresAt > :now)
           """)
    Optional<BlockedIp> findActiveByIp(@Param("ip") String ip,
                                       @Param("now") LocalDateTime now);

    List<BlockedIp> findByActiveTrue();

    List<BlockedIp> findByActiveFalse();

    // cleanup job — deactivate all expired blocks in one query
    @Modifying
    @Query("""
           UPDATE BlockedIp b SET b.active = false
           WHERE b.active = true
             AND b.expiresAt IS NOT NULL
             AND b.expiresAt <= :now
           """)
    int deactivateExpiredBlocks(@Param("now") LocalDateTime now);

    boolean existsByIpAndActiveTrue(String ip);
}