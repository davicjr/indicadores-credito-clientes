# Standard de banco de dados

Derivado da primeira migration (`V1__cria_tabela_clientes.sql`), 2026-07-20.

## Migration é a fonte de verdade

`ddl-auto: validate` (nunca `update`/`create`) — o schema nasce da migration Flyway, a entity
JPA só descreve o que já existe. Divergência entre entity e migration falha alto na inicialização
da aplicação (Hibernate valida no boot), nunca silenciosamente diverge em produção.

## Convenção de nomes

- Tabela: nome da entity, plural, snake_case (`clientes`)
- Coluna: `@Column(name = "...")` **explícito sempre que o nome do campo Java tem dígito**
  (ex.: `atrasos30a59Dias` → `atrasos_30_59_dias`) — a conversão automática do Spring
  (camelCase → snake_case) não é confiável com números embutidos no nome; nos demais campos o
  padrão automático é usado, mas ainda assim preferir explícito quando a migration for escrita
  antes da entity (evita depender da conversão implícita bater 100% com o que foi escrito à mão)
- Constraint nomeada explicitamente (`uk_clientes_documento`), nunca deixada pro nome
  autogerado do banco — nome autogerado muda entre execuções/bancos e dificulta debugar

## Chave primária

`UUID` gerado na aplicação (`UUID.randomUUID()` no service), não pelo banco (`gen_random_uuid()`
ou serial) — o id já existe antes do `save()`, então o objeto retornado imediatamente após criar
tem id estável, sem precisar reconsultar.

## Value object agrupado → `@Embeddable`

Quando um grupo de colunas representa um conceito coeso que aparece em outro lugar do sistema
com a mesma fronteira (aqui: `dados_financeiros`, que é literalmente como o contrato de evento
assíncrono agrupa os mesmos campos), modelar como `@Embeddable` em vez de espalhar os campos
soltos na entity principal. Mantém a entity principal enxuta e a fronteira do conceito visível
no código, não só na cabeça de quem escreveu.

## Soft delete

Nunca `DELETE` de registro de domínio (cliente de banco não desaparece). Campo `ativo BOOLEAN
NOT NULL DEFAULT TRUE` + índice (`idx_clientes_ativo`) — toda query de listagem/leitura "normal"
filtra por `ativo = true` no repository (`findByAtivoTrue`), nunca no service via filtro em
memória (mais caro, não usa o índice).

## Nulabilidade reflete o domínio real, não o mínimo do banco

Campo aceita `NULL` só quando o domínio realmente tem essa ambiguidade (ex.: `renda_mensal` —
"não informado" é diferente de "renda zero", mesmo racional do contrato de evento com o
`indicadores-credito-dados`). Os demais campos financeiros são `NOT NULL` porque o contrato os
declara obrigatórios.
