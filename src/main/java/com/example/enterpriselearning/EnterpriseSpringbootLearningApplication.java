package com.example.enterpriselearning;

import com.example.enterpriselearning.config.FeatureFlagsProperties;
import com.example.enterpriselearning.config.IntegrationClientProperties;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.scheduling.annotation.EnableAsync;

@SpringBootApplication
@EnableAsync
@EnableConfigurationProperties({FeatureFlagsProperties.class, IntegrationClientProperties.class})
public class EnterpriseSpringbootLearningApplication {

    public static void main(String[] args) {
        SpringApplication.run(EnterpriseSpringbootLearningApplication.class, args);
    }
}

