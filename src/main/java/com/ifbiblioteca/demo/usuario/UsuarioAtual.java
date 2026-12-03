package com.ifbiblioteca.demo.usuario;

import java.util.UUID;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.stereotype.Component;

import com.ifbiblioteca.demo.comum.ApiException;

import org.springframework.http.HttpStatus;

/** Acesso ao usuario do token na requisicao corrente. */
@Component
public class UsuarioAtual {

    private JwtAuthenticationToken token() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth instanceof JwtAuthenticationToken t) {
            return t;
        }
        throw new ApiException(HttpStatus.UNAUTHORIZED, "Autenticação necessária.");
    }

    public UUID id() {
        return UUID.fromString(token().getToken().getSubject());
    }

    public Perfil perfil() {
        return Perfil.deClaim(token().getToken().getClaimAsString("perfil"));
    }

    public boolean isBalcao() {
        return token().getAuthorities().stream().anyMatch(a ->
                a.getAuthority().equals("ROLE_SERVIDOR") || a.getAuthority().equals("ROLE_ADMINISTRADOR"));
    }
}
