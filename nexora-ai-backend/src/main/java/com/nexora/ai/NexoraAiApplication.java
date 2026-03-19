package com.nexora.ai;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.data.jpa.repository.config.EnableJpaAuditing;

import org.springframework.boot.autoconfigure.domain.EntityScan;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;

@SpringBootApplication
@EnableJpaAuditing
@EnableJpaRepositories(basePackages = "com.nexora.ai.repository")
@EntityScan(basePackages = "com.nexora.ai.entity")
public class NexoraAiApplication {

    public static void main(String[] args) {
        SpringApplication.run(NexoraAiApplication.class, args);
    }
}
