package com.ifbiblioteca.demo.comum;

import java.util.List;
import java.util.function.Function;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

/** Resposta paginada estavel (RNF08: tamanho maximo 100). */
public record Pagina<T>(List<T> conteudo, int pagina, int tamanho, long totalElementos, int totalPaginas) {

    public static final int TAMANHO_MAXIMO = 100;

    public static <E, T> Pagina<T> de(Page<E> page, Function<E, T> mapper) {
        return new Pagina<>(page.getContent().stream().map(mapper).toList(), page.getNumber(), page.getSize(),
                page.getTotalElements(), page.getTotalPages());
    }

    public static Pageable pageable(int pagina, int tamanho, Sort sort) {
        int p = Math.max(0, pagina);
        int t = Math.min(TAMANHO_MAXIMO, Math.max(1, tamanho));
        return PageRequest.of(p, t, sort);
    }
}
