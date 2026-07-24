# Standard de segurança

Derivado via `/davi-service-eng:backend-standards` (Modo 1), 2026-07-20 — serviço já tinha
`cadastro-clientes` implementado sem essa passada cobrindo os 5 pontos de segurança de uma vez.

## Estratégia de autenticação

**Implementada** (módulo `autenticacao`, 2026-07-21) — Spring Security + JWT (HS256), claims
`sub`/`papel`/`iat`/`exp`, expiração 1h. `POST /auth/login` é o único endpoint público; todo o
resto exige `Authorization: Bearer`. Sem endpoint de auto-registro (ferramenta interna) — o
primeiro admin nasce de `BootstrapAdminRunner` (lê `ADMIN_EMAIL`/`ADMIN_PASSWORD` do `.env`, só
roda se a tabela `usuarios` estiver vazia); os demais usuários entram via `POST /usuarios`
(admin-only). Contrato completo em
`indicadores-credito-infra/docs/contrato-autenticacao.md`.

## Autorização (RBAC)

**Implementado** — 2 papéis (`ANALISTA`, `ADMIN`). `POST /usuarios` exige `ROLE_ADMIN`; todo o
resto de `/clientes/**` só exige estar autenticado (qualquer papel). Rejeição do
`JwtAuthenticationFilter`/regra de autorização nunca vaza pro `@RestControllerAdvice` padrão —
`SecurityConfig` tem `AuthenticationEntryPoint`/`AccessDeniedHandler` próprios devolvendo o
mesmo `ErroResponse` do resto da API (401/403 no mesmo formato de 404/409/422/500).

## Validação de entrada

Já implementado — Bean Validation em todo DTO de request + `@Cpf` (checksum mod-11 real, não só
formato) — ver `.claude/docs/standards/api.md`, seção "Validação". Sem `if` solto validando
formato no service; regra de negócio que depende de estado (documento já cadastrado) fica lá,
não aqui.

## Rate limiting

**Ainda não implementado, decisão consciente de adiar de novo** — agora COM identidade
disponível (diferente de antes), mas a plataforma continua sem tráfego real que justifique a
infraestrutura (bucket de rate limit por usuário, storage compartilhado se houver mais de uma
instância). `POST /auth/login` é o candidato óbvio quando entrar em escopo (força bruta de
senha). Gatilho de revisão: antes de expor o serviço fora de `localhost`/rede interna de dev.

## Auditoria de dependências

Implementado — `.github/dependabot.yml` (Maven + GitHub Actions, checagem semanal). Cobre CVE
conhecida em dependência direta/transitiva automaticamente, sem depender de alguém lembrar de
rodar `mvn versions:display-dependency-updates` manualmente.
