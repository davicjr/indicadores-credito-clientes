package com.indicadorescredito.clientes.messaging;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;

import com.indicadorescredito.clientes.IntegrationTestBase;
import com.indicadorescredito.clientes.dto.ClienteCreateRequest;
import com.indicadorescredito.clientes.dto.DadosFinanceirosRequest;
import com.indicadorescredito.clientes.model.Cliente;
import com.indicadorescredito.clientes.service.ClienteService;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.Period;
import java.time.temporal.ChronoUnit;
import java.util.HashSet;
import java.util.Set;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.amqp.rabbit.core.RabbitAdmin;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;

/** Fila cliente.cadastrado é compartilhada com outros testes do módulo (qualquer
 * ClienteService.criar() publica de verdade) — purga antes de cada teste pra afirmar sobre a
 * mensagem certa, não a próxima que sobrou de outra classe. */
class ClienteCadastradoPublisherTest extends IntegrationTestBase {

    @Autowired
    private ClienteService clienteService;

    @Autowired
    private RabbitTemplate rabbitTemplate;

    @Autowired
    private RabbitAdmin rabbitAdmin;

    @Value("${indicadores-credito.rabbitmq.queue-cliente-cadastrado}")
    private String filaClienteCadastrado;

    @BeforeEach
    void purgarFila() {
        rabbitAdmin.purgeQueue(filaClienteCadastrado, true);
    }

    @Test
    void criarClientePublicaEventoDepoisDoCommit() {
        LocalDate dataNascimento = LocalDate.of(1988, 4, 12);
        Cliente criado = clienteService.criar(requestValido("47398527721", dataNascimento));

        AtomicReference<ClienteCadastradoPayload> recebido = new AtomicReference<>();
        await().atMost(java.time.Duration.ofSeconds(10)).untilAsserted(() -> {
            ClienteCadastradoPayload payload = rabbitTemplate.receiveAndConvert(
                    filaClienteCadastrado, 1000, new ParameterizedTypeReference<ClienteCadastradoPayload>() {});
            assertThat(payload).isNotNull();
            recebido.set(payload);
        });

        ClienteCadastradoPayload payload = recebido.get();
        assertThat(payload.evento()).isEqualTo("cliente.cadastrado");
        assertThat(payload.versao()).isEqualTo(1);
        assertThat(payload.clienteId()).isEqualTo(criado.getId());
        int idadeEsperada = Period.between(dataNascimento, LocalDate.now()).getYears();
        assertThat(payload.dadosFinanceiros().idade()).isEqualTo(idadeEsperada);
        assertThat(payload.dadosFinanceiros().rendaMensal()).isEqualByComparingTo("5000.00");
        assertThat(payload.timestamp()).isCloseTo(java.time.Instant.now(), org.assertj.core.api.Assertions
                .within(1, ChronoUnit.MINUTES));
    }

    @Test
    void recalcularScoresRepublicaClienteCadastradoSoParaAtivos() {
        Cliente ativo = clienteService.criar(requestValido("60340957070", LocalDate.of(1990, 1, 1)));
        Cliente inativo = clienteService.criar(requestValido("90295130010", LocalDate.of(1991, 1, 1)));
        clienteService.inativar(inativo.getId());

        // descarta os cliente.cadastrado publicados pelos dois criar() acima — só nos importa
        // o que recalcularScores() publica a partir daqui.
        rabbitAdmin.purgeQueue(filaClienteCadastrado, true);
        long totalAtivosAntes = clienteService.resumo(null, null).totalClientes();

        int enfileirados = clienteService.recalcularScores();

        assertThat(enfileirados).isEqualTo((int) totalAtivosAntes);
        Set<java.util.UUID> idsRecebidos = new HashSet<>();
        for (int i = 0; i < enfileirados; i++) {
            ClienteCadastradoPayload payload = rabbitTemplate.receiveAndConvert(
                    filaClienteCadastrado, 2000, new ParameterizedTypeReference<ClienteCadastradoPayload>() {});
            assertThat(payload).isNotNull();
            idsRecebidos.add(payload.clienteId());
        }
        assertThat(idsRecebidos).contains(ativo.getId());
        assertThat(idsRecebidos).doesNotContain(inativo.getId());
    }

    private ClienteCreateRequest requestValido(String documento, LocalDate dataNascimento) {
        DadosFinanceirosRequest dadosFinanceiros = new DadosFinanceirosRequest(
                new BigDecimal("5000.00"), 1, new BigDecimal("0.4"), new BigDecimal("0.25"),
                6, 0, 0, 0, 0);
        return new ClienteCreateRequest(
                "Ana Verificação", documento, "ana@example.com", "11988887777",
                dataNascimento, dadosFinanceiros);
    }
}
