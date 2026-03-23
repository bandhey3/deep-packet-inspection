package com.tsf.dpi.integrationtests;

import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.autoconfigure.jdbc.DataSourceAutoConfiguration;
import org.springframework.boot.autoconfigure.kafka.KafkaAutoConfiguration;

@SpringBootApplication(
        scanBasePackages = "com.tsf.dpi.integrationtests",
        exclude = {
                DataSourceAutoConfiguration.class,
                KafkaAutoConfiguration.class
        }
)
public class IntegrationTestsApplication {
}
