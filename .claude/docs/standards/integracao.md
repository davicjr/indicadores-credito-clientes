# Standard de integração e resiliência

Derivado via `/davi-service-eng:backend-standards` (Modo 1), 2026-07-20.

## N/A por decisão de arquitetura — declarado, não ausente

Este serviço **não faz nenhuma chamada síncrona a outro serviço**. Toda integração com
`indicadores-credito-dados` é assíncrona via RabbitMQ (evento `cliente.cadastrado` publicado,
evento `score.calculado` consumido — módulo `mensageria-eventos`, implementado em 2026-07-21).
Ver CLAUDE.md, "O que NÃO fazer": "Não chamar o `indicadores-credito-dados` de forma síncrona
para obter o score — sempre via RabbitMQ".

Por isso, os pontos que só valem para chamada síncrona não se aplicam hoje:

- **Retry/backoff** — não há chamada HTTP de saída pra reexecutar
- **Circuit breaker** — não há dependência síncrona externa cujo estado (aberto/fechado)
  precise ser rastreado

O que **fica** relevante mesmo sendo assíncrono:

- **Idempotência** — implementada. RabbitMQ garante *at-least-once*, não *exactly-once*.
  `ScoreCalculadoConsumer.consumir()` → `ClienteService.atualizarScore()` sobrescreve
  score/faixa/segmento/modeloUsado com o valor recebido — reentrega do mesmo `score.calculado`
  produz exatamente o mesmo estado final, sem dedup por id de mensagem (recompute-safe, mesmo
  raciocínio do `indicadores-credito-dados`). Publicação de `cliente.cadastrado` também é segura
  contra duplicidade por construção: só dispara depois do commit da transação de criação
  (`@TransactionalEventListener(AFTER_COMMIT)`), e `criar()` só roda uma vez por cliente (CPF
  único barra duplicata na origem).
- **Payload inválido não fica em loop** — implementado. Topologia espelha o `-dados`: exchange
  topic durável, DLQ = fila + `.dlq`, `setDefaultRequeueRejected(false)` na
  `SimpleRabbitListenerContainerFactory` — nack sem requeue em qualquer exceção (JSON malformado
  ou `clienteId` inexistente) manda pra DLQ, nunca reentrega infinita.
- **Webhook** — não aplicável; não há endpoint público recebendo callback de terceiro.

## Gatilho de revisão

Se este serviço um dia passar a chamar `indicadores-credito-dados` (ou qualquer serviço)
sincronamente — decisão que hoje é explicitamente rejeitada (ver CLAUDE.md) — este arquivo
precisa ser reescrito com retry/backoff/circuit-breaker reais, não só o registro de "N/A".
