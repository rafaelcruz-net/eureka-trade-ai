## Review

**Verdict:** READY
**Reviewer:** aidlc-architecture-reviewer-agent
**Date:** 2026-12-03T17:40:16Z
**Iteration:** 2
**Verdict Dictated:** no

### Findings

| ID | Severity | Location | Finding | Required action | Status |
|---|---|---|---|---|---|
| R-01 | Major | aidlc/spaces/default/intents/261201-bot-delete-discovery/construction/u2-bot-deletion/nfr-design/scalability-design.md > NFR4.8; logical-components.md > Raio de impacto > Auditoria; security-design.md > SD-3 | O desenho afirma que a exclusão ocupa no máximo 1 das 2 conexões do pool `pnl-mismatch-audit` e que "a divergência do P&L REAL fica sempre com a outra". O código não sustenta isso. Esse pool já é usado por três executores: o `ReconciliationAuditGate` (`properties.poolSize()` = 2 threads, `application.yml` `mismatch-audit.pool-size: 2`), o `ReadRefusalAudit` (1 thread) e agora o `DeletionAuditExecutor` (1 thread). São 4 threads para 2 conexões. Cada escrita pode segurar a conexão por até 200 ms. O `ReadRefusalAudit` e o novo executor podem ocupar as duas conexões ao mesmo tempo. O `ReconciliationAuditGate` espera 250 ms, desiste, e o alarme `REAL_PNL_RECONCILIATION_MISMATCH` é perdido. O modo de falha é a rajada de tentativas contra bots de outras contas que a Q2 quis conter: ela pode apagar o sinal de divergência do P&L REAL. A Q2 recusou a opção B (pool de 3) com base nessa garantia. | Ou provar a garantia com um mecanismo, por exemplo um limite de conexões do `DeletionAuditExecutor` somado ao do `ReadRefusalAudit` (semáforo compartilhado, ou fila única com 1 thread para os dois) ou uma conexão reservada para o `ReconciliationAuditGate`; ou subir o pool para 3 e atualizar o orçamento do PostgreSQL (70 de 100, 81 com o REAL). Reescrever o NFR4.8 e o Raio de impacto com a contagem real de threads por pool, e acrescentar um IT que sature o executor da exclusão e o `ReadRefusalAudit` e confira que o `ReconciliationAuditGate` ainda escreve. | Resolved (reviewer) |
| R-02 | Minor | aidlc/spaces/default/intents/261201-bot-delete-discovery/construction/u2-bot-deletion/nfr-design/security-design.md > SD-3 > Executor | O prazo de 200 ms conta "de quando a tarefa começa", e a fila tem 64 posições com 1 thread. Uma tarefa pode esperar na fila até 63 × (até 250 ms de conexão + 200 ms de escrita), perto de 28 s. O evento é gravado muito depois da recusa, com `createdAt` atrasado, e a impressão digital de uma hora pode se comportar de forma diferente na virada da janela. O desenho não define esse atraso máximo nem o descarte de tarefa velha. | Definir um prazo de validade da tarefa na fila (por exemplo, descartar e contar em `DEADLINE` a tarefa com mais de 1 s de espera) ou registrar o atraso máximo aceito. | Resolved (reviewer) |
| R-03 | Minor | aidlc/spaces/default/intents/261201-bot-delete-discovery/construction/u2-bot-deletion/nfr-design/security-design.md > SD-2 item 5; logical-components.md | `pnl.web` passa a depender de `bots.api`, enquanto `bots.application.BotDirectoryImpl` já depende de `pnl.api`. Isso fecha uma dependência nos dois sentidos entre os módulos `pnl` e `bots`. Não achei regra ArchUnit de ciclo entre módulos, e a `BotsArchitectureTest.otherModuleInternals` já permite `pnl.api`, então nada falha hoje. O desenho não registra o ciclo como aceito. | Registrar a dependência bidirecional (`pnl.web` → `bots.api` e `bots` → `pnl.api`) como decisão, com a regra ArchUnit que impede que cresça além desses dois pontos. | Resolved (reviewer) |
| R-04 | Minor | aidlc/spaces/default/intents/261201-bot-delete-discovery/construction/u2-bot-deletion/nfr-design/scalability-design.md > NFR4.8 > Como a raia funciona | O desenho diz que o método atual "passa a ser `RECONCILIATION`", mas não diz se a assinatura de 3 argumentos de `publishOncePerHour` continua existindo. O `ReconciliationAuditGate` e os testes existentes que implementam ou simulam a interface quebrariam na compilação se ela for removida. | Na Geração de Código, manter a assinatura de 3 argumentos como método `default` que delega com `Lane.RECONCILIATION`, ou listar os chamadores e dublês a migrar. | New |

> R-01 Reviewer note: A garantia agora vem de um mecanismo: a raia `REFUSAL` é um `Semaphore(1)` no `MismatchAuditWriter`, tomado antes de pedir a conexão e dentro do prazo. As recusas do P&L e da exclusão, somadas, ocupam no máximo 1 das 2 conexões. A contagem real de 4 threads está escrita em NFR4.8 e no raio de impacto, e o `AuditLanesIT` satura os executores e confere que a divergência REAL é gravada. Conferi no `MismatchAuditWriter` atual que o ponto de inserção do semáforo é viável: o `write` roda numa transação do pool próprio e a conexão só é pedida em `pool.transactions().execute`.

> R-02 Reviewer note: O executor descarta a tarefa que esperou mais de 1 s na fila (`nanoTime`) e conta `cause="DEADLINE"`. O atraso máximo ficou definido e a janela de uma hora da impressão digital não se desloca.

> R-03 Reviewer note: A dependência nos dois sentidos entre `pnl` e `bots` está registrada como decisão aceita (SD-2 item 5 e raio de impacto), com a regra ArchUnit `PNL_SEES_ONLY_BOT_OWNERSHIP` que impede o crescimento.

### Validation Tool Results

| Tool | Result | Interpretation |
|---|---|---|
| required-sections, upstream-coverage, linter, type-check, traceability | Não executados por este revisor, que não tem o comando do sensor. Conferi à mão: `## Sources` e `## Assumptions & Open Questions` estão presentes em todos os artefatos lidos, e o `traceability.json` aponta NFR4.8 para a raia `REFUSAL` e o `AuditLanesIT`. | Sem achado estrutural. A execução dos sensores fica com o gate. |

### Summary

As três pendências da iteração 1 foram resolvidas: a garantia de no máximo 1 conexão para as recusas agora tem um mecanismo (a raia com semáforo) e um teste de saturação. O único ponto novo é um detalhe de compatibilidade da interface, que não bloqueia.
