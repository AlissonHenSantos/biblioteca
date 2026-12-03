package com.ifbiblioteca.demo.acervo;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

public interface ExemplarHistoricoRepository extends JpaRepository<ExemplarHistorico, Long> {
    List<ExemplarHistorico> findByExemplarIdOrderByQuandoDescIdDesc(Long exemplarId);
}
