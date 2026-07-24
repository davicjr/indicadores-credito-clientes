package com.indicadorescredito.clientes.messaging;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.time.Instant;
import java.util.UUID;

/** Espelha o evento "cliente.cadastrado" do contrato — publicado por este serviço, consumido
 * pelo indicadores-credito-dados. */
public record ClienteCadastradoPayload(
        @JsonProperty("evento") String evento,
        @JsonProperty("versao") int versao,
        @JsonProperty("cliente_id") UUID clienteId,
        @JsonProperty("timestamp") Instant timestamp,
        @JsonProperty("dados_financeiros") DadosFinanceirosPayload dadosFinanceiros) {
}
