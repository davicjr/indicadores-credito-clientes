# CLAUDE.md

Orientações para o Claude Code ao trabalhar neste repositório.

## O que é este projeto

Serviço de clientes do projeto "Indicadores de Crédito" (par com `indicadores-credito-dados`,
`indicadores-credito-frontend` e `indicadores-credito-infra`). Núcleo transacional em Java/Spring
Boot, dono do cadastro de clientes (CRUD): publica evento ao cadastrar cliente e consome o evento
de score calculado pelo `indicadores-credito-dados` via RabbitMQ. Representa a fronteira real
entre time de dados e núcleo transacional de um banco — primeiro projeto do portfólio com Java
aplicado (certificação Santander Coders/Ada Tech 2024) e com fronteira de serviço real, não "duas
APIs se chamando".

## Skills-chave deste projeto

| Skill | Por quê |
|---|---|
| `/davi-core:architect` | planejar cada módulo antes de codar |
| `/davi-core:tdd` | ciclo de teste do CRUD e da mensageria |
| `/davi-core:review` | revisão de diff contra os padrões abaixo |
| `/davi-core:commit` | commits semânticos |
| `/davi-core:retro` | fechar aprendizados a cada milestone |
| `/davi-service-eng:backend-standards` | passada única cobrindo os 6 pontos de backend — achou os gaps de security.md/integracao.md que a citação módulo a módulo não pegaria |
| `/davi-backend:rest-resource-design` | endpoints de cadastro/consulta de cliente |
| `/davi-backend:schema-dto-separation` | entity JPA nunca exposta direto na API |
| `/davi-backend:layered-architecture-boundaries` | controller/service/repository sem vazar |
| `/davi-backend:domain-validation-placement` | onde cada regra de validação de cadastro mora |
| `/davi-backend:authorization-rbac-design` | quem pode ver/editar dados de cliente |
| `/davi-backend:test-pyramid-for-apis` | estratégia de teste do CRUD |
| `/davi-backend:error-response-design` | formato de erro consistente com o `-dados` |
| `/davi-arquitetura:aggregate-boundary-design` | `Cliente`/`DadosFinanceiros` como agregado |
| `/davi-arquitetura:synchronous-vs-asynchronous-integration` | consumir o evento de score calculado |
| `/davi-arquitetura:event-driven-architecture-patterns` | desenho de exchange/fila/DLQ da mensageria |
| `/davi-backend:idempotency-design` | aplicar update de score sem duplicar em reentrega de evento |
| `/davi-devops:structured-application-logging` | log estruturado em publish/consume |
| `/davi-devops:compose-for-local-dev` | como este serviço sobe junto do resto (repo `-infra`) |
| `/davi-backend:authentication-strategy` | JWT (HS256), bootstrap do admin sem endpoint de auto-registro |

## Arquitetura

```
Cliente HTTP → REST (Spring Boot) → Service → Repository → Postgres (clientes)
                                         │
              evento "cliente.cadastrado" → RabbitMQ → indicadores-credito-dados
                                         │
              evento "score.calculado" ← RabbitMQ ← indicadores-credito-dados
                                         │
                              atualiza perfil do cliente
                                         │
                     indicadores-credito-frontend (cadastro + lista com score)

POST /auth/login (público) → JWT (HS256) → Authorization: Bearer em todo /clientes/** e /usuarios/**
```

## Como rodar (dev)

```bash
# setup inicial
cp .env.example .env

# rodar — .env precisa estar exportado no shell antes (Spring Boot não lê .env sozinho,
# diferente de projetos Node/Python deste portfólio; sem isso a app sobe com os defaults
# de application.yml, ex. senha de banco "CHANGE_ME", e falha ao conectar)
set -a && source .env && set +a
mvn spring-boot:run

# testes
mvn test
```

## Convenções

- Controller nunca retorna entity JPA — sempre DTO (`schema-dto-separation`)
- Lógica de negócio mora no service, nunca no controller nem no repository
- Toda regra de validação de cadastro tem lugar único (schema, domínio ou constraint de banco)
  — decidir explicitamente onde, não duplicar

| Arquivo | Conteúdo |
|---|---|
| `.claude/docs/standards/api.md` | recurso/verbos, DTO vs entity, formato de erro, paginação |
| `.claude/docs/standards/database.md` | migration como fonte de verdade, `@Embeddable`, soft delete |
| `.claude/docs/standards/testing.md` | Testcontainers sempre, pirâmide do CRUD vs. módulos futuros |
| `.claude/docs/standards/security.md` | JWT implementado, RBAC, validação, rate limiting (adiado), dependabot |
| `.claude/docs/standards/integracao.md` | zero chamada síncrona (decisão) + idempotência da mensageria (implementada) |

- **Limites de arquivo**: respeitar `.claude/memory/project_limites.md`

## O que NÃO fazer

- Não commitar `.env` nem credenciais de banco/fila — conferir `.gitignore`
- Não retornar entity JPA direto do controller
- Não calcular score/segmentação localmente — isso é responsabilidade do
  `indicadores-credito-dados`, sempre via evento
- Não chamar o `indicadores-credito-dados` de forma síncrona para obter o score — sempre via
  RabbitMQ
- Não serializar `Page<T>` direto (ver `.claude/docs/standards/api.md`) — sempre `VIA_DTO`
- Não expor CPF/email/telefone completo em mensagem de exceção (pode acabar em log) — mascarar
- Não usar `DELETE` físico em `Cliente` — soft delete via `ativo` (`PATCH /clientes/{id}/inativar`).
  `Usuario` é diferente por decisão de produto: `DELETE /usuarios/{id}` existe de verdade (hard
  delete), guardado só por "não pode excluir a própria conta" e "não pode excluir/rebaixar o
  último admin ativo" — ver `UsuarioService.excluir`/`atualizar`
- Não criar endpoint de auto-registro de usuário — ferramenta interna, não app de cliente final;
  usuário novo só entra via `POST /usuarios` (admin-only) ou o bootstrap inicial
- Não guardar senha em texto plano nem logar — sempre `BCryptPasswordEncoder`
- Não deixar mensagem de login revelar se o email existe — sempre "email ou senha inválidos"

## Problemas conhecidos

- Testes de `service`/`controller`/`messaging` usam Testcontainers (Postgres + RabbitMQ reais
  efêmeros) — **exigem Docker rodando**. Sem Docker, `mvn test` falha com
  `ContainerFetchException`, não é bug do código.
- Se o Docker for muito recente e o Testcontainers reclamar de "client version X too old", é a
  versão do `docker-java` embutida no Testcontainers não negociando com a API do daemon —
  resolvido fixando `testcontainers-bom` numa versão recente no `pom.xml` (hoje: 1.21.4), não
  mexendo no Docker.
- `IntegrationTestBase` usa o padrão "singleton container" (start manual em bloco estático), não
  `@Testcontainers`/`@Container` — achado real (2026-07-21): com a anotação, os containers
  estáticos eram parados ao final da PRIMEIRA classe de teste a rodar, quebrando conexão
  ("Connection refused") pras classes seguintes, mesmo containers herdados via campo estático
  compartilhado. Ver `.claude/docs/standards/testing.md`.
- Testes que afirmam sobre **conteúdo de fila** (não estado de banco) precisam purgar a fila em
  `@BeforeEach` (`RabbitAdmin.purgeQueue`) — containers persistem pela suíte inteira agora, e
  qualquer `ClienteService.criar()` (inclusive de `ClienteServiceTest`/`ClienteControllerTest`)
  publica `cliente.cadastrado` de verdade.

## Estado

Ver `.claude/checklists/active/` — **ler essa pasta primeiro ao começar uma sessão nova.**
Cada arquivo migra para `.claude/checklists/done/` quando resolvido.
Decisões de produto em aberto (não bloqueantes): `.claude/checklists/active/decisoes-produto.md`.

## Workflow de desenvolvimento

```
/davi-core:architect → aprovação → implementar (/davi-core:tdd) → /davi-core:review → /davi-core:commit
```
