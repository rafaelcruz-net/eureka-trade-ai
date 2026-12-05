# Desenho de monitoramento — U4 `u4-real-close-delete`

Este documento implementa o `observability-design.md` desta Unit no ambiente que já existe. Pela Q3 dos requisitos, não há alerta novo.

## Metrics & KPIs

| Metric | Source | Threshold | Why it matters |
|---|---|---|---|
| `real_close_requests_total{result}` | worker | sem limite; `PARTIALLY_FAILED` crescendo pede conferir o log | Pedidos que terminam (NFR5.1) |
| `real_close_positions_total{status,reason}` | worker | sem limite; `NO_ROUTE` ou `FAILED` acima de zero é olhado no log | Situação final de cada posição (NFR5.2) |
| `real_close_waits_expired_total{reason}` | worker | sem limite; qualquer valor acima de zero é olhado no log | Itens que venceram a espera de 10 minutos (NFR5.3) |
| `real_close_holdings_unavailable_total{route}` | API e worker | sem limite; crescendo pede conferir a leitura das posições | Leituras de posições que falharam (NFR5.3) |
| `bot_deletion_refusals{operation,reason}` | API | sem limite | Recusas do pedido e da exclusão REAL (NFR5.4) |
| `bot_deletion_audit_failures{cause,operation}` | API | sem limite; qualquer valor acima de zero é olhado no log | Perda de evento de recusa (SD-4) |

Como na U2 e na U3, os nomes novos ainda não entram na lista do CloudWatch Agent (`app_metric_declarations`). Eles ficam no endpoint da API e do worker, no ambiente local e na CI.

## Alerts

| Alert | Condition | Severity | Routes to |
|---|---|---|---|
| `RealExecutionAmbiguousOrder` (existente) | ordem REAL ambígua mais antiga acima do limite atual; conta também as ordens `CLOSE_REQUEST` | atual | fundador (on-call único) |
| `RealOpsDivergenceOpen` (existente) | divergência do ledger REAL aberta; cobre as vendas de encerramento | atual | fundador |
| — | nenhum alerta novo (Q3 dos requisitos) | — | — |

## SLIs / SLOs

| SLI | SLO target | Measurement window |
|---|---|---|
| Pedidos presos em `OPEN` no fim do run | 0 | um run do `load-test` `real` por SHA implantado |
| Segunda transação para a mesma chave `requestId:mint` | 0 | um run do `load-test` `real` por SHA implantado |
| Diferença no ledger REAL depois do run | 0 | um run do `load-test` `real` por SHA implantado |
| p95 do `POST` do pedido e do `DELETE` de bot REAL | ≤ 1 s, só registrado e sem portão | um run do `load-test` `real` |

## Sources

- `construction/u4-real-close-delete/nfr-design/observability-design.md` (OD-1 a OD-3).
- `nfr-requirements/performance-requirements.md` e `nfr-requirements-questions.md` (Q3, Q4).
- `infra/observability/real-execution-alerts.yml` e `real-ops-alerts.yml`.

## Assumptions & Open Questions

None.
