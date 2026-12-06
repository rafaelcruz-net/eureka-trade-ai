## Review

**Verdict:** READY
**Reviewer:** aidlc-architecture-reviewer-agent
**Date:** 2026-12-06T01:31:00Z
**Iteration:** 1
**Verdict Dictated:** no

### Findings

| ID | Severity | Location | Finding | Required action | Status |
|---|---|---|---|---|---|
| R-01 | Minor | apps/api/src/main/java/com/memetrade/bots/application/BotDeletionService.java > delete(), leitura da marca antes de `lockBotNoWait` | A repetição da exclusão lê a marca sem a trava do bot e responde 200 MARKED com o prazo antigo. Se um desfazer confirmar entre a leitura e a resposta, a pessoa recebe "excluído" de um bot que já voltou. A janela é de milissegundos, e o RD-1 aceita esse caminho. Mas a BR2.3 diz "sem efeito novo", e a resposta sai sem conferir a marca de novo sob a trava. | Reler a marca depois de `lockBotNoWait` antes de responder MARKED, ou registrar no code-summary que a resposta pode ficar velha por esse intervalo (decisão aceita). | Accepted risk |
| R-02 | Minor | apps/api/src/main/java/com/memetrade/identity/api/IdempotencyGuard.java > `stored()` default | O método novo tem implementação padrão que devolve `Optional.empty()`. Uma implementação do guard que não sobrescreva `stored` perde sem aviso a resposta guardada antes da leitura do bot (BR1.7). Hoje só o `IdempotencyService` implementa a interface, então não há defeito ativo. | Tornar o método abstrato, ou manter o default e cobrir com teste que o `IdempotencyService` o sobrescreve. | Accepted risk |
| R-03 | Minor | apps/web/src/features/bots/BotList.tsx > `onStop` do `DeleteBotDialog` (desvio 12 do code-summary) | Na lista, "Parar o bot" no diálogo de recusa chama o comando `stop` direto. Parar um bot PAPER pede o encerramento das posições, e isso não se desfaz. A tela do bot abre uma confirmação, e a lista não tem nenhuma. Os dois caminhos fazem a mesma ação com salvaguardas diferentes. | Abrir a mesma confirmação na lista, ou registrar a decisão do responsável de que o clique dentro do diálogo já é a confirmação. | Accepted risk |
| R-04 | Minor | aidlc/spaces/default/memory/team.md > Code Style, "Exceção única" para `BotDirectory.ownedByAnotherTenant` | A regra da equipe cita `BotDirectory.ownedByAnotherTenant`, mas a consulta saiu da interface e vive em `bots.api.BotOwnership`, com dois chamadores permitidos (`PnlController` e `DeletionNotFound`). O texto afirma "única" e nomeia um método que já não existe. | Propor a correção da regra pelo ritual de aprendizado, para citar `BotOwnership` e os dois chamadores. | Accepted risk |

### Validation Tool Results

| Tool | Result | Interpretation |
|---|---|---|
| aidlc engine sensor-traceability --stage build-and-test | `pass`: false; `uncovered`: ["FR3.5","AC5.3.1"] | Exactly the expected pair, both deferred to the founder's CoinGecko sample (`not_built: AC5.3.1`). NFR3.8 and NFR5.7 of u2-bot-deletion are listed as covered in the NFR3 and NFR5 rows. No new gap. |
| JSON validity of u2-bot-deletion code-generation traceability.json | valid (parsed with node) | The edit left the file well-formed. |
| git status of apps, scripts and infra | no changes | No code or test changed in this reopen. |

### Evidence

- NFR3.8 (traceability.json line 531): the target is now `BotRefusalAuditExecutor.java`, with the existing note "fila assíncrona: desvio aprovado na Q2 do NFR Design". The file's Javadoc cites NFR3.8. `refused(...)` publishes the refusal of the deletion and of the undo through the executor after the rollback. The `details` map holds only market, state, reason and fingerprint, with no name, key or header. The queue is bounded at 64 and a full queue is counted as `QUEUE_FULL`. This is the approved deviation, so the file is the right target.
- NFR5.7 (line 623): the nfr-design and infrastructure-design traceability files tie NFR5.7 to the metric `bot_deletion_audit_failures{cause}`. In the file, `failed(...)` calls `metrics.auditFailed(cause, operation.name())` and logs `BOT_REFUSAL_AUDIT_FAILED` with the class simple name and no message. The causes are QUEUE_FULL, DEADLINE, CONNECTION_TIMEOUT and ERROR. This is the right place to show a lost event, so the target is correct.
- Neither target was a test file. The two new targets are production files, consistent with the "single existing file per OK target" format rule.

### Summary

The reopen only retargets NFR3.8 and NFR5.7 to `BotRefusalAuditExecutor.java`. That file implements both, the JSON is valid, and no source file changed. The sensor's only uncovered items are the expected FR3.5 and AC5.3.1.
