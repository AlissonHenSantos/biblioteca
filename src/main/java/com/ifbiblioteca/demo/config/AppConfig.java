package com.ifbiblioteca.demo.config;

import java.time.Clock;

import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
@EnableConfigurationProperties(BibliotecaProperties.class)
public class AppConfig {

    @Bean
    Clock clock(BibliotecaProperties props) {
        return Clock.system(props.zona());
    }
}
