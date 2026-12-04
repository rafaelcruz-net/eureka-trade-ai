# Desenho de monitoramento — U3 `u3-real-discovery`

Implementa o `observability-design.md` desta Unit no ambiente que já existe. Pela Q3 dos requisitos, não há alerta novo.

## Metrics & KPIs

| Metric | Source | Threshold | Why it matters |
|---|---|---|---|
| `discovery_selected_tokens{mode="REAL",kind="DISCOVERY"}` | worker | sem limite; acompanhamento | Mostra quantos tokens a descoberta escolhe no REAL (NFR5.1) |
| `discovery_empty_cycles{mode="REAL"}` | worker | sem limite; a regra de 24 h da U5 cobre o caso | Ciclos REAL sem token (NFR5.1) |
| `discovery_cycle_unavailable{mode="REAL",reason="BLOCKLIST_UNAVAILABLE"}` | worker | sem limite; qualquer valor acima de zero é olhado no log | Ciclos que fizeram só saídas por falta da lista (NFR5.2) |
| `discovery_blocked_removed{mode="REAL"}` | worker | sem limite | Quantos tokens a lista tirou por ciclo (NFR5.4) |
| `bot_real_discovery_acceptances{origin}` | API | sem limite | Aceites gravados (NFR5.3) |
| `bot_real_discovery_acceptance_refusals{route}` | API | sem limite; crescendo pede conferir a tela | Recusas por falta do aceite (NFR5.3) |
| `bot_deletion_audit_failures{cause,operation}` | API | sem limite; qualquer valor acima de zero é olhado no log | Perda de evento de recusa (SD-2) |

Como na U2, esses nomes ainda não entram na lista de permissão do CloudWatch Agent (`app_metric_declarations`). Até o Observability Setup decidir, eles ficam no endpoint da API e do worker, no ambiente local e na CI.

## Alerts

| Alert | Condition | Severity | Routes to |
|---|---|---|---|
| — | nenhum alerta novo (Q3 dos requisitos); a regra de 24 h sem token, da U5, deve contar os dois modos | — | — |

## SLIs / SLOs

| SLI | SLO target | Measurement window |
|---|---|---|
| p95 do ciclo REAL em descoberta ÷ p95 do ciclo REAL com regra própria | ≤ 1,2, com pelo menos 500 ciclos em cada grupo | um run do `load-test` `real` por SHA implantado |
| Alvos atuais do cenário `real`, inclusive `CICLO-WORKER` | os de `real-stats.mjs` (ciclo ≤ 2.000 ms no p95) | um run do `load-test` `real` por SHA implantado |

## Logs & Tracing

- **Logs:** JSON estruturado, como hoje, com o `correlationId` do ciclo ou do pedido. As linhas novas são as do OD-2: seleção do ciclo REAL, aceite, recusa e perda de auditoria. Nenhuma leva mint bloqueado, motivo, autor, nome do bot ou chave de idempotência.
- **Tracing:** sem mudança.
- **Painel:** o painel do worker ganha o filtro de modo nos gráficos da descoberta.

## Sources

- `construction/u3-real-discovery/nfr-design/observability-design.md` (OD-1 a OD-3).
- `construction/u3-real-discovery/nfr-requirements/observability-requirements.md`.

## Assumptions & Open Questions

None.
