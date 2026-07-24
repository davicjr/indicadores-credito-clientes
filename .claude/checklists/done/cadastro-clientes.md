---
feature: cadastro-clientes
status: done
created: 2026-07-20
---

# Cadastro de clientes (CRUD)

Primeiro módulo do serviço — fundação do roadmap. CRUD de `Cliente` (create/get/list/update +
inativar como soft delete) com `DadosFinanceiros` como `@Embeddable` (espelha o `dados_financeiros`
do contrato de evento). Sem auth ainda (módulo `autenticacao` vem depois) e sem mensageria ainda
(módulo `mensageria-eventos` vem depois). Aprovado via `/davi-core:architect` em 2026-07-20.

## Tarefas
- [x] `pom.xml` — Lombok e Testcontainers (postgresql + junit-jupiter), BOM fixado em 1.21.4
      (1.19.8 não negociava com Docker Engine 29/API 1.52 — "client version too old")
- [x] `db/migration/V1__cria_tabela_clientes.sql`
- [x] `model/DadosFinanceiros.java` + `model/Cliente.java`
- [x] `validation/Cpf.java` + `validation/CpfValidator.java` — checksum mod-11 real
- [x] `dto/{DadosFinanceirosRequest,DadosFinanceirosResponse,ClienteCreateRequest,ClienteUpdateRequest,ClienteResponse}.java`
- [x] `exception/{ClienteNaoEncontradoException,DocumentoJaCadastradoException,ErroResponse,GlobalExceptionHandler}.java`
- [x] `repository/ClienteRepository.java`
- [x] `service/ClienteService.java`
- [x] `controller/ClienteController.java`
- [x] `ClientesApplication.java` — não estava no plano original, faltava a classe
      `@SpringBootApplication` (achado só na hora de rodar o primeiro teste de integração)
- [x] `test/.../validation/CpfValidatorTest.java` (9 testes)
- [x] `test/.../service/ClienteServiceTest.java` (7 testes, Testcontainers)
- [x] `test/.../controller/ClienteControllerTest.java` (8 testes, MockMvc + Testcontainers)
- [x] `.claude/docs/standards/api.md`
- [x] `.claude/docs/standards/database.md`
- [x] CLAUDE.md — `/davi-backend:error-response-design` e `/davi-arquitetura:aggregate-boundary-design`
      somados às Skills-chave; seção "Problemas conhecidos" nova (Testcontainers precisa Docker)

## Quality gates
- [x] Testes passando — `mvn test`: 24/24
- [x] `/davi-core:review` aprovado (inclui security) — sem achado de severidade alta; CPF/PII
      mascarado em mensagem de exceção, sem auth é risco temporário já rastreado no roadmap
- [x] Verificado de ponta a ponta — `mvn spring-boot:run` real contra Postgres real do
      `docker-compose` do `-infra`: POST 201, GET 200/404, POST CPF inválido 422 (campo
      detalhado), POST duplicado 409 (CPF mascarado `***35`), GET lista paginada (`content`+`page`),
      PATCH inativar 200 + some da listagem depois
- [ ] `/davi-core:retro` — roda ao fechar o roadmap inteiro do serviço (mensageria-eventos e
      autenticacao ainda faltam), não a cada módulo — mesmo padrão do `-dados`

## Notas
- Endpoints ficam sem autenticação até o módulo `autenticacao` do roadmap — risco temporário
  aceito e rastreado, não esquecimento.
- `documento` (CPF) é imutável após o cadastro — `ClienteUpdateRequest` nem tem o campo.
- `Page<T>` nunca serializado direto — `@EnableSpringDataWebSupport(pageSerializationMode =
  VIA_DTO)`, achado durante a verificação real (Spring avisa no log que o formato padrão não é
  estável).
