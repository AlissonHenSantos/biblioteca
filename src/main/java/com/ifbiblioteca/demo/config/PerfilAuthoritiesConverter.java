package com.ifbiblioteca.demo.config;

import java.util.Collection;
import java.util.List;

import org.springframework.core.convert.converter.Converter;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;

import com.ifbiblioteca.demo.usuario.Perfil;

/** Converte a claim "perfil" do token do auth em ROLE_&lt;PERFIL&gt;. Token sem perfil valido fica sem papel. */
public class PerfilAuthoritiesConverter implements Converter<Jwt, Collection<GrantedAuthority>> {

    @Override
    public Collection<GrantedAuthority> convert(Jwt jwt) {
        Perfil perfil = Perfil.deClaim(jwt.getClaimAsString("perfil"));
        if (perfil == null) {
            return List.of();
        }
        return List.of(new SimpleGrantedAuthority("ROLE_" + perfil.name()));
    }
}
