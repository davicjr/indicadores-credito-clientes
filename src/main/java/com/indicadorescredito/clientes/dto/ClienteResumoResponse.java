package com.indicadorescredito.clientes.dto;

import java.util.List;

/** Resumo da carteira REAL (clientes cadastrados de verdade) — não confundir com
 * /agregados/carteira de indicadores-credito-dados, que agrega a base histórica usada pra
 * treinar o modelo. scoreMedio e as distribuições só consideram clientes ativos que já têm
 * score calculado (o evento assíncrono pode não ter chegado ainda). */
public record ClienteResumoResponse(
        long totalClientes,
        Double scoreMedio,
        List<DistribuicaoFaixaItem> distribuicaoPorFaixa,
        List<DistribuicaoSegmentoItem> distribuicaoPorSegmento) {

    public record DistribuicaoFaixaItem(String faixa, long quantidade) {
    }

    public record DistribuicaoSegmentoItem(int segmento, long quantidade) {
    }
}
