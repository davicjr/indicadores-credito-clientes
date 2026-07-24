package com.indicadorescredito.clientes;

import org.springframework.boot.test.context.SpringBootTest;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.containers.RabbitMQContainer;
import org.testcontainers.utility.DockerImageName;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

/** Base pra testes de service/controller/mensageria — Postgres e RabbitMQ reais e efêmeros via
 * Docker, nunca mock de persistência ou de fila (regra do /davi-core:tdd).
 *
 * Padrão "singleton container": start manual num bloco estático, SEM @Testcontainers/@Container.
 * Motivo — achado real rodando a suíte inteira (2026-07-21): com @Testcontainers, os containers
 * estáticos (mesmo herdados desta base, mesmo campo, mesma JVM) eram parados ao final da
 * PRIMEIRA classe de teste a rodar, quebrando conexão pras classes seguintes ("Connection
 * refused") — sharing via campo estático não implica sharing de ciclo de vida entre classes
 * diferentes no JUnit5. Start manual sem anotação de ciclo de vida evita essa ambiguidade:
 * inicia uma vez (bloco estático roda uma vez por carregamento da classe), Ryuk limpa no fim da
 * JVM inteira, nunca por classe. */
@SpringBootTest
public abstract class IntegrationTestBase {

    static final PostgreSQLContainer<?> POSTGRES = new PostgreSQLContainer<>(DockerImageName.parse("postgres:16"));
    static final RabbitMQContainer RABBITMQ =
            new RabbitMQContainer(DockerImageName.parse("rabbitmq:3-management"));

    static {
        POSTGRES.start();
        RABBITMQ.start();
    }

    @DynamicPropertySource
    static void propriedadesDeContainer(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", POSTGRES::getJdbcUrl);
        registry.add("spring.datasource.username", POSTGRES::getUsername);
        registry.add("spring.datasource.password", POSTGRES::getPassword);

        registry.add("spring.rabbitmq.host", RABBITMQ::getHost);
        registry.add("spring.rabbitmq.port", RABBITMQ::getAmqpPort);
        registry.add("spring.rabbitmq.username", RABBITMQ::getAdminUsername);
        registry.add("spring.rabbitmq.password", RABBITMQ::getAdminPassword);
    }
}
