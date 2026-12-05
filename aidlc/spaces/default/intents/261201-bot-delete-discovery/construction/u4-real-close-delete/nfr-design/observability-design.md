# Desenho de observabilidade — U4 `u4-real-close-delete`

## OD-1 — Métricas

Todas as métricas ficam na classe `realexecution/infra/CloseRequestMetrics`. As séries são pré-registradas no início com valor zero, e as etiquetas saem de listas fechadas.

| Métrica | Etiquetas | Quando conta | NFR |
|---|---|---|---|
| `real_close_requests_total` | `result`: `COMPLETED`, `PARTIALLY_FAILED` | só quando o recibo do RD-2 é inserido | NFR5.1 |
| `real_close_positions_total` | `status`: `CLOSED`, `NO_ROUTE`, `FAILED`; `reason`: `RealFailureCode`, motivos do item, `NONE` | quando cada posição termina | NFR5.2 |
| `real_close_waits_expired_total` | `reason` | quando uma espera vence | NFR5.3 |
| `real_close_holdings_unavailable_total` | `route`: `CLOSE_REQUEST`, `DELETE`, `JOB` | quando a leitura das posições falha | NFR5.3 |

As recusas da exclusão REAL e do pedido contam em `bot_deletion_refusals` e em `bot_deletion_audit_failures`, as métricas da U2. Elas ganham a operação `CLOSE_REQUEST` e os motivos novos, também pré-registrados (NFR5.4).

## OD-2 — Logs

- **Pedido aceito:** `Real close request accepted requestId=<id> botId=<id> items=<n>`.
- **Pedido terminado:** `Real close request finished requestId=<id> result=<r> closed=<n> failed=<n> noRoute=<n>`.
- **Espera vencida:** uma linha `WARN` com `requestId` e o motivo.
- **O que nunca entra:**
  - mint;
  - quantidade;
  - endereço;
  - assinatura;
  - chave;
  - nome do bot.

`RealCloseLogTest` confere a ausência de cada um. (NFR5.5)

## OD-3 — Alertas

- **Nenhum alerta novo.** `RealExecutionAmbiguousOrder` e `RealOpsDivergenceOpen` não filtram pela origem, então já cobrem as ordens `CLOSE_REQUEST`.
- **Prova.** Um teste confere que as métricas desses alertas contam uma ordem `CLOSE_REQUEST` ambígua.
- **CloudWatch.** As métricas novas entram na lista `app_metric_declarations` só se o responsável quiser vê-las no CloudWatch. Sem alerta, isso não é exigido.

(NFR5.6)

## Sources

- `nfr-requirements/observability-requirements.md` (NFR5.1 a NFR5.6).
- `infra/observability/real-execution-alerts.yml` e `real-ops-alerts.yml`.

## Assumptions & Open Questions

None.
