---
feature: dashboard interativo com filtro cruzado
status: done
created: 2026-07-22
---

# Dashboard interativo com filtro cruzado

Checklist espelho — feature cross-repo, fonte de verdade completa em
`indicadores-credito-frontend/.claude/checklists/done/dashboard-filtro-cruzado.md`. Lado
`-clientes`: `GET /clientes/resumo` e `GET /clientes/distribuicao/{metrica}` ganham query params
opcionais `faixa`/`segmento`, recalculando os agregados só sobre o subconjunto filtrado.

## Tarefas
- [x] `ClienteRepository.buscarAtivos(faixa, segmento)` — mesma query null-safe de `buscar()`
- [x] `ClienteService.resumo(faixa, segmento)` / `distribuicaoPorMetrica(metrica, faixa, segmento)`
- [x] `ClienteController` — `@RequestParam(required = false)` faixa/segmento nos 2 endpoints
- [x] `GlobalExceptionHandler` — `MethodArgumentTypeMismatchException` → 400 `parametro_invalido`
- [x] Testes: filtro por faixa, por segmento, sem correspondência (zero, não erro), segmento
      não-numérico (400)

## Quality gates
- [x] `mvn test` passando (94/94)
- [x] `/davi-core:review` — sem risco de segurança novo (query parametrizada via `@Param` do JPA,
      mesma autorização de `/clientes/**`). `MethodArgumentTypeMismatchException` também corrige
      de graça o `GET /clientes?segmento=abc` pré-existente, que caía no 500 genérico antes
- [x] Verificado de ponta a ponta — curl real: `?faixa=Ruim` reduz 32→18 clientes, distribuição
      por segmento recalculada (9+9=18), `?segmento=abc` responde 400 `parametro_invalido`
- [x] `/davi-core:retro` — ver checklist de `-frontend`

## Notas

`findByAtivoTrue()` foi removido do `ClienteRepository` (ficou órfão) — os 2 call sites em
`ClienteService` (`resumo`, `distribuicaoPorMetrica`) passaram a usar `buscarAtivos(faixa,
segmento)`, chamada com `(null, null)` quando não há filtro (mesmo idioma já usado por
`listar(nome, faixa, segmento, pageable)`, sem overload de conveniência).
