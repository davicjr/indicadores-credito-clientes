package com.indicadorescredito.clientes.messaging;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.math.BigDecimal;

/** Espelha "dados_financeiros" do contrato (indicadores-credito-infra/docs/contrato-eventos.md).
 * Todo campo com @JsonProperty explícito — nunca confiar na conversão automática camelCase ->
 * snake_case pra um contrato entre serviços, principalmente com dígito no nome do campo. */
public record DadosFinanceirosPayload(
        @JsonProperty("idade") int idade,
        @JsonProperty("renda_mensal") BigDecimal rendaMensal,
        @JsonProperty("numero_dependentes") Integer numeroDependentes,
        @JsonProperty("utilizacao_credito_rotativo") BigDecimal utilizacaoCreditoRotativo,
        @JsonProperty("razao_divida_renda") BigDecimal razaoDividaRenda,
        @JsonProperty("linhas_credito_abertas") int linhasCreditoAbertas,
        @JsonProperty("emprestimos_imobiliarios") int emprestimosImobiliarios,
        @JsonProperty("atrasos_30_59_dias") int atrasos30a59Dias,
        @JsonProperty("atrasos_60_89_dias") int atrasos60a89Dias,
        @JsonProperty("atrasos_90_dias_ou_mais") int atrasos90DiasOuMais) {
}
