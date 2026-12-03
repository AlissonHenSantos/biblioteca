package com.ifbiblioteca.demo.usuario;

import java.util.Optional;
import java.util.UUID;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import jakarta.persistence.LockModeType;

public interface UsuarioRepository extends JpaRepository<Usuario, UUID> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select u from Usuario u where u.id = :id")
    Optional<Usuario> findComTrava(@Param("id") UUID id);

    @Query("""
            select u from Usuario u
            where :busca = '' or lower(u.nome) like lower(concat('%', :busca, '%'))
                   or (:cpf <> '' and u.cpf like concat(:cpf, '%'))
            """)
    Page<Usuario> buscar(@Param("busca") String busca, @Param("cpf") String cpf, Pageable pageable);
}
