package com.indicadorescredito.clientes.dto;

/** Resposta síncrona do disparo, não do resultado — score/faixa/segmento chegam depois, um por
 * um, via o mesmo fluxo assíncrono do cadastro normal (ScoreCalculadoConsumer). */
public record RecalculoScoresResponse(int clientesEnfileirados) {
}
