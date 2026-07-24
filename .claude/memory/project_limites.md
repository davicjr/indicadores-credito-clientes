# Limites de tamanho por arquivo

Ponto de partida — ajustar aos tipos reais do projeto na primeira semana. Faixa confortável de
propósito (não o mínimo que cabe hoje) — o gatilho de dividir é responsabilidade misturada, não
bater no número.

## Serviço de clientes (Java/Spring Boot)

| Tipo | Limite | Ação se ultrapassar |
|---|---|---|
| `*Controller.java` | 140 linhas | extrair lógica pro service |
| `*Service.java` | 200 linhas | dividir por responsabilidade |
| `*Repository.java` | 80 linhas | queries custom demais → avaliar specification/criteria |
| Entity / DTO | 110 linhas | dividir em objetos de valor |
| Listener/Consumer de evento (`messaging/`) | 140 linhas | extrair handler por tipo de evento |
| `*Test.java` | 260 linhas | dividir por cenário |
| Qualquer outro arquivo | 260 linhas | avaliar divisão |

## Regra geral

Se um arquivo está chegando no limite, é sinal de que está fazendo coisas demais.
Perguntar: "essa classe tem uma única responsabilidade?" antes de dividir mecanicamente.
O limite existe pra pegar caso patológico, não pra forçar split de arquivo que só está crescendo
normalmente com o domínio.
