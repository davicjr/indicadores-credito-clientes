# Decisões de produto em aberto

Não bloqueiam nada — só não foram resolvidas. Revisar ao fechar cada milestone.

- [x] ~~Contrato do evento assíncrono~~ — decidido em 2026-07-20, documentado em
      `indicadores-credito-infra/docs/contrato-eventos.md` (fonte de verdade única). Desbloqueia
      `/davi-core:architect` do módulo de mensageria deste serviço.
- [x] ~~Quais campos do cliente entram no evento~~ — resolvido junto do contrato:
      `dados_financeiros` (idade, renda mensal, dependentes, utilização, razão dívida/renda,
      linhas de crédito, empréstimos imobiliários, atrasos por faixa).
- [x] ~~Estratégia de autenticação da plataforma~~ — decidido em 2026-07-20: **este serviço é
      dono** (Spring Security + JWT, HS256) — já é o núcleo transacional dono do cadastro, então
      identidade de usuário fica junto. Contrato completo em
      `indicadores-credito-infra/docs/contrato-autenticacao.md` (fonte de verdade única).
      Desbloqueia `/davi-core:architect` do módulo de auth deste serviço.
