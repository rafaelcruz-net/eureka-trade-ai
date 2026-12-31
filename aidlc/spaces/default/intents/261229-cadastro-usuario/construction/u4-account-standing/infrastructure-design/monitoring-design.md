# Monitoramento: U4 `u4-account-standing`

Fontes: `observability-design.md`, `reliability-design.md` RD-3, `security-design.md` SD-1 e SD-5, `performance-design.md`, `scalability-design.md`, `logical-components.md`, `components.md`, `functional-spec.md` F3 e F5 e `contract-summary.md` C11.

## Metrics & KPIs

| Metric | Source | Threshold | Why it matters |
|---|---|---|---|
| `memetrade_account_standing_failures_total` | API e worker | 3 em 15 minutos | rotas do convidado e compras param |
| `memetrade_accounts{state}` | API | — | quantas pessoas ainda não completaram, ou foram recusadas |
| `memetrade_registrations_completed_total{path="existing"}` | API | — | avanço de quem já tinha conta |
| `memetrade_registrations_refused_total{reason}` | API | — | motivo das recusas |

As quatro vão para o CloudWatch; as três últimas já estão na lista do agente. Só a de falhas de leitura ganha alarme, e ela conta só erro do banco e espera longa. Conta fora de uso ou não encontrada é recusada, mas não conta como falha.

## Alerts

| Alert | Condition | Severity | Routes to |
|---|---|---|---|
| `AccountStandingUnreadable`, local | 3 falhas ou mais em 15 minutos, somadas | alta | não envia; o ambiente local só confere a regra |
| `account-standing-unreadable`, AWS | igual | alta | tópico de alarmes de hoje |

A ação fica em `docs/runbooks/cadastro-publicacao.md`: ver o banco e as contas travadas; se não passar, desligar o cadastro. O alarme não nasce disparado.

## SLIs / SLOs

Nenhum novo. O erro `503` das rotas entra no indicador de disponibilidade de hoje.

## Logs & Tracing

Uma linha por envio do cadastro e uma por falha de leitura, sem conta nem dado pessoal, com o identificador de correlação. Sem painel novo.
