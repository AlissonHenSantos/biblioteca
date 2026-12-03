package com.ifbiblioteca.demo.config;

import java.time.LocalTime;
import java.time.ZoneId;
import java.util.List;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties("biblioteca")
public record BibliotecaProperties(
        List<String> corsOrigens,
        String fuso,
        String fimExpediente,
        Integer avisoVencimentoHoras) {

    public BibliotecaProperties {
        corsOrigens = corsOrigens == null ? List.of()
                : corsOrigens.stream().map(String::trim).filter(s -> !s.isEmpty()).toList();
        fuso = fuso == null || fuso.isBlank() ? "America/Sao_Paulo" : fuso;
        fimExpediente = fimExpediente == null || fimExpediente.isBlank() ? "18:00" : fimExpediente;
        avisoVencimentoHoras = avisoVencimentoHoras == null ? 24 : avisoVencimentoHoras;
    }

    public ZoneId zona() {
        return ZoneId.of(fuso);
    }

    public LocalTime horaFimExpediente() {
        return LocalTime.parse(fimExpediente);
    }
}
