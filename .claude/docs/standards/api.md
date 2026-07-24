# Standard de API

Derivado do módulo `cadastro-clientes` (primeiro endpoint do serviço), 2026-07-20.

## Recurso e verbos

- Recurso no plural, em português (`/clientes`), sem verbo na URL — a ação vem do verbo HTTP
- `POST /clientes` → 201 + header `Location` apontando pro recurso criado + corpo com o recurso
- `GET /clientes/{id}` → 200 | 404
- `GET /clientes` → 200, paginado (`Pageable` do Spring Data, `?page=&size=&sort=`)
- `PUT /clientes/{id}` → 200 | 404 | 422 — substitui os campos editáveis, nunca campos imutáveis
  (ex.: `documento`/CPF não existe no DTO de update, não é "ignorado silenciosamente")
- Estado que muda de forma restrita (soft delete, ativação) vira `PATCH /clientes/{id}/<ação>`,
  não `DELETE` — nunca é de fato destrutivo, e fica **idempotente**: repetir a chamada não
  quebra nem lança erro (ver `/davi-backend:idempotency-design`)

## DTO nunca é entity

- Toda entrada/saída da API é um `record` em `dto/`, nunca a entity JPA (`schema-dto-separation`)
- Um DTO por operação quando o formato difere (`ClienteCreateRequest` tem `documento`,
  `ClienteUpdateRequest` não) — não força os dois a compartilhar um DTO genérico
- Mapeamento entity → response via `static from(Entity)` no próprio record de resposta — só
  cria uma classe `Mapper` separada quando houver mapeamento nas duas direções ou lógica não
  trivial o bastante pra justificar

## Validação

- Bean Validation (`jakarta.validation`) direto nos campos do record de request
- Regra de domínio que uma anotação padrão não cobre (ex.: dígito verificador de CPF) vira
  `@Constraint` customizado em `validation/` — nunca `if` solto no service pra isso
  (`domain-validation-placement`: validação de **formato/forma** do dado mora no DTO; validação
  de **regra de negócio** que depende de estado (ex.: documento já cadastrado) mora no service)

## Erros — formato único

Todo erro da API responde `ErroResponse { status, erro, mensagem, campos? }`, mapeado num
`@RestControllerAdvice` central (nunca `try/catch` espalhado nos controllers):

| Situação | Status | `erro` |
|---|---|---|
| Exceção de domínio "não encontrado" | 404 | `<entidade>_nao_encontrado` |
| Exceção de domínio "conflito" (ex.: duplicata) | 409 | `<motivo>` |
| `@Valid` falhou | 422 | `validacao_falhou`, com `campos` populado |
| Qualquer exceção não mapeada | 500 | `erro_interno`, mensagem genérica — nunca stack trace |

## Paginação

`Page<T>` do Spring Data **nunca** é serializado direto — o próprio framework avisa que o
formato interno não tem contrato estável entre versões. `@EnableSpringDataWebSupport
(pageSerializationMode = VIA_DTO)` na classe de aplicação serializa como `PagedModel`
(`content` + `page` com metadata), formato estável.

## Dados sensíveis (PII)

CPF, email, telefone nunca aparecem em mensagem de exceção sem mascaramento — mensagem de
exceção pode acabar em log. Ver `DocumentoJaCadastradoException`.
