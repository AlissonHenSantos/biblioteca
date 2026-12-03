package com.ifbiblioteca.demo.config;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;

@Configuration
@EnableScheduling
@ConditionalOnProperty(name = "biblioteca.jobs.habilitados", havingValue = "true", matchIfMissing = true)
public class JobsConfig {
}
