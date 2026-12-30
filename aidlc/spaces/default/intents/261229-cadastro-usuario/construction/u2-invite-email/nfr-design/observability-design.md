# Desenho de observabilidade: U2 `u2-invite-email`

Fontes: `observability-requirements.md`, `functional-spec.md` F6, `contract-summary.md` C5 e C12, `tech-stack-decisions.md` e `nfr-design-questions.md`.

## OD-1. Métricas

`InviteEmailPurgeMetrics` registra na subida:

| Métrica | Quando muda |
|---|---|
| `invite_email_purge_runs_total{result="success"}` e `{result="failure"}` | no fim de cada rodada |
| `invite_email_purged_total` | a cada lote |
| `invite_email_purge_last_success_seconds` | no sucesso; começa na hora da subida |

## OD-2. Alerta

- **Local**: `InviteEmailPurgeStale`, em `infra/observability/waitlist-alerts.yml` [Q3], igual ao da lista de espera: mais de 3 horas desde o último sucesso, ou a métrica ausente por 3 horas com a API no ar. Casos novos em `waitlist-alerts.test.yml`.
- **AWS**: `invite-email-purge-stale`, em `waitlist.tf`, com 3 horas seguidas sem rodada certa e dado ausente contando como falha. A métrica de rodadas entra na lista do agente, e o alarme, na lista de alarmes.
- `WaitlistAlarmParityTest` passa a comparar as cinco regras com os cinco alarmes.
- O texto do alerta aponta para `docs/runbooks/site-publication.md`, que ganha a linha dele.

## OD-3. Log

Uma linha por rodada: apagados, lotes, duração e, na falha, o estado do banco. A emissão continua com a linha de hoje.

## OD-4. Auditoria

Nenhum evento novo e nenhuma chave nova.

## OD-5. Indicador

O prazo de 24 horas é acompanhado pelo alerta, que chega 21 horas antes.
