# Especificação da infraestrutura: U2 `u2-invite-email`

Fontes: `security-design.md`, `performance-design.md`, `scalability-design.md` ED-2, `reliability-design.md` RD-2 e RD-4, `observability-design.md` OD-2, `logical-components.md`, `components.md`, `functional-spec.md` F6, `contract-summary.md` C12 e `infrastructure-design-questions.md`.

## Deployment

| Facet | Choice | Rationale |
|---|---|---|
| Computação | os contêineres de hoje | a limpeza roda dentro da API |
| Rede | nada novo | as rotas são as mesmas |
| Armazenamento | nenhuma migração | a coluna veio na U1 |
| Ambientes | local, CI e carga | nada é publicado |
| IaC | tamanho do agendador, um alarme e uma métrica no agente, sem `apply` | OD-2, ED-2 [Q1] |

### Configuração

| Item | De | Para | Onde |
|---|---|---|---|
| `SCHEDULER_POOL_SIZE` da API | 25 | 26 | `application.yml`, `docker-compose.yml`, `infra/terraform/main.tf`, `apps/site/README.md`, o comentário do `.env.example` e o mínimo da API |

O worker não muda. Nenhuma variável nem segredo novo; a emissão usa `MEMETRADE_REQUEST_DIGEST_HMAC_KEY`, que a API já exige desde a U1. Quem define `SCHEDULER_POOL_SIZE=25` no próprio `.env` precisa trocar para 26, senão a API não sobe; `docs/runbooks/cadastro-local.md` avisa.

### Terraform

| Recurso | Mudança |
|---|---|
| `modules/observability/waitlist.tf` | alarme `invite-email-purge-stale`: 3 períodos de 1 hora sem rodada certa, dado ausente conta como falha, aviso no tópico de hoje |
| `modules/observability/app-metrics.tf` | `invite_email_purge_runs_total` por resultado, e o alarme na lista de alarmes |
| `main.tf` | `SCHEDULER_POOL_SIZE = "26"` |
| `tests/` | casos do alarme e do tamanho do agendador |

## Infrastructure Services

| Service | Role | Configuration | Notes |
|---|---|---|---|
| PostgreSQL de hoje | banco e trava da limpeza | tabela `shedlock` de hoje | sem mudança |
| CloudWatch | alarme da limpeza | uma métrica, com dois valores de resultado, e um alarme | menos de US$ 2 por mês |

## Shared Infrastructure

| Shared Resource | Owner Unit | Consumer Units | Access Boundary |
|---|---|---|---|
| Chave da marca do corpo | U1 | U2, U4, U6, U7 | só por `RequestDigest` |
| Arquivo de alertas `waitlist-alerts.yml` | intent `261221-site-comercial` | U2 | uma regra a mais, sem mudar as quatro de hoje |
| Declaração do prazo da limpeza | U2 | U3 | a U3 acrescenta a linha do catálogo |

## O que a U3 recebe

- A linha do e-mail do convite no catálogo de prazos e na política v6.
- No runbook: o comando para apagar os e-mails de convites encerrados, se uma volta durar mais de 24 horas.

## Segurança da mudança

Nenhuma permissão, porta, rede ou cifra muda. Risco: subir a API com o agendador em 25 a impede de iniciar; o teste que lê os três arquivos cobre isso. A volta é a imagem anterior, que aceita 26.
