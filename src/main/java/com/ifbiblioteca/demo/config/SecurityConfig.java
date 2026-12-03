package com.ifbiblioteca.demo.config;

import java.util.ArrayList;
import java.util.List;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.oauth2.server.resource.web.authentication.BearerTokenAuthenticationFilter;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.access.AccessDeniedHandler;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import com.ifbiblioteca.demo.usuario.UsuarioSyncFilter;
import com.ifbiblioteca.demo.usuario.UsuarioSyncService;

@Configuration
public class SecurityConfig {

    static final String SERVIDOR = "SERVIDOR";
    static final String ADMIN = "ADMINISTRADOR";

    @Bean
    SecurityFilterChain filterChain(HttpSecurity http, UsuarioSyncService usuarioSync) throws Exception {
        AuthenticationEntryPoint naoAutenticado = (req, resp, ex) ->
                JsonErro.escrever(resp, 401, "Autenticação necessária.");
        AccessDeniedHandler semPermissao = (req, resp, ex) ->
                JsonErro.escrever(resp, 403, "Seu perfil não tem acesso a esta ação.");

        JwtAuthenticationConverter jwtConverter = new JwtAuthenticationConverter();
        jwtConverter.setJwtGrantedAuthoritiesConverter(new PerfilAuthoritiesConverter());

        http.csrf(c -> c.disable())
                .cors(Customizer.withDefaults())
                .httpBasic(b -> b.disable())
                .formLogin(f -> f.disable())
                .logout(l -> l.disable())
                .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(a -> a
                        .requestMatchers(HttpMethod.OPTIONS, "/**").permitAll()
                        .requestMatchers("/health", "/config", "/error", "/", "/index.html", "/favicon.ico",
                                "/static/**", "/css/**", "/js/**", "/img/**").permitAll()
                        // leitor (qualquer autenticado)
                        .requestMatchers("/livros/*/fila").authenticated()
                        .requestMatchers(HttpMethod.GET, "/livros", "/livros/*", "/categorias", "/categorias/*").authenticated()
                        .requestMatchers(HttpMethod.POST, "/solicitacoes").authenticated()
                        .requestMatchers(HttpMethod.DELETE, "/solicitacoes/*").authenticated()
                        .requestMatchers(HttpMethod.POST, "/emprestimos/*/renovacao").authenticated()
                        .requestMatchers("/meus/**").authenticated()
                        // configuracao do modulo
                        .requestMatchers(HttpMethod.GET, "/politicas", "/politicas/*").hasAnyRole(SERVIDOR, ADMIN)
                        .requestMatchers("/politicas", "/politicas/**").hasRole(ADMIN)
                        // balcao e gestao do acervo
                        .requestMatchers("/livros/**", "/exemplares/**", "/categorias/**", "/solicitacoes/**",
                                "/balcao/**", "/emprestimos/**", "/usuarios/**", "/penalidades/**",
                                "/relatorios/**", "/dashboard", "/auditoria/**").hasAnyRole(SERVIDOR, ADMIN)
                        .anyRequest().authenticated())
                .oauth2ResourceServer(o -> o
                        .jwt(j -> j.jwtAuthenticationConverter(jwtConverter))
                        .authenticationEntryPoint(naoAutenticado)
                        .accessDeniedHandler(semPermissao))
                .exceptionHandling(e -> e
                        .authenticationEntryPoint(naoAutenticado)
                        .accessDeniedHandler(semPermissao))
                .addFilterAfter(new UsuarioSyncFilter(usuarioSync), BearerTokenAuthenticationFilter.class);
        return http.build();
    }

    @Bean
    CorsConfigurationSource corsConfigurationSource(BibliotecaProperties props) {
        CorsConfiguration cfg = new CorsConfiguration();
        List<String> origens = new ArrayList<>(props.corsOrigens());
        origens.add("http://localhost:*");
        origens.add("http://127.0.0.1:*");
        cfg.setAllowedOriginPatterns(origens);
        cfg.setAllowedMethods(List.of("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS"));
        cfg.setAllowedHeaders(List.of("Authorization", "Content-Type", RequestIdFilter.HEADER));
        cfg.setExposedHeaders(List.of(RequestIdFilter.HEADER, "Content-Disposition"));
        cfg.setMaxAge(3600L);
        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", cfg);
        return source;
    }
}
