package com.ifbiblioteca.demo.usuario;

import java.io.IOException;
import java.util.UUID;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.web.filter.OncePerRequestFilter;

import com.ifbiblioteca.demo.config.JsonErro;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

/** Depois da validacao do JWT, garante o espelho local do usuario (id = sub). Nao e um @Component de proposito. */
public class UsuarioSyncFilter extends OncePerRequestFilter {

    private final UsuarioSyncService sync;

    public UsuarioSyncFilter(UsuarioSyncService sync) {
        this.sync = sync;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest req, HttpServletResponse resp, FilterChain chain)
            throws ServletException, IOException {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth instanceof JwtAuthenticationToken jwtAuth) {
            var jwt = jwtAuth.getToken();
            UUID id;
            try {
                id = UUID.fromString(jwt.getSubject());
            } catch (RuntimeException e) {
                SecurityContextHolder.clearContext();
                JsonErro.escrever(resp, 401, "Token sem identificador de usuário válido.");
                return;
            }
            sync.sincronizar(id, jwt.getClaimAsString("nome"), jwt.getClaimAsString("cpf"),
                    Perfil.deClaim(jwt.getClaimAsString("perfil")));
        }
        chain.doFilter(req, resp);
    }
}
