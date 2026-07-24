package com.indicadorescredito.clientes.messaging;

import com.indicadorescredito.clientes.model.Cliente;
import com.indicadorescredito.clientes.model.DadosFinanceiros;
import java.time.Instant;
import java.time.LocalDate;
import java.time.Period;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

/** Só publica depois do commit da transação de criação — se o commit falhar, o -dados nunca
 * recebe um cliente.cadastrado de um cliente que não existe (garantia do Spring, não hack). */
@Component
public class ClienteCadastradoPublisher {

    private static final Logger logger = LoggerFactory.getLogger(ClienteCadastradoPublisher.class);
    private static final String EVENTO = "cliente.cadastrado";
    private static final int VERSAO = 1;

    private final RabbitTemplate rabbitTemplate;

    @Value("${indicadores-credito.rabbitmq.exchange}")
    private String exchange;

    @Value("${indicadores-credito.rabbitmq.queue-cliente-cadastrado}")
    private String routingKey;

    public ClienteCadastradoPublisher(RabbitTemplate rabbitTemplate) {
        this.rabbitTemplate = rabbitTemplate;
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void aoCadastrar(ClienteCadastradoEvento evento) {
        publicar(evento.cliente());
    }

    /** Publica cliente.cadastrado pro -dados calcular score/segmento — reaproveitado tanto pelo
     * cadastro normal (aoCadastrar, só depois do commit) quanto pelo recálculo em lote
     * (ClienteService.recalcularScores). Da perspectiva do -dados o cálculo é sempre stateless
     * a partir de dados_financeiros — não existe uma variação "isto é recálculo" do evento, nem
     * precisa existir (mesmo contrato, mesma fila, ver contrato-eventos.md do -infra). */
    public void publicar(Cliente cliente) {
        rabbitTemplate.convertAndSend(exchange, routingKey, construirPayload(cliente));
        logger.info("cliente.cadastrado publicado: clienteId={}", cliente.getId());
    }

    private ClienteCadastradoPayload construirPayload(Cliente cliente) {
        int idade = Period.between(cliente.getDataNascimento(), LocalDate.now()).getYears();
        DadosFinanceiros d = cliente.getDadosFinanceiros();
        DadosFinanceirosPayload dadosFinanceiros = new DadosFinanceirosPayload(
                idade,
                d.getRendaMensal(),
                d.getNumeroDependentes(),
                d.getUtilizacaoCreditoRotativo(),
                d.getRazaoDividaRenda(),
                d.getLinhasCreditoAbertas(),
                d.getEmprestimosImobiliarios(),
                d.getAtrasos30a59Dias(),
                d.getAtrasos60a89Dias(),
                d.getAtrasos90DiasOuMais());
        return new ClienteCadastradoPayload(EVENTO, VERSAO, cliente.getId(), Instant.now(), dadosFinanceiros);
    }
}
