---
feature: roadmap clientes (módulos)
status: active
created: 2026-07-20
---

# Roadmap: módulos do indicadores-credito-clientes

Sequência de dependência real. Não substitui o planejamento — cada módulo abaixo passa pelo
próprio `/davi-core:architect` antes de ganhar estrutura/tarefas detalhadas (que viram um
checklist de feature próprio). Este arquivo só rastreia ordem e status, pra não ficar reabrindo
"o que vem depois" a cada módulo.

## Módulos
- [x] `cadastro-clientes` — CRUD do cliente. Concluído — ver `cadastro-clientes.md` (done quando
      o retro de milestone rodar, no fechamento do roadmap inteiro). Verificado de ponta a ponta
      contra API real + Postgres real do `-infra`.
- [x] `mensageria-eventos` — publica `cliente.cadastrado`, consome `score.calculado`. Concluído
      — ver `mensageria-eventos.md`. Verificado de ponta a ponta contra RabbitMQ+Postgres reais
      do `-infra` — 2 bugs reais achados só nessa verificação (timestamp serializando errado,
      ClienteResponse sem os campos de score).
- [x] `autenticacao` — Spring Security + JWT (HS256). Concluído — ver `autenticacao.md`.
      Verificado de ponta a ponta contra o serviço real — 2 bugs reais achados só na verificação
      (charset UTF-8 nas respostas de erro, ruído de autoconfiguração do Spring Security).

**Todos os módulos concluídos — serviço `-clientes` funcionando fim-a-fim.**

## Quality gates
- [x] Cada módulo passou pelo próprio ciclo completo: `/davi-core:architect` → aprovação →
      `/davi-core:tdd` → `/davi-core:review` → `/davi-core:commit`
- [x] `/davi-core:retro` ao fechar o serviço inteiro — rodou em 2026-07-21. 2 aprendizados
      registrados: teste de serialização real de DTO (`testing.md`) e padrão singleton
      container do Testcontainers promovido pro acervo (`davi-service-eng:backend-standards`)

## Notas
- Marcar um módulo como `[x]` aqui só depois que o checklist de feature dele estiver com todos
  os gates aprovados — este arquivo é o índice, o checklist da feature é a fonte da verdade.
- Ordem pode mudar se a dependência real virar diferente do previsto — não é sequência rígida.
