package com.tsf.dpi.signatureservice;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.client.discovery.EnableDiscoveryClient;

@SpringBootApplication(scanBasePackages = "com.tsf.dpi")
@EnableDiscoveryClient
public class SignatureServiceApplication {

    public static void main(String[] args) {
        SpringApplication.run(SignatureServiceApplication.class, args);
    }
}