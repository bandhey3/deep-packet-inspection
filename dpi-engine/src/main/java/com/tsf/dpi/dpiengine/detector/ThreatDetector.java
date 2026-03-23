package com.tsf.dpi.dpiengine.detector;

import com.tsf.dpi.dpiengine.model.InspectionPacket;
import com.tsf.dpi.dpiengine.model.InspectionResult;

/**
 * All detectors implement this interface.
 * InspectionService iterates detectors in priority order —
 * first positive match wins and stops the chain.
 */
public interface ThreatDetector {

    /**
     * Analyse the packet and return a result.
     * Return InspectionResult.clean() if no threat found.
     */
    InspectionResult detect(InspectionPacket packet);

    /**
     * Lower = higher priority. Detectors run in ascending order.
     * Example: InjectionDetector=1, NetworkDetector=2, BehavioralDetector=3
     */
    int getPriority();
}