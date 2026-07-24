package com.indicadorescredito.clientes.security;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.indicadorescredito.clientes.model.Papel;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class JwtServiceTest {

    private static final String SEGREDO_TESTE = "0123456789abcdef0123456789abcdef0123456789abcdef";

    private final JwtService jwtService = new JwtService(SEGREDO_TESTE, 60);

    @Test
    void geraTokenNaoVazio() {
        String token = jwtService.gerar(UUID.randomUUID(), Papel.ANALISTA);

        assertThat(token).isNotBlank();
    }

    @Test
    void validaEExtraiClaimsDoTokenGerado() {
        UUID usuarioId = UUID.randomUUID();
        String token = jwtService.gerar(usuarioId, Papel.ADMIN);

        Claims claims = jwtService.validarEExtrairClaims(token);

        assertThat(claims.getSubject()).isEqualTo(usuarioId.toString());
        assertThat(claims.get("papel", String.class)).isEqualTo("ADMIN");
        assertThat(claims.getExpiration()).isAfter(claims.getIssuedAt());
    }

    @Test
    void rejeitaTokenExpirado() {
        JwtService servicoComExpiracaoNoPassado = new JwtService(SEGREDO_TESTE, -1);
        String token = servicoComExpiracaoNoPassado.gerar(UUID.randomUUID(), Papel.ANALISTA);

        assertThatThrownBy(() -> jwtService.validarEExtrairClaims(token))
                .isInstanceOf(JwtException.class);
    }

    @Test
    void rejeitaTokenComAssinaturaDeOutroSegredo() {
        JwtService outroServico = new JwtService("outro-segredo-completamente-diferente-1234567890", 60);
        String token = outroServico.gerar(UUID.randomUUID(), Papel.ANALISTA);

        assertThatThrownBy(() -> jwtService.validarEExtrairClaims(token))
                .isInstanceOf(JwtException.class);
    }

    @Test
    void rejeitaTokenMalformado() {
        assertThatThrownBy(() -> jwtService.validarEExtrairClaims("isto-nao-e-um-jwt"))
                .isInstanceOf(JwtException.class);
    }
}
