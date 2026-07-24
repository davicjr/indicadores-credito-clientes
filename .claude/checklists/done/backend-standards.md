---
feature: backend-standards
status: done
created: 2026-07-20
---

# Standard de backend via `/davi-service-eng:backend-standards`

Primeira passada única cobrindo os 6 pontos de backend do serviço (API, domínio, persistência,
teste, segurança, integração/resiliência) — `cadastro-clientes` já existia, mas nunca tinha
passado por essa checagem de uma vez (só citação incremental do `/davi-core:architect` módulo a
módulo). Rodado em sessão nova logo após o plugin `davi-service-eng` ser instalado.

## Tarefas
- [x] Ponto 1 (API) — já coberto por `api.md`, confirmado sem gap
- [x] Ponto 2/3 (domínio/persistência) — já coberto por `database.md`, confirmado sem gap
- [x] Ponto 4 (testes) — `testing.md` novo: decisão explícita de CRUD ser integração-only por
      ora, módulos futuros com lógica pura não herdam a isenção
- [x] Ponto 5 (segurança) — `security.md` novo: auth decidida mas não implementada (risco
      explícito), RBAC não aplicável ainda, validação já implementada, rate limiting adiado
      conscientemente, `.github/dependabot.yml` novo (auditoria de dependência)
- [x] Ponto 6 (integração/resiliência) — `integracao.md` novo: N/A declarado por escrito (zero
      chamada síncrona por decisão de arquitetura), não deixado ausente sem explicação
- [x] CLAUDE.md — tabela de standards e Skills-chave atualizadas; "O que NÃO fazer" ganhou aviso
      explícito de exposição sem auth (CPF/email/telefone/dados financeiros em `GET /clientes`)

## Quality gates
- [x] Nenhum código alterado — só documentação/standard, suíte já validada no módulo
      `cadastro-clientes` continua 24/24
- [ ] `/davi-core:review` — não aplicável (sem diff de código)
- [x] Verificado: achados batem com o estado real do código (conferido `.claude/docs/standards/`
      e `.github/dependabot.yml` diretamente antes de completar os pontos 5/6)

## Notas
- Achado do processo, não do código: plugin `davi-service-eng` foi criado, mas só ficou
  disponível depois de `claude plugin marketplace update` + `install` + reiniciar a sessão —
  commitar no `claude-profile` não basta (ver `claude-profile/docs/mapa-acervo.md`).
