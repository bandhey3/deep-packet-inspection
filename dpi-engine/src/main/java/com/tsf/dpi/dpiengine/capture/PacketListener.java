package com.tsf.dpi.dpiengine.capture;

import com.tsf.dpi.dpiengine.model.InspectionPacket;
import com.tsf.dpi.dpiengine.service.InspectionService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

@Slf4j
@Component
public class PacketListener {

    private final PacketMapper packetMapper;
    private final InspectionService inspectionService;

    // Virtual threads — each packet gets its own lightweight thread
    // no blocking risk even with many concurrent packets
    private final ExecutorService executor = Executors.newVirtualThreadPerTaskExecutor();

    public PacketListener(PacketMapper packetMapper,
                          InspectionService inspectionService) {
        this.packetMapper = packetMapper;
        this.inspectionService = inspectionService;
    }

    /**
     * Handle a raw packet with metadata.
     * Submits to virtual thread executor — non-blocking caller.
     *
     * @param srcIp    Source IP address
     * @param dstIp    Destination IP address
     * @param srcPort  Source port (nullable)
     * @param dstPort  Destination port (nullable)
     * @param protocol Protocol e.g. "TCP", "UDP", "HTTP"
     * @param payload  Raw packet payload bytes
     */
    public void handle(String srcIp,
                       String dstIp,
                       Integer srcPort,
                       Integer dstPort,
                       String protocol,
                       byte[] payload) {

        executor.submit(() -> {
            try {
                InspectionPacket packet = packetMapper.map(
                        srcIp, dstIp, srcPort, dstPort, protocol, payload);

                // FIX: was inspectPacket() — correct method name is inspect()
                inspectionService.inspect(packet);

            } catch (Exception e) {
                log.error("Failed to process packet from {} — {}", srcIp, e.getMessage(), e);
            }
        });
    }

    public void shutdownExecutor() {
        executor.shutdown();
    }
}