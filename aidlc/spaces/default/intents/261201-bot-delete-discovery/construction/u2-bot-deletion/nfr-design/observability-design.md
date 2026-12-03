# Desenho de observabilidade — U2 `u2-bot-deletion`

Base: `nfr-requirements/observability-requirements.md` (NFR5.1 a NFR5.7).

## OD-1 — Métricas

A classe `BotDeletionMetrics` (`bots.infra`) registra os contadores no `MeterRegistry` da API. O worker registra só o contador do ciclo pulado.

| Métrica | Rótulos (valores fixos) | Onde conta |
|---|---|---|
| `bot_deletions` | `outcome` (`MARKED`, `HARD_DELETED`), `market` (`PAPER`, `REAL`) | `BotDeletionService`, depois do commit |
| `bot_deletion_undos` | `outcome` (`UNDONE`, `EXPIRED`) | `BotDeletionService`, depois do commit ou no `catch` da janela vencida |
| `bot_deletion_refusals` | `reason` (`STATE_ACTIVE`, `STATE_PAUSED`, `STATE_CLOSING_PENDING`, `OPEN_POSITION`, `REAL_NOT_AVAILABLE`, `CONFLICT`, `TENANT_MISMATCH`), `operation` (`DELETE`, `UNDO`) | no `catch` da recusa e no caminho do 404 de outra conta |
| `bot_deletion_audit_failures` | `cause` (`QUEUE_FULL`, `DEADLINE`, `CONNECTION_TIMEOUT`, `ERROR`) | `DeletionAuditExecutor` |
| `bot_cycles_skipped_deleted` | nenhum | `CycleRunner` (worker) |

- Os contadores com todos os rótulos são pré-registrados no arranque, para a série existir com zero.
- Nenhum rótulo leva id de bot, de pessoa ou de tenant.
- O teste `BotDeletionMetricsTest` confere os nomes, os rótulos e as contagens de cada caminho.

## OD-2 — Logs

- **Formato.** As linhas seguem o padrão `key=value` do módulo, com o `correlationId` no MDC:
  - `event=BOT_DELETED botId=… market=… outcome=MARKED|HARD_DELETED` (INFO);
  - `event=BOT_DELETION_UNDONE botId=…` (INFO);
  - `event=BOT_DELETE_REFUSED botId=… reason=…` (INFO; `reason=CONFLICT` em WARN);
  - `event=BOT_DELETION_AUDIT_FAILED cause=… exceptionClass=…` (ERROR);
  - `event=CYCLE_SKIPPED_DELETED botId=…` (INFO, no worker).
- **Restrições.** Sem nome do bot, carteira, chave de idempotência ou cabeçalhos. Um teste captura o log e confere isso.

## OD-3 — Alertas e painéis

- Nenhum alerta novo e nenhuma regra em `infra/observability/` (Q3 dos requisitos).
- As métricas aparecem no `/actuator/prometheus` e no CloudWatch Agent como as demais, sem painel novo.

## Sources

- `nfr-requirements/observability-requirements.md`.
- Código lido: `bots/infra/DiscoveryMetrics.java`, `pnl/application/ReadRefusalAudit.java` (padrão do log de falha).

## Assumptions & Open Questions

None.
