# indicadores-credito-clientes — CRUD de clientes e autenticação

![Java](https://img.shields.io/badge/Java-21-ED8B00?logo=openjdk&logoColor=white)
![Spring Boot](https://img.shields.io/badge/Spring%20Boot-3-6DB33F?logo=springboot&logoColor=white)
![Testes](https://img.shields.io/badge/testes-112%20passing-6DB33F)
![License: MIT](https://img.shields.io/badge/license-MIT-blue.svg)

Serviço de clientes do projeto [Indicadores de Crédito](https://github.com/davicjr/indicadores-credito-infra)
(produto **Índice Real**): núcleo transacional em Java/Spring Boot, dono do cadastro de clientes e
da autenticação da plataforma.

## Como funciona

```
Cliente HTTP → REST (Spring Boot) → Service → Repository → Postgres
                                         │
              evento "cliente.cadastrado" → RabbitMQ → indicadores-credito-dados
                                         │
              evento "score.calculado" ← RabbitMQ ← indicadores-credito-dados
                                         │
                              atualiza perfil do cliente

POST /auth/login (público) → JWT (HS256) → Authorization: Bearer em todo /clientes/** e /usuarios/**
```

- Publica evento ao cadastrar cliente, consome o evento de score calculado — nunca chama o
  serviço de dados de forma síncrona
- Autenticação própria (JWT, BCrypt), com RBAC por papel (analista/admin)
- `/actuator/health` liberado publicamente pro healthcheck do container confirmar o Postgres vivo,
  sem expor detalhe interno pra quem não está autenticado

## Stack

| Camada | Tecnologia | Por quê |
|---|---|---|
| Framework | Spring Boot 3 / Java 21 | Ecossistema maduro, tipagem forte no domínio transacional |
| Persistência | Spring Data JPA + Flyway | Migration como fonte de verdade do schema |
| Autenticação | Spring Security + JWT (jjwt) | Stateless, sem sessão de servidor |
| Mensageria | Spring AMQP (RabbitMQ) | Idempotente — reentrega de evento não duplica efeito |
| Testes | JUnit + Testcontainers | Postgres e RabbitMQ reais em teste, não mock |

## Resultados

- **112 testes automatizados**, incluindo unhappy paths (sem autenticação, sem permissão,
  conflito, não encontrado) e testes de conteúdo real de fila (não só estado de banco)
- Testcontainers com padrão "singleton container" — evita um bug real de container estático
  sendo parado entre classes de teste

## Decisões técnicas

- **Login por username, não e-mail**: campo `usuario` livre em vez de exigir formato de e-mail —
  desacopla identidade de login de contato, e simplifica bootstrap de conta administrativa
- **Recálculo de score em lote sem duplicar lógica de publicação**: o mesmo publisher usado no
  cadastro individual é reaproveitado pro endpoint admin-only de recalcular a carteira inteira —
  idempotência da mensageria garante que reprocessar não duplica efeito
- **Soft delete de cliente, hard delete de usuário**: decisão de produto deliberada — cliente
  nunca é excluído fisicamente (`ativo=false`), usuário interno pode ser removido de verdade,
  guardado só por "não pode excluir a própria conta" e "não pode remover o último admin ativo"

## Como rodar

```bash
cp .env.example .env
set -a && source .env && set +a   # Spring Boot não lê .env sozinho
mvn spring-boot:run

mvn test   # exige Docker rodando (Testcontainers)
```

Ou via Docker, como parte do sistema completo: veja
[indicadores-credito-infra](https://github.com/davicjr/indicadores-credito-infra).

## Estrutura do projeto

```
indicadores-credito-clientes/
├── src/main/java/com/indicadorescredito/clientes/
│   ├── controller/    # REST
│   ├── service/        # regra de negócio
│   ├── repository/      # Spring Data JPA
│   ├── model/             # entidades JPA
│   ├── messaging/          # publisher/consumer RabbitMQ
│   └── security/            # JWT, RBAC
├── src/main/resources/db/migration/   # Flyway
└── src/test/
```

## Licença

[MIT](LICENSE)
