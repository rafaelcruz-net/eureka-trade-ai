## Review

**Verdict:** READY
**Reviewer:** aidlc-architecture-reviewer-agent
**Date:** 2026-12-03T17:37:23Z
**Iteration:** 1
**Verdict Dictated:** no

### Findings

| ID | Severity | Location | Finding | Required action | Status |
|---|---|---|---|---|---|
| R-01 | Major | aidlc/spaces/default/intents/261201-bot-delete-discovery/construction/u2-bot-deletion/nfr-design/scalability-design.md > NFR4.8; logical-components.md > Raio de impacto > Auditoria; security-design.md > SD-3 | O desenho afirma que a exclusão ocupa no máximo 1 das 2 conexões do pool `pnl-mismatch-audit` e que "a divergência do P&L REAL fica sempre com a outra". O código não sustenta isso. Esse pool já é usado por três executores: o `ReconciliationAuditGate` (`properties.poolSize()` = 2 threads, `application.yml` `mismatch-audit.pool-size: 2`), o `ReadRefusalAudit` (1 thread) e agora o `DeletionAuditExecutor` (1 thread). São 4 threads para 2 conexões. Cada escrita pode segurar a conexão por até 200 ms. O `ReadRefusalAudit` e o novo executor podem ocupar as duas conexões ao mesmo tempo. O `ReconciliationAuditGate` espera 250 ms, desiste, e o alarme `REAL_PNL_RECONCILIATION_MISMATCH` é perdido. O modo de falha é a rajada de tentativas contra bots de outras contas que a Q2 quis conter: ela pode apagar o sinal de divergência do P&L REAL. A Q2 recusou a opção B (pool de 3) com base nessa garantia. | Ou provar a garantia com um mecanismo, por exemplo um limite de conexões do `DeletionAuditExecutor` somado ao do `ReadRefusalAudit` (semáforo compartilhado, ou fila única com 1 thread para os dois) ou uma conexão reservada para o `ReconciliationAuditGate`; ou subir o pool para 3 e atualizar o orçamento do PostgreSQL (70 de 100, 81 com o REAL). Reescrever o NFR4.8 e o Raio de impacto com a contagem real de threads por pool, e acrescentar um IT que sature o executor da exclusão e o `ReadRefusalAudit` e confira que o `ReconciliationAuditGate` ainda escreve. | New |
| R-02 | Minor | aidlc/spaces/default/intents/261201-bot-delete-discovery/construction/u2-bot-deletion/nfr-design/security-design.md > SD-3 > Executor | O prazo de 200 ms conta "de quando a tarefa começa", e a fila tem 64 posições com 1 thread. Uma tarefa pode esperar na fila até 63 × (até 250 ms de conexão + 200 ms de escrita), perto de 28 s. O evento é gravado muito depois da recusa, com `createdAt` atrasado, e a impressão digital de uma hora pode se comportar de forma diferente na virada da janela. O desenho não define esse atraso máximo nem o descarte de tarefa velha. | Definir um prazo de validade da tarefa na fila (por exemplo, descartar e contar em `DEADLINE` a tarefa com mais de 1 s de espera) ou registrar o atraso máximo aceito. | New |
| R-03 | Minor | aidlc/spaces/default/intents/261201-bot-delete-discovery/construction/u2-bot-deletion/nfr-design/security-design.md > SD-2 item 5; logical-components.md | `pnl.web` passa a depender de `bots.api`, enquanto `bots.application.BotDirectoryImpl` já depende de `pnl.api`. Isso fecha uma dependência nos dois sentidos entre os módulos `pnl` e `bots`. Não achei regra ArchUnit de ciclo entre módulos, e a `BotsArchitectureTest.otherModuleInternals` já permite `pnl.api`, então nada falha hoje. O desenho não registra o ciclo como aceito. | Registrar a dependência bidirecional (`pnl.web` → `bots.api` e `bots` → `pnl.api`) como decisão, com a regra ArchUnit que impede que cresça além desses dois pontos. | New |

### Validation Tool Results

| Tool | Result | Interpretation |
|---|---|---|
| required-sections | Não executado por este revisor (o orquestrador roda os sensores no gate). | Conferi à mão: todos os artefatos têm `## Sources` e `## Assumptions & Open Questions`. |
| upstream-coverage | Conferência manual | Os NFR4.1 a NFR4.8, NFR10.1 a NFR10.6, NFR1.1, NFR2.1, NFR3.1 a NFR3.10 e NFR5.1 a NFR5.7 aparecem no `traceability.json`. |
| linter, type-check, traceability | Não executados por este revisor | Sem resultado para citar. |

### Summary

O desenho é coerente e implementável: ordem de trava, transação única, 404 de tempo igual e anti-junção com a marca batem com o código lido (`LockOrder`, `RateLimitedAuditPublisher`, `PnlController.refuseNotFound`). A fragilidade é a garantia de que a exclusão nunca tira a conexão do alarme de divergência do P&L REAL: o pool de 2 conexões já tem 3 threads de escrita antes da U2, e a U2 soma a quarta. Com 1 Major e 2 Minor, o veredicto é READY, mas o Major deve ser resolvido ou aceito de forma explícita no gate.
