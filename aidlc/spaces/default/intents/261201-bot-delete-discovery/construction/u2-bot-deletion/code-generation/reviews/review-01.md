## Review

**Verdict:** READY
**Reviewer:** aidlc-architecture-reviewer-agent
**Date:** 2026-12-03T19:34:36Z
**Iteration:** 1
**Verdict Dictated:** no

### Findings

| ID | Severity | Location | Finding | Required action | Status |
|---|---|---|---|---|---|
| R-01 | Minor | apps/api/src/main/java/com/memetrade/bots/application/BotDeletionService.java > delete(), leitura da marca antes de `lockBotNoWait` | A repetição da exclusão lê a marca sem a trava do bot e responde 200 MARKED com o prazo antigo. Se um desfazer confirmar entre a leitura e a resposta, a pessoa recebe "excluído" de um bot que já voltou. A janela é de milissegundos, e o RD-1 aceita esse caminho. Mas a BR2.3 diz "sem efeito novo", e a resposta sai sem conferir a marca de novo sob a trava. | Reler a marca depois de `lockBotNoWait` antes de responder MARKED, ou registrar no code-summary que a resposta pode ficar velha por esse intervalo (decisão aceita). | New |
| R-02 | Minor | apps/api/src/main/java/com/memetrade/identity/api/IdempotencyGuard.java > `stored()` default | O método novo tem implementação padrão que devolve `Optional.empty()`. Uma implementação do guard que não sobrescreva `stored` perde sem aviso a resposta guardada antes da leitura do bot (BR1.7). Hoje só o `IdempotencyService` implementa a interface, então não há defeito ativo. | Tornar o método abstrato, ou manter o default e cobrir com teste que o `IdempotencyService` o sobrescreve. | New |
| R-03 | Minor | apps/web/src/features/bots/BotList.tsx > `onStop` do `DeleteBotDialog` (desvio 12 do code-summary) | Na lista, "Parar o bot" no diálogo de recusa chama o comando `stop` direto. Parar um bot PAPER pede o encerramento das posições, e isso não se desfaz. A tela do bot abre uma confirmação, e a lista não tem nenhuma. Os dois caminhos fazem a mesma ação com salvaguardas diferentes. | Abrir a mesma confirmação na lista, ou registrar a decisão do responsável de que o clique dentro do diálogo já é a confirmação. | New |
| R-04 | Minor | aidlc/spaces/default/memory/team.md > Code Style, "Exceção única" para `BotDirectory.ownedByAnotherTenant` | A regra da equipe cita `BotDirectory.ownedByAnotherTenant`, mas a consulta saiu da interface e vive em `bots.api.BotOwnership`, com dois chamadores permitidos (`PnlController` e `DeletionNotFound`). O texto afirma "única" e nomeia um método que já não existe. | Propor a correção da regra pelo ritual de aprendizado, para citar `BotOwnership` e os dois chamadores. | New |

### Validation Tool Results

| Tool | Result | Interpretation |
|---|---|---|
| traceability.json (conferência local, equivalente ao sensor traceability) | 97 linhas. Todas as BR de `rules.md` e todos os AC de `functional-spec.md` aparecem. Todos os alvos existem, exceto AC2.3.3 (`Deferred`, fora da U2 por decisão do Q1 do Functional Design). | Cobertura completa. O adiamento é declarado e tem origem. |
| required-sections | Não executei o sensor. Não há `memory/templates/` armada para essa checagem, conforme a regra de tokens preservados. | Sem resultado. Anotado para a pessoa. |
| `./mvnw -q -o test -Djacoco.skip=true -Dtest='BotDeletionPolicyTest,DeletionAuditExecutorTest,DeletionNotFoundTest'` | Sem falhas nem erros (modo `-q`). Os ERROR do log são os cenários de falha simulada do `DeletionAuditExecutorTest`. | Confirma, nas três classes, o que o code-summary diz. |
| ITs (Failsafe), `jest`, `node --test`, Playwright | Não rodei. Os ITs pedem Testcontainers e a máquina tem pouca memória. O e2e `zz-bot-deletion` ainda não está no `verify.sh` (pendência do responsável). | Sem verificação independente. Os números do code-summary são do desenvolvedor. |
| `mvnw verify` completo e piso de 80% do backend | Não rodei, e o próprio code-summary diz que não rodou. | Fica para o run `ci` do commit. |
| `bash scripts/verify-checkpoint.sh` (Construction Verification Command) | Não rodei, conforme o brief. | Registrado como não executado. |

### Summary

A implementação segue o plano e o desenho. A ordem do RD-1 (resposta guardada, busca, trava sem espera, If-Match, regras, gravação) e as regras BR1.2 a BR3.1 conferem na `BotDeletionPolicy` e no `BotDeletionService`. A migração 0032 dá só SELECT, INSERT e DELETE, com cascata. O 404 é o mesmo para id inexistente e para bot de outra conta. Não achei Critical nem Major, só quatro Minor sobre uma corrida de milissegundos, um default silencioso, uma salvaguarda desigual e uma regra de equipe desatualizada. O que não pude verificar sozinho são os ITs, o piso de cobertura e o e2e, que ficam para a CI.
