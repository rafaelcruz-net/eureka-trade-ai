# Monitoramento: U2 `u2-invite-email`

Fontes: `observability-design.md`, `reliability-design.md` RD-2 e RD-3, `security-design.md` SD-5, `performance-design.md`, `scalability-design.md`, `logical-components.md`, `components.md`, `functional-spec.md` F6 e `contract-summary.md` C12.

## Metrics & KPIs

| Metric | Source | Threshold | Why it matters |
|---|---|---|---|
| `invite_email_purge_runs_total{result}` | API | nenhuma rodada certa em 3 horas | o prazo de 24 horas depende dela |
| `invite_email_purge_last_success_seconds` | API | mais de 3 horas atrás | regra local |
| `invite_email_purged_total` | API | — | quantos e-mails a limpeza apagou |

Só a primeira vai para o CloudWatch.

## Alerts

| Alert | Condition | Severity | Routes to |
|---|---|---|---|
| `InviteEmailPurgeStale`, local | 3 horas sem sucesso, ou métrica ausente com a API no ar | média | e-mail do fundador |
| `invite-email-purge-stale`, AWS | 3 horas seguidas sem rodada certa | média | tópico de alarmes de hoje |

Como o da lista de espera, o alarme da AWS nasce disparado e volta a OK cerca de 1 hora depois de a imagem nova subir, na primeira limpeza que o agente vê. O runbook `site-publication.md` ganha a linha com a ação: ver o log da limpeza e, se faltar pouco para 24 horas, reiniciar a API.

## SLIs / SLOs

| SLI | SLO target | Measurement window |
|---|---|---|
| E-mail de convite vencido apagado em até 24 horas, vigiado pelo alerta | 100% | 30 dias corridos |

## Logs & Tracing

Uma linha por rodada, com contagens e o identificador de correlação da rodada. Sem painel novo.
