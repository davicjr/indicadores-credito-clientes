---
feature: mensageria-eventos
status: done
created: 2026-07-20
---

# Mensageria: publica cliente.cadastrado, consome score.calculado

Segundo módulo do roadmap. Publica evento ao cadastrar cliente (só depois do commit da
transação — `@TransactionalEventListener(AFTER_COMMIT)`) e consome `score.calculado` do
`indicadores-credito-dados`, atualizando o perfil do cliente. Espelha a topologia real já
implementada e testada do lado `-dados` (exchange topic, DLQ = fila + `.dlq`, nack sem requeue).
Aprovado via `/davi-core:architect` em 2026-07-20.

## Tarefas
- [x] `pom.xml` — `testcontainers:rabbitmq` + `awaitility`
- [x] `db/migration/V2__adiciona_campos_score_ao_cliente.sql`
- [x] `model/Cliente.java` — +5 campos
- [x] `messaging/DadosFinanceirosPayload.java` / `ClienteCadastradoPayload.java` /
      `ScoreCalculadoPayload.java` — `@JsonProperty` explícito em todo campo (nunca confiar na
      conversão automática camelCase→snake_case pra um contrato entre serviços)
- [x] `messaging/ClienteCadastradoEvento.java`
- [x] `config/RabbitMQConfig.java` — exchange/filas/DLQ, conversor Jackson dedicado
- [x] `messaging/ClienteCadastradoPublisher.java`
- [x] `service/ClienteService.java` — `criar()` publica; `atualizarScore(...)` novo
- [x] `messaging/ScoreCalculadoConsumer.java`
- [x] `dto/ClienteResponse.java` — score/faixa/segmento/modeloUsado/scoreAtualizadoEm (achado só
      na verificação real: consumer atualizava o banco, mas a API nunca expunha os campos)
- [x] `test/.../IntegrationTestBase.java` — RabbitMQContainer somado ao Postgres
- [x] `test/.../ClienteCadastradoPublisherTest.java`
- [x] `test/.../ScoreCalculadoConsumerTest.java`
- [x] `.claude/docs/standards/integracao.md` — idempotência preenchida (implementada, não mais
      pendência)
- [x] CLAUDE.md — 2 skills novas + correção de "N/A" pra "implementado"

## Quality gates
- [x] Testes passando — `mvn test`: 29/29
- [x] `/davi-core:review` aprovado (inclui security) — sem achado de severidade alta
- [x] Verificado de ponta a ponta — `mvn spring-boot:run` real contra RabbitMQ+Postgres reais do
      `-infra`: cliente criado via `curl` (201), mensagem `cliente.cadastrado` inspecionada
      direto na API de management do RabbitMQ (payload `snake_case`, campos batendo com o
      contrato), `score.calculado` publicado manualmente e consumido de verdade (log +
      `GET /clientes/{id}` mostrando score/faixa/segmento/modeloUsado atualizados)
- [x] `/davi-core:retro` — roda no fechamento do roadmap inteiro (só falta `autenticacao`)

## Notas
- Contrato de evento é fonte de verdade única em
  `indicadores-credito-infra/docs/contrato-eventos.md`.
- Idempotência por recompute-safe: sobrescrever score/faixa/segmento com o mesmo valor em
  reentrega não tem efeito colateral — sem necessidade de dedup por id de mensagem.
- **2 bugs reais achados só na verificação de ponta a ponta, nenhum pego pelos testes**:
  1. `Instant` serializava como epoch numérico, não ISO-8601 — contrato exige string. Corrigido
     desabilitando `SerializationFeature.WRITE_DATES_AS_TIMESTAMPS` no `ObjectMapper` dedicado
     do RabbitMQ.
  2. `ClienteResponse` nunca expunha os campos de score — consumer gravava certo no banco, API
     nunca devolvia. Corrigido depois de checar o banco/log e confirmar que o dado existia, só
     não estava na resposta.
- **1 achado de infraestrutura de teste, não de código**: `@Testcontainers`/`@Container` parava
  os containers estáticos ao final da PRIMEIRA classe de teste a rodar, quebrando conexão pras
  classes seguintes — mesmo container compartilhado via campo estático herdado. Resolvido com
  padrão "singleton container" (start manual em bloco estático, sem anotação de ciclo de vida) —
  ver `.claude/docs/standards/testing.md`. Consequência colateral: containers agora persistem
  pela suíte inteira, então filas viram estado compartilhado entre classes — testes que afirmam
  sobre conteúdo de fila precisam purgar em `@BeforeEach`.
