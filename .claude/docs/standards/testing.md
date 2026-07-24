# Standard de testes

Derivado da suíte do módulo `cadastro-clientes` (primeira suíte do serviço), 2026-07-20.

## Nunca mockar persistência (nem fila)

Toda classe que fala com o banco ou com o RabbitMQ (`service`, `controller`, `messaging`)
estende
[`IntegrationTestBase`](../../../src/test/java/com/indicadorescredito/clientes/IntegrationTestBase.java)
— Postgres e RabbitMQ reais e efêmeros via Testcontainers. Mock de repository/persistência ou de
fila esconde exatamente o tipo de bug que costuma explodir em produção (constraint de banco,
comportamento real do Hibernate, formato real de mensagem) — ver `/davi-core:tdd`. Custo
assumido: **exige Docker rodando** (ver "Problemas conhecidos" no `CLAUDE.md`).

**Padrão "singleton container", não `@Testcontainers`/`@Container`.** Achado real rodando a
suíte inteira (mensageria-eventos, 2026-07-21): com `@Container` + `@Testcontainers`, mesmo
containers estáticos herdados desta base eram parados ao final da primeira classe de teste a
rodar — sharing via campo estático não implica sharing de ciclo de vida entre classes diferentes
no JUnit5. `IntegrationTestBase` inicia os containers manualmente num bloco estático (sem
anotação de ciclo de vida) — inicia uma vez por JVM, Ryuk limpa no fim da suíte inteira, nunca
por classe.

## Pirâmide: CRUD é integração-only, e está certo assim por ora

O CRUD de `Cliente` (`ClienteServiceTest`, `ClienteControllerTest`) não tem camada de unit test
pura porque as regras de negócio hoje são triviais o bastante (documento duplicado, ativo/inativo)
que isolar do Spring context não pagaria o custo de mais um duplo de teste — a suíte de
integração já é rápida o suficiente. Isso é uma decisão explícita, não uma lacuna: se uma regra
de negócio ficar complexa o bastante para valer a pena testar sem subir o Postgres, ela quebra
pra fora do service (ex.: função pura) e ganha teste unitário dedicado, no padrão já usado em
[`CpfValidatorTest`](../../../src/test/java/com/indicadorescredito/clientes/validation/CpfValidatorTest.java)
(unitário puro, sem Spring, sem Testcontainers).

**Módulos futuros não herdam essa isenção automaticamente.** Lógica de transformação pura —
parsing/validação do payload do evento `score.calculado` (`mensageria-eventos`), claims/assinatura
de JWT (`autenticacao`) — deve nascer com teste unitário puro, porque ali a lógica não depende de
estado de banco e um mock/stub simples já cobre o caso sem esconder comportamento real de
infraestrutura (`/davi-backend:test-pyramid-for-apis`).

## Fixtures

Cada teste monta seu próprio request válido (`requestValido(documento)`) com CPF diferente por
teste — evita colisão de `unique` no Postgres real entre testes da mesma classe, sem precisar de
`@Transactional` rollback ou limpeza manual de tabela.

**Fila é estado compartilhado entre classes de teste, banco não é (por causa do CPF único).**
Como os containers agora persistem pela suíte inteira (ver seção anterior), e qualquer
`ClienteService.criar()` publica `cliente.cadastrado` de verdade — inclusive o de
`ClienteServiceTest`/`ClienteControllerTest`, que não têm nada a ver com mensageria — todo teste
que afirma sobre o **conteúdo da fila** precisa purgar antes (`RabbitAdmin.purgeQueue`, em
`@BeforeEach`). Teste que só afirma sobre o **estado do banco** (ex.: `Cliente` atualizado) não
precisa, porque CPF único já isola por linha.

## Todo DTO de resposta ganha teste do JSON de verdade, não só do objeto

Retro do serviço (2026-07-21): 3 dos bugs achados só na verificação manual eram exatamente esse
tipo — `ClienteResponse` sem os campos de score (objeto Java tinha, JSON não expunha),
`Instant` serializando como epoch numérico em vez de ISO-8601, resposta de erro do
`SecurityConfig` com charset errado (acento corrompido no corpo, não no objeto). Nenhum teste
que só monta o objeto e confere getters pega esse tipo de bug — é preciso afirmar sobre o corpo
HTTP real (`jsonPath` no MockMvc, ou payload cru recebido da fila). Regra: todo endpoint/evento
novo com campo nullable, `Instant`/`LocalDateTime`, ou resposta de erro fora do
`@RestControllerAdvice` (filtro de segurança, por exemplo) ganha pelo menos 1 asserção no corpo
serializado de verdade, não só no objeto retornado pelo service.

## Contrato entre serviços

Ainda não há teste de contrato automatizado (`contract-testing`) — a verificação hoje é: os
records de `messaging/` espelham `contrato-eventos.md` campo a campo (revisão manual no
`/davi-core:review`), e os testes de integração confirmam o formato real na fila (payload
`snake_case`, `dados_financeiros` aninhado). Automatizar contra o schema publicado é melhoria
futura, não bloqueante — o -dados já consome esse formato e funciona.
