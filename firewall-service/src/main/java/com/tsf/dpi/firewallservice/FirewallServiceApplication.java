package com.tsf.dpi.firewallservice;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.client.discovery.EnableDiscoveryClient;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication(scanBasePackages = "com.tsf.dpi")
@EnableDiscoveryClient
@EnableScheduling
public class FirewallServiceApplication {

    public static void main(String[] args) {
        SpringApplication.run(FirewallServiceApplication.class, args);
    }
}