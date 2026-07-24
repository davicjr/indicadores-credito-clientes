package com.indicadorescredito.clientes.dto;

import java.util.List;

/** Distribuição de uma métrica de entrada (idade, renda, etc.) entre os clientes ativos reais —
 * sem taxa de inadimplência: diferente da base histórica de -dados, não sabemos ainda se um
 * cliente ativo vai inadimplir (isso só existiria com o tempo, não é dado disponível hoje). */
public record DistribuicaoMetricaResponse(String metrica, List<FaixaItem> faixas) {

    public record FaixaItem(double min, double max, long quantidade) {
    }
}
