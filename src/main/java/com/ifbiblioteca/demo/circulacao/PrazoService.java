package com.ifbiblioteca.demo.circulacao;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;

import org.springframework.stereotype.Service;

import com.ifbiblioteca.demo.config.BibliotecaProperties;

/** Datas e prazos no fuso America/Sao_Paulo; vencimento vale ate o fim do expediente (configuravel). */
@Service
public class PrazoService {

    private static final DateTimeFormatter FORMATO = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    private final Clock clock;
    private final BibliotecaProperties props;

    public PrazoService(Clock clock, BibliotecaProperties props) {
        this.clock = clock;
        this.props = props;
    }

    public Instant agora() {
        return clock.instant();
    }

    public ZoneId zona() {
        return props.zona();
    }

    public Instant vencimento(Instant inicio, int dias) {
        LocalDate dia = inicio.atZone(props.zona()).toLocalDate().plusDays(dias);
        return dia.atTime(props.horaFimExpediente()).atZone(props.zona()).toInstant();
    }

    /** Dias corridos de atraso; qualquer atraso no proprio dia conta como 1. */
    public long diasAtraso(Instant vencimento, Instant referencia) {
        if (!referencia.isAfter(vencimento)) {
            return 0;
        }
        LocalDate v = vencimento.atZone(props.zona()).toLocalDate();
        LocalDate r = referencia.atZone(props.zona()).toLocalDate();
        return Math.max(1, ChronoUnit.DAYS.between(v, r));
    }

    public Instant inicioDoDia(LocalDate dia) {
        return dia.atStartOfDay(props.zona()).toInstant();
    }

    public LocalDate hoje() {
        return LocalDate.now(clock.withZone(props.zona()));
    }

    public String formatar(Instant instante) {
        return FORMATO.format(instante.atZone(props.zona()));
    }
}
