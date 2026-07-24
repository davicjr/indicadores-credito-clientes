---
feature: autenticacao
status: done
created: 2026-07-21
---

# Autenticação: Spring Security + JWT

Terceiro e último módulo do roadmap. `-clientes` emite e valida JWT (HS256), protege todo
`/clientes/**`, RBAC mínimo (criação de usuário é admin-only). Contrato completo em
`indicadores-credito-infra/docs/contrato-autenticacao.md`. Aprovado via `/davi-core:architect`
em 2026-07-21.

## Tarefas
- [x] `pom.xml` — `spring-boot-starter-security`, `jjwt-api`/`jjwt-impl`/`jjwt-jackson`,
      `spring-security-test`
- [x] `db/migration/V3__cria_tabela_usuarios.sql`
- [x] `model/Papel.java` (enum) + `model/Usuario.java`
- [x] `repository/UsuarioRepository.java`
- [x] `security/JwtService.java` — gera/valida token, expiração 1h (9 testes unitários puros)
- [x] `exception/CredenciaisInvalidasException.java` + `EmailJaCadastradoException.java`
- [x] `service/UsuarioService.java` + `service/AuthService.java`
- [x] `security/SecurityConfig.java` + `security/JwtAuthenticationFilter.java`
- [x] `dto/{LoginRequest,LoginResponse,UsuarioCreateRequest,UsuarioResponse}.java`
- [x] `controller/AuthController.java` + `controller/UsuarioController.java`
- [x] `config/BootstrapAdminRunner.java`
- [x] `.env`/`.env.example` — `JWT_SECRET`, `JWT_EXPIRACAO_MINUTOS`, `ADMIN_EMAIL`,
      `ADMIN_PASSWORD` (gerados via `/davi-core:gen-env`)
- [x] `ClienteControllerTest.java` — `comAuth()` anexa JWT de teste em todo request + teste
      `criarSemTokenRetorna401`
- [x] `AuthControllerTest.java` + `UsuarioControllerTest.java` novos
- [x] `.claude/docs/standards/security.md` — auth/RBAC de "decidido" para "implementado", rate
      limiting revisitado (adiado de novo, motivo atualizado)
- [x] CLAUDE.md — aviso de endpoint aberto removido, skills novas, diagrama atualizado

## Quality gates
- [x] Testes passando — `mvn test`: 42/42
- [x] `/davi-core:review` aprovado (inclui security) — 2 achados corrigidos antes de fechar (ver
      Notas)
- [x] Verificado de ponta a ponta — `mvn spring-boot:run` real: bootstrap do admin confirmado no
      log, login real, `GET /clientes` sem token → 401, com token → 200, `POST /usuarios` com
      token de analista → 403, com token de admin → 201
- [x] `/davi-core:retro` — fecha o roadmap inteiro do serviço (cadastro-clientes +
      mensageria-eventos + autenticacao)

## Notas
- Sem endpoint de auto-registro — ferramenta interna, não app de cliente final.
- Rate limiting em `/auth/login` continua adiado conscientemente — decisão registrada em
  `security.md`, não implícita.
- **2 bugs reais achados só na verificação de ponta a ponta, nenhum pego pelos testes**
  (MockMvc não bate exatamente com um `HttpServletResponse` real escrito à mão fora do fluxo
  Spring MVC normal):
  1. `AuthenticationEntryPoint`/`AccessDeniedHandler` escreviam a resposta sem
     `setCharacterEncoding("UTF-8")` — acento saía corrompido (`getWriter()` cai no encoding
     padrão da plataforma sem isso).
  2. Sem `UserDetailsService` próprio definido, o Spring Boot autoconfigurava um usuário
     in-memory com senha aleatória no boot ("Using generated security password") — ruído sem
     função real (autenticação aqui é 100% via claims do JWT). Resolvido excluindo
     `UserDetailsServiceAutoConfiguration` explicitamente.
