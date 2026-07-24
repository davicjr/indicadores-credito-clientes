package com.indicadorescredito.clientes.security;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.indicadorescredito.clientes.exception.ErroResponse;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

/** Stateless (sem sessão, sem cookie de sessão -> sem CSRF a proteger). /auth/login e
 * /actuator/health são os únicos endpoints públicos (health sustenta o HEALTHCHECK do
 * Dockerfile e o healthcheck do compose — não pode depender de token; show-details fica no
 * default "never", então anônimo só vê status agregado, nunca detalhe de componente interno);
 * /usuarios/me e /usuarios/me/senha exigem só estar autenticado (qualquer papel mexe no próprio
 * perfil); o resto de /usuarios exige ROLE_ADMIN; POST /clientes/recalcular-scores também exige
 * ROLE_ADMIN (bulk action sobre toda a carteira ativa); tudo mais só exige estar autenticado.
 * Rejeição do filtro (401/403) devolve o mesmo ErroResponse do resto da API — sem isso, a
 * camada de segurança teria um formato de erro diferente do GlobalExceptionHandler bem no
 * ponto que mais importa. */
@Configuration
public class SecurityConfig {

    private final JwtAuthenticationFilter jwtAuthenticationFilter;
    private final ObjectMapper objectMapper;

    public SecurityConfig(JwtAuthenticationFilter jwtAuthenticationFilter, ObjectMapper objectMapper) {
        this.jwtAuthenticationFilter = jwtAuthenticationFilter;
        this.objectMapper = objectMapper;
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        http.csrf(AbstractHttpConfigurer::disable)
                .sessionManagement(sm -> sm.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers(HttpMethod.POST, "/auth/login").permitAll()
                        .requestMatchers("/actuator/health").permitAll()
                        .requestMatchers("/usuarios/me", "/usuarios/me/senha").authenticated()
                        .requestMatchers("/usuarios/**").hasRole("ADMIN")
                        // Bulk action sobre toda a carteira ativa — blast radius de admin, não
                        // de operação por registro (diferente do resto de /clientes/**, que só
                        // exige estar autenticado).
                        .requestMatchers(HttpMethod.POST, "/clientes/recalcular-scores").hasRole("ADMIN")
                        .anyRequest().authenticated())
                .exceptionHandling(eh -> eh
                        .authenticationEntryPoint((request, response, ex) ->
                                escreverErro(response, 401, "nao_autenticado", "autenticação necessária"))
                        .accessDeniedHandler((request, response, ex) ->
                                escreverErro(response, 403, "acesso_negado", "sem permissão pra este recurso")))
                .addFilterBefore(jwtAuthenticationFilter, UsernamePasswordAuthenticationFilter.class);
        return http.build();
    }

    private void escreverErro(HttpServletResponse response, int status, String erro, String mensagem)
            throws IOException {
        response.setStatus(status);
        // charset explícito: sem isso, getWriter() cai no encoding padrão da plataforma (não
        // UTF-8) e acentos saem corrompidos — achado real testando contra o serviço de verdade.
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.setCharacterEncoding(StandardCharsets.UTF_8.name());
        response.getWriter().write(objectMapper.writeValueAsString(ErroResponse.semCampos(status, erro, mensagem)));
    }
}
