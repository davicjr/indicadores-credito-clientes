---
feature: dashboard real vs sobre o modelo
status: done
created: 2026-07-22
---

# Dashboard real vs Sobre o modelo

Cross-repo (`indicadores-credito-clientes` + `indicadores-credito-frontend`). Resolve a
confusão real do usuário entre "Carteira: 149.390" (base de treino, `-dados`) e "Clientes: poucos"
(cadastro real). Em vez de fingir os dois números serem a mesma coisa, separa em duas telas:
`/dashboard` (carteira real de clientes) e `/modelo` (avaliação do modelo sobre a base histórica —
conteúdo que hoje já existe em `/dashboard`, só realocado). Sem mudança em `Cliente`, mensageria
ou identidade — só uma leitura agregada nova sobre a tabela real.

## Tarefas
- [x] `indicadores-credito-clientes`: `ClienteRepository.findByAtivoTrue()`
- [x] `indicadores-credito-clientes`: `dto/ClienteResumoResponse.java`
- [x] `indicadores-credito-clientes`: `ClienteService.resumo()`
- [x] `indicadores-credito-clientes`: `GET /clientes/resumo` no controller
- [x] `indicadores-credito-clientes`: testes (service + controller — clientes ativos vs
      inativos, sem score, com score, agrupamento por faixa/segmento, 401 sem token)
- [x] `indicadores-credito-frontend`: `getResumoClientes()` em `clientes-api.ts`
- [x] `indicadores-credito-frontend`: `ResumoCarteira` ganha props opcionais (`rotuloTotal`,
      `legenda`), `scoreMedio` vira `number | null`
- [x] `indicadores-credito-frontend`: rota `/modelo` recebe o conteúdo atual do dashboard
- [x] `indicadores-credito-frontend`: `/dashboard` passa a buscar `getResumoClientes()`
- [x] `indicadores-credito-frontend`: Nav ganha link "Sobre o modelo" → `/modelo`
- [x] `indicadores-credito-frontend`: middleware protege `/modelo`

## Quality gates
- [x] Testes passando (78/78 em `-clientes`; 67 arquivos/192 testes + `tsc` limpo em `-frontend`)
- [x] `/davi-core:review` — sem risco de segurança novo (`/clientes/resumo` usa a mesma
      autenticação de `/clientes/**`, nenhum dado de identidade exposto além do já existente
      em `/clientes`, agregados não vazam registro individual)
- [x] Verificado de ponta a ponta — backend real via curl (`GET /clientes/resumo` refletindo
      32 clientes reais) + screenshot real dos dois dashboards (`/dashboard` com carteira real,
      `/modelo` com a base histórica)
- [x] `/davi-core:retro` — ver seção Notas

## Notas

Histórico da decisão: usuário notou a confusão real navegando a aplicação, chegamos a desenhar
um pivot maior ("Casos analisados" — remover identidade de Cliente, repropositar a mensageria)
e revertemos depois de perceber que o modelo é treinado na base histórica justamente pra
pontuar clientes NOVOS — os dois números nunca deveriam ser iguais. `Cliente` com identidade
continua fazendo sentido; o problema real era só a tela não separar as duas fontes.

**Retro (2026-07-22)**:
- O que funcionou: parar antes de implementar o pivot grande e escrever `docs/requisitos.md`
  formal (via `/davi-core:requisitos`) obrigou a articular a decisão por escrito — foi lendo
  esse texto formalizado que ficou óbvio o pivot estava errado, antes de qualquer código ser
  apagado. `/davi-core:architect` também ajudou a mapear o impacto real (15+ arquivos lidos)
  antes de decidir reverter.
- O que custou caro: o pivot abandonado gerou 4 commits de `docs/requisitos.md`/contrato que
  precisaram ser revertidos (`git revert`, não `reset --hard`, porque os 4 repos tinham
  trabalho concorrente não commitado no working tree — `reset --hard` teria destruído isso).
  Regra geral já aplicada a sessão inteira, reforçada aqui: nunca `git reset --hard` num repo
  com mudanças não commitadas de outra origem, mesmo pra desfazer só o próprio commit.
- Vira regra: quando o modelo é treinado numa base e serve pra pontuar entidades NOVAS
  (não as da base de treino), os dois datasets nunca devem convergir pro mesmo número — a UI
  precisa deixar isso explícito (rótulo + tela separada), não tratar como bug de sincronização.

### Adendo — Distribuição dos clientes por métrica (2026-07-22)

Follow-up pedido pelo usuário depois do fechamento acima: `/dashboard` real ficou sem os
gráficos de métrica que `/modelo` tem. Adicionado `GET /clientes/distribuicao/{metrica}`
(`ClienteService.distribuicaoPorMetrica`, binning por quantil sobre até 5 faixas, `MAX_FAIXAS`),
**sem** taxa de inadimplência — cliente ativo real ainda não tem resultado conhecido. 85/85
testes passando. Consumido pelo lado `-frontend` no mesmo checklist espelho lá.
