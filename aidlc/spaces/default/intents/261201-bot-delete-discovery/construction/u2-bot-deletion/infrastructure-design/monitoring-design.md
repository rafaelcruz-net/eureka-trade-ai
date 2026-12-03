# Desenho de monitoramento — U2 `u2-bot-deletion`

Implementa o `observability-design.md` deste Unit no ambiente que já existe. Pela Q3 dos requisitos, não há alerta novo.

## Metrics & KPIs

| Metric | Source | Threshold | Why it matters |
|---|---|---|---|
| `bot_deletions{outcome,market}` | API, `/actuator/prometheus` | sem limite; acompanhamento | Mostra se as pessoas usam a exclusão e quantos rascunhos foram apagados (NFR5.1) |
| `bot_deletion_undos{outcome}` | API | sem limite; `EXPIRED` alto sugere que o aviso é curto demais | Mede o desfazer (NFR5.2) |
| `bot_deletion_refusals{reason,operation}` | API | sem limite; `CONFLICT` ou `TENANT_MISMATCH` crescendo pedem investigação manual | Mede recusas, disputas e tentativas contra outras contas (NFR5.3) |
| `bot_deletion_audit_failures{cause}` | API | sem limite; qualquer valor acima de zero é olhado no log | Mostra perda de evento de auditoria limitada (NFR5.7) |
| `bot_cycles_skipped_deleted` | worker | sem limite | Ciclos que encontraram a marca (NFR5.4) |

Esses nomes ainda não entram na lista de permissão do CloudWatch Agent (`app_metric_declarations`). Levá-los ao CloudWatch, se o fundador quiser, é decisão do Observability Setup deste intent. Até lá, ficam no endpoint da API e do worker, no ambiente local e na CI.

## Alerts

| Alert | Condition | Severity | Routes to |
|---|---|---|---|
| — | nenhum alerta novo (Q3 dos requisitos) | — | — |

## SLIs / SLOs

| SLI | SLO target | Measurement window |
|---|---|---|
| p95 de `GET /api/v1/pnl/by-mode` com 30% de bots excluídos | ≤ 1 s (limite atual do cenário `pnl-by-mode`) | um run do `load-test` por SHA implantado |
| Limites do cenário `u5` com 30% de bots excluídos | os de `U5_LIMITS` | um run do `load-test` por SHA implantado |

## Logs & Tracing

- **Linhas de log.** Saem no formato `key=value`, com o `correlationId` no MDC: `BOT_DELETED`, `BOT_DELETION_UNDONE`, `BOT_DELETE_REFUSED`, `BOT_DELETION_AUDIT_FAILED` e `CYCLE_SKIPPED_DELETED`.
- **Destino.** Vão para o mesmo grupo de logs do CloudWatch da tarefa `api_worker`.
- **Restrições.** Nenhum nome de bot ou chave de idempotência.
- **Tracing.** Não há rastreamento distribuído novo. O `correlationId` do pedido segue na tarefa do `DeletionAuditExecutor`.
- **Painel.** Nenhum painel novo.

## Sources

- `nfr-design/observability-design.md` deste Unit.
- `nfr-requirements/observability-requirements.md` e `performance-requirements.md`.

## Assumptions & Open Questions

None.
