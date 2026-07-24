package com.indicadorescredito.clientes.security;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.List;
import org.springframework.http.HttpHeaders;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

/** Extrai o Bearer token, valida e popula o SecurityContext direto das claims — sem consultar o
 * banco de novo a cada request (o JWT já carrega o que precisa, assinatura garante integridade).
 * Token ausente/inválido/expirado apenas segue sem autenticar — quem barra com 401 é a regra de
 * autorização do SecurityConfig, não este filtro. */
@Component
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    private static final String PREFIXO_BEARER = "Bearer ";
    private static final String CLAIM_PAPEL = "papel";

    private final JwtService jwtService;

    public JwtAuthenticationFilter(JwtService jwtService) {
        this.jwtService = jwtService;
    }

    @Override
    protected void doFilterInternal(
            HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
            throws ServletException, IOException {
        String header = request.getHeader(HttpHeaders.AUTHORIZATION);
        if (header != null && header.startsWith(PREFIXO_BEARER)) {
            autenticarSePossivel(header.substring(PREFIXO_BEARER.length()));
        }
        filterChain.doFilter(request, response);
    }

    private void autenticarSePossivel(String token) {
        try {
            Claims claims = jwtService.validarEExtrairClaims(token);
            String papel = claims.get(CLAIM_PAPEL, String.class);
            var authority = new SimpleGrantedAuthority("ROLE_" + papel);
            var authentication =
                    new UsernamePasswordAuthenticationToken(claims.getSubject(), null, List.of(authority));
            SecurityContextHolder.getContext().setAuthentication(authentication);
        } catch (JwtException ignored) {
            SecurityContextHolder.clearContext();
        }
    }
}
