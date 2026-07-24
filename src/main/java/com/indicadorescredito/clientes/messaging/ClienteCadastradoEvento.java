package com.indicadorescredito.clientes.messaging;

import com.indicadorescredito.clientes.model.Cliente;

/** ApplicationEvent interno (nunca serializado pro AMQP) — dispara dentro da transação de
 * criação, mas só é entregue de verdade depois do commit (ver ClienteCadastradoPublisher). */
public record ClienteCadastradoEvento(Cliente cliente) {
}
