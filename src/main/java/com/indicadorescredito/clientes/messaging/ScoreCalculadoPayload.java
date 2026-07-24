package com.indicadorescredito.clientes.messaging;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.time.Instant;
import java.util.UUID;

/** Espelha o evento "score.calculado" do contrato — publicado pelo indicadores-credito-dados,
 * consumido por este serviço. */
public record ScoreCalculadoPayload(
        @JsonProperty("evento") String evento,
        @JsonProperty("versao") int versao,
        @JsonProperty("cliente_id") UUID clienteId,
        @JsonProperty("timestamp") Instant timestamp,
        @JsonProperty("score") int score,
        @JsonProperty("faixa") String faixa,
        @JsonProperty("segmento") int segmento,
        @JsonProperty("modelo_usado") String modeloUsado) {
}
