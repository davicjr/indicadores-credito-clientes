package com.indicadorescredito.clientes.messaging;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;

import com.indicadorescredito.clientes.IntegrationTestBase;
import com.indicadorescredito.clientes.dto.ClienteCreateRequest;
import com.indicadorescredito.clientes.dto.DadosFinanceirosRequest;
import com.indicadorescredito.clientes.model.Cliente;
import com.indicadorescredito.clientes.repository.ClienteRepository;
import com.indicadorescredito.clientes.service.ClienteService;
import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.core.MessageProperties;
import org.springframework.amqp.rabbit.core.RabbitAdmin;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;

/** Purga score.calculado + DLQ antes de cada teste — fila é exclusiva desta classe, mas resíduo
 * entre métodos (ex.: mensagem inválida do teste anterior ainda na DLQ) quebraria a asserção de
 * "fila principal vazia". */
class ScoreCalculadoConsumerTest extends IntegrationTestBase {

    @Autowired
    private ClienteService clienteService;

    @Autowired
    private ClienteRepository clienteRepository;

    @Autowired
    private RabbitTemplate rabbitTemplate;

    @Autowired
    private RabbitAdmin rabbitAdmin;

    @Value("${indicadores-credito.rabbitmq.exchange}")
    private String exchange;

    @Value("${indicadores-credito.rabbitmq.queue-score-calculado}")
    private String filaScoreCalculado;

    @BeforeEach
    void purgarFilas() {
        rabbitAdmin.purgeQueue(filaScoreCalculado, true);
        rabbitAdmin.purgeQueue(filaScoreCalculado + ".dlq", true);
    }

    @Test
    void mensagemValidaAtualizaOClienteExistente() {
        Cliente criado = clienteService.criar(requestValido("65847728964"));

        ScoreCalculadoPayload payload = new ScoreCalculadoPayload(
                "score.calculado", 1, criado.getId(), Instant.now(), 612, "Regular", 2, "logistic");
        rabbitTemplate.convertAndSend(exchange, filaScoreCalculado, payload);

        await().atMost(Duration.ofSeconds(10)).untilAsserted(() -> {
            Cliente atualizado = clienteRepository.findById(criado.getId()).orElseThrow();
            assertThat(atualizado.getScore()).isEqualTo(612);
            assertThat(atualizado.getFaixa()).isEqualTo("Regular");
            assertThat(atualizado.getSegmento()).isEqualTo(2);
            assertThat(atualizado.getModeloUsado()).isEqualTo("logistic");
            assertThat(atualizado.getScoreAtualizadoEm()).isNotNull();
        });
    }

    @Test
    void mensagemInvalidaVaiParaDlqSemFicarEmLoop() {
        Message mensagemInvalida = new Message(
                "isto nao e json valido".getBytes(), new MessageProperties());
        rabbitTemplate.send(exchange, filaScoreCalculado, mensagemInvalida);

        await().atMost(Duration.ofSeconds(10)).untilAsserted(() -> {
            Message naDlq = rabbitTemplate.receive(filaScoreCalculado + ".dlq", 1000);
            assertThat(naDlq).isNotNull();
        });
        assertThat(rabbitTemplate.receive(filaScoreCalculado, 500)).isNull();
    }

    @Test
    void clienteIdInexistenteVaiParaDlq() {
        ScoreCalculadoPayload payload = new ScoreCalculadoPayload(
                "score.calculado", 1, UUID.randomUUID(), Instant.now(), 500, "Regular", 1, "logistic");
        rabbitTemplate.convertAndSend(exchange, filaScoreCalculado, payload);

        await().atMost(Duration.ofSeconds(10)).untilAsserted(() -> {
            Object naDlq = rabbitTemplate.receiveAndConvert(filaScoreCalculado + ".dlq", 1000);
            assertThat(naDlq).isNotNull();
        });
    }

    private ClienteCreateRequest requestValido(String documento) {
        DadosFinanceirosRequest dadosFinanceiros = new DadosFinanceirosRequest(
                new BigDecimal("4000.00"), 0, new BigDecimal("0.3"), new BigDecimal("0.2"),
                5, 0, 0, 0, 0);
        return new ClienteCreateRequest(
                "Cliente Score", documento, "score@example.com", "11977776666",
                LocalDate.of(1995, 1, 1), dadosFinanceiros);
    }
}
