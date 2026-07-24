package com.indicadorescredito.clientes.security;

import com.indicadorescredito.clientes.model.Papel;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.util.Date;
import java.util.UUID;
import javax.crypto.SecretKey;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

/** Emite e valida JWT (HS256) — claims mínimas do contrato (sub, papel, iat, exp). Chave
 * simétrica compartilhada via .env, nunca commitada (ver /davi-core:gen-env). */
@Service
public class JwtService {

    private static final String CLAIM_PAPEL = "papel";

    private final SecretKey chave;
    private final Duration expiracao;

    public JwtService(
            @Value("${indicadores-credito.jwt.secret}") String secret,
            @Value("${indicadores-credito.jwt.expiracao-minutos:60}") long expiracaoMinutos) {
        this.chave = Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
        this.expiracao = Duration.ofMinutes(expiracaoMinutos);
    }

    public String gerar(UUID usuarioId, Papel papel) {
        Instant agora = Instant.now();
        return Jwts.builder()
                .subject(usuarioId.toString())
                .claim(CLAIM_PAPEL, papel.name())
                .issuedAt(Date.from(agora))
                .expiration(Date.from(agora.plus(expiracao)))
                .signWith(chave)
                .compact();
    }

    /** Lança JwtException (assinatura inválida, expirado, malformado) — quem chama decide o
     * tratamento (filtro converte em 401, nunca deixa a exceção crua vazar). */
    public Claims validarEExtrairClaims(String token) {
        return Jwts.parser().verifyWith(chave).build().parseSignedClaims(token).getPayload();
    }
}
