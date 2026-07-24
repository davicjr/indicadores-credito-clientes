package com.indicadorescredito.clientes.messaging;

import com.indicadorescredito.clientes.service.ClienteService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

/** Payload inválido (JSON malformado ou clienteId inexistente) propaga a exceção pro container —
 * com setDefaultRequeueRejected(false) na factory, isso vira nack sem requeue, direto pra DLQ.
 * Nunca fica em loop de reentrega infinita (espelha o indicadores-credito-dados). */
@Component
public class ScoreCalculadoConsumer {

    private static final Logger logger = LoggerFactory.getLogger(ScoreCalculadoConsumer.class);

    private final ClienteService clienteService;

    public ScoreCalculadoConsumer(ClienteService clienteService) {
        this.clienteService = clienteService;
    }

    @RabbitListener(queues = "${indicadores-credito.rabbitmq.queue-score-calculado}")
    public void consumir(ScoreCalculadoPayload payload) {
        clienteService.atualizarScore(
                payload.clienteId(), payload.score(), payload.faixa(), payload.segmento(), payload.modeloUsado());
        logger.info("score.calculado processado: clienteId={}", payload.clienteId());
    }
}
