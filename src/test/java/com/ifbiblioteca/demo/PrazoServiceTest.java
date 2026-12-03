package com.ifbiblioteca.demo;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.ifbiblioteca.demo.circulacao.PrazoService;
import com.ifbiblioteca.demo.config.BibliotecaProperties;

class PrazoServiceTest {

    private final ZoneId sp = ZoneId.of("America/Sao_Paulo");
    private final PrazoService prazos = new PrazoService(Clock.system(sp),
            new BibliotecaProperties(List.of(), "America/Sao_Paulo", "18:00", 24));

    @Test
    void vencimentoNoFimDoExpediente() {
        Instant inicio = Instant.parse("2026-03-10T23:30:00Z"); // 20:30 em SP, dia 10
        Instant v = prazos.vencimento(inicio, 7);
        assertThat(v.atZone(sp).toString()).startsWith("2026-03-17T18:00");
    }

    @Test
    void diasDeAtraso() {
        Instant venc = Instant.parse("2026-03-17T21:00:00Z"); // 18:00 SP
        assertThat(prazos.diasAtraso(venc, venc)).isZero();
        assertThat(prazos.diasAtraso(venc, Instant.parse("2026-03-17T22:00:00Z"))).isEqualTo(1); // mesmo dia
        assertThat(prazos.diasAtraso(venc, Instant.parse("2026-03-20T13:00:00Z"))).isEqualTo(3);
    }
}
