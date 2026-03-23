package com.tsf.dpi.signatureservice.repository;

import com.tsf.dpi.common.enums.ThreatType;
import com.tsf.dpi.signatureservice.entity.SignatureRule;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface SignatureRepository extends JpaRepository<SignatureRule, Long> {

    // dpi-engine calls — only active rules participate in matching
    List<SignatureRule> findByActiveTrue();

    // filter active rules by protocol (e.g. HTTP, TCP, UDP)
    List<SignatureRule> findByActiveTrueAndProtocol(String protocol);

    // admin queries
    List<SignatureRule> findByThreatType(ThreatType threatType);
    List<SignatureRule> findByActiveFalse();

    boolean existsByName(String name);
}