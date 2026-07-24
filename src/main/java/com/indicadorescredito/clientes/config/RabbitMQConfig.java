package com.indicadorescredito.clientes.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.QueueBuilder;
import org.springframework.amqp.core.TopicExchange;
import org.springframework.amqp.rabbit.config.SimpleRabbitListenerContainerFactory;
import org.springframework.amqp.rabbit.connection.ConnectionFactory;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.amqp.support.converter.Jackson2JsonMessageConverter;
import org.springframework.amqp.support.converter.MessageConverter;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** Espelha a topologia real já implementada e testada do lado indicadores-credito-dados: topic
 * exchange durável, fila nomeada pela routing key, DLQ = fila + ".dlq" via dead-letter-exchange
 * padrão. O conversor Jackson aqui é dedicado ao AMQP — nunca o ObjectMapper @Primary da API
 * REST, que já tem contrato camelCase testado. */
@Configuration
public class RabbitMQConfig {

    private static final String DLQ_SUFFIX = ".dlq";

    @Value("${indicadores-credito.rabbitmq.exchange}")
    private String exchangeName;

    @Value("${indicadores-credito.rabbitmq.queue-cliente-cadastrado}")
    private String queueClienteCadastrado;

    @Value("${indicadores-credito.rabbitmq.queue-score-calculado}")
    private String queueScoreCalculado;

    @Bean
    public TopicExchange exchange() {
        return new TopicExchange(exchangeName, true, false);
    }

    @Bean
    public Queue clienteCadastradoQueue() {
        return filaComDlq(queueClienteCadastrado);
    }

    @Bean
    public Queue clienteCadastradoDlq() {
        return QueueBuilder.durable(queueClienteCadastrado + DLQ_SUFFIX).build();
    }

    @Bean
    public Queue scoreCalculadoQueue() {
        return filaComDlq(queueScoreCalculado);
    }

    @Bean
    public Queue scoreCalculadoDlq() {
        return QueueBuilder.durable(queueScoreCalculado + DLQ_SUFFIX).build();
    }

    @Bean
    public Binding clienteCadastradoBinding(Queue clienteCadastradoQueue, TopicExchange exchange) {
        return BindingBuilder.bind(clienteCadastradoQueue).to(exchange).with(queueClienteCadastrado);
    }

    @Bean
    public Binding scoreCalculadoBinding(Queue scoreCalculadoQueue, TopicExchange exchange) {
        return BindingBuilder.bind(scoreCalculadoQueue).to(exchange).with(queueScoreCalculado);
    }

    private Queue filaComDlq(String nome) {
        return QueueBuilder.durable(nome)
                .withArgument("x-dead-letter-exchange", "")
                .withArgument("x-dead-letter-routing-key", nome + DLQ_SUFFIX)
                .build();
    }

    @Bean
    public MessageConverter rabbitMessageConverter() {
        // sem isso, Instant vira epoch numérico — contrato exige string ISO-8601
        // ("2026-07-20T14:30:00Z"), achado real testando contra o RabbitMQ de verdade.
        ObjectMapper mapper = new ObjectMapper()
                .registerModule(new JavaTimeModule())
                .disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);
        return new Jackson2JsonMessageConverter(mapper);
    }

    @Bean
    public RabbitTemplate rabbitTemplate(ConnectionFactory connectionFactory, MessageConverter rabbitMessageConverter) {
        RabbitTemplate template = new RabbitTemplate(connectionFactory);
        template.setMessageConverter(rabbitMessageConverter);
        return template;
    }

    /** Nome exato do bean é o que faz o Spring Boot usar esta factory como default dos
     * @RabbitListener — sem precisar declarar containerFactory em cada um. */
    @Bean
    public SimpleRabbitListenerContainerFactory rabbitListenerContainerFactory(
            ConnectionFactory connectionFactory, MessageConverter rabbitMessageConverter) {
        SimpleRabbitListenerContainerFactory factory = new SimpleRabbitListenerContainerFactory();
        factory.setConnectionFactory(connectionFactory);
        factory.setMessageConverter(rabbitMessageConverter);
        // nack sem requeue -> vai pra DLQ, nunca fica em loop de reentrega infinita (espelha o -dados)
        factory.setDefaultRequeueRejected(false);
        return factory;
    }
}
