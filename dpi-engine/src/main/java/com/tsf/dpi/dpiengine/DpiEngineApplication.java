package com.tsf.dpi.dpiengine;

import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.client.discovery.EnableDiscoveryClient;
import org.springframework.cloud.openfeign.EnableFeignClients;
import org.springframework.context.annotation.Bean;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.scheduling.annotation.EnableAsync;

@SpringBootApplication(scanBasePackages = "com.tsf.dpi")
@EnableDiscoveryClient
@EnableFeignClients(basePackages = "com.tsf.dpi.dpiengine.client")
@EnableAsync
public class DpiEngineApplication {

    public static void main(String[] args) {
        SpringApplication.run(DpiEngineApplication.class, args);
    }

    @Bean
    public ApplicationRunner kafkaWarmup(KafkaTemplate<String, Object> kafkaTemplate) {
        return args -> {
            // touch the producer so it initializes before first request
            kafkaTemplate.getProducerFactory().createProducer().close();
        };
    }

}
