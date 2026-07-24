# Standards do projeto

Cada arquivo aqui detalha uma convenção que o CLAUDE.md só resume. **Standards são derivados
por projeto, nunca copiados prontos de outro** — o método vem das skills, o conteúdo vem do
contexto deste projeto.

Candidatos usuais (criar conforme a necessidade aparecer, não especulativamente):

| Arquivo | Quando criar |
|---|---|
| `api.md` | primeiro endpoint |
| `database.md` | primeira migration (Flyway) |
| `testing.md` | primeira suíte |
| `mensageria.md` | primeiro contrato de evento publicado/consumido (RabbitMQ) |

Regra de altitude: CLAUDE.md aponta, standard detalha, código obedece.
