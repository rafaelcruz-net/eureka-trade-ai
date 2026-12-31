# Especificação da infraestrutura: U4 `u4-account-standing`

Fontes: `security-design.md`, `performance-design.md`, `scalability-design.md` ED-3, `reliability-design.md` RD-4 e RD-5, `observability-design.md` OD-1 e OD-4, `logical-components.md`, `components.md`, `functional-spec.md` F10, `contract-summary.md` C11 e C12 e `infrastructure-design-questions.md`.

## Deployment

| Facet | Choice | Rationale |
|---|---|---|
| Computação | os contêineres de hoje | nenhum serviço novo |
| Rede | nada novo | as rotas ficam na API, atrás do mesmo balanceador |
| Armazenamento | migração `0041` | tabela da recusa e listas de motivos mais largas (RD-4) |
| Ambientes | local, CI e carga | nada é publicado |
| IaC | tamanho do agendador, um alarme e uma métrica no agente, sem `apply` | ED-3, OD-4 [Q1] |

### Configuração

| Item | De | Para | Onde |
|---|---|---|---|
| `SCHEDULER_POOL_SIZE` da API | 26 | 27 | `application.yml`, `docker-compose.yml`, `infra/terraform/main.tf`, `apps/site/README.md`, o comentário do `.env.example`, `docs/runbooks/cadastro-local.md`, `docs/runbooks/site-publication.md` (seção 7) e o mínimo da API |

O worker continua em 32. A chave que liga o cadastro já chega à API e ao worker; esta parte confere isso num teste das composições e do Terraform, porque os dois precisam do mesmo valor. As chaves do CPF continuam só na API.

### Terraform

| Recurso | Mudança |
|---|---|
| `modules/observability/waitlist.tf` | alarme `account-standing-unreadable`: 3 falhas ou mais em 15 minutos, dado ausente não dispara, aviso no tópico de hoje |
| `modules/observability/app-metrics.tf` | `memetrade_account_standing_failures_total` na lista do agente, o alarme na lista de alarmes e o comentário de `memetrade_accounts` |
| `main.tf` | `SCHEDULER_POOL_SIZE = "27"` |
| `tests/` | casos do alarme, do agendador e da chave igual na API e no worker |

O `WaitlistAlarmParityTest` muda junto: as duas contagens de regras, o nome da métrica nova na busca e o runbook `cadastro-publicacao.md` para este alarme. A regra ganha os seus casos em `infra/observability/tests/waitlist-alerts.test.yml`.

## Infrastructure Services

| Service | Role | Configuration | Notes |
|---|---|---|---|
| PostgreSQL de hoje | recusa e travas | migração `0041` | uma linha pequena por conta recusada |
| CloudWatch | alarme das falhas de leitura | uma métrica e um alarme | menos de US$ 2 por mês |

## Shared Infrastructure

| Shared Resource | Owner Unit | Consumer Units | Access Boundary |
|---|---|---|---|
| Tabela da recusa | U4 | U5, U6, U7 | só por `identity.api` |
| Situação da conta | U4 | U5 e U7 | `AccountStandings`; a U7 acrescenta o bloqueio |
| Arquivo de alertas `waitlist-alerts.yml` | intent `261221-site-comercial` | U2, U3, U4 | uma regra a mais, sem mudar as de hoje |

## Segurança da mudança

Nenhuma permissão, porta, rede, segredo ou cifra muda. Dois riscos: com o agendador em 26 a API não sobe, e o teste que compara os arquivos cobre isso; com a chave ligada só na API, os bots de quem está recusado seguiriam comprando, e o teste da chave igual cobre isso.
