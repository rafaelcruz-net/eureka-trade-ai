## Review

**Verdict:** READY
**Reviewer:** aidlc-architecture-reviewer-agent
**Date:** 2026-12-03T17:26:10Z
**Iteration:** 2
**Verdict Dictated:** no

### Findings

| ID | Severity | Location | Finding | Required action | Status |
|---|---|---|---|---|---|
| R-01 | Major | aidlc/spaces/default/intents/261201-bot-delete-discovery/construction/u2-bot-deletion/functional-design/rules.md > BR4.1 (e BR2.6, entities.md > BotDeletion) | O BR4.1 manda que "toda consulta de lista e de contagem do bots" exclua os bots marcados. Mas o `BotOwnerDataPort` já existente tem duas operações que precisam enxergar todo bot da pessoa, marcado ou não: `countOwnerBots` ("every bot of the person ... in any state", usada no resumo de acesso aos dados) e `anonymizeOwnerBots` (renomeia "every bot of the person"). Lido ao pé da letra, o BR4.1 faz o resumo de acesso subcontar os bots que ainda existem e deixa um bot marcado com o nome original depois da anonimização. A entidade `BotDeletion` guarda `actorUserId`, e nenhuma regra diz como o fluxo de privacidade (exportação, anonimização, expurgo) trata essa marca. | Restringir o BR4.1 às leituras de produto (lista, contagens de ativos, total e filtrados) e dizer que `countOwnerBots` e `anonymizeOwnerBots` continuam incluindo os bots marcados. Acrescentar uma regra que cubra `BotDeletion` no fluxo de privacidade (a marca é tratada junto com o bot anonimizado; o que acontece com `actorUserId`), com um teste: pessoa com bot marcado, anonimização, nome do bot e resumo de acesso. | Resolved (reviewer) |
| R-02 | Major | aidlc/spaces/default/intents/261201-bot-delete-discovery/construction/u2-bot-deletion/functional-design/functional-spec.md > F1 passos 1, 4, 5 e 8; F2 passo 4; rules.md > BR1.6, BR2.2, BR3.1, BR5.2 | A transação e a idempotência das recusas não estão definidas. O F1 passo 8 põe os passos 5 a 7 numa única transação, mas as gravações de `BOT_DELETE_REFUSED` (passo 5), `BOT_UNDO_REFUSED` (F2 passo 4) e `TENANT_MISMATCH` vêm antes de um 409 ou 404. No `BotCommandService` toda recusa de domínio dá rollback de tudo, e a auditoria da recusa só sobrevive porque é gravada depois do rollback, em transação própria (`auditRefusal`, `RealCreationRefusalAudit`). Sem isso escrito, o evento some junto com o rollback e as ACs de auditoria (AC2.3.1, AC2.4.5, AC2.5.2) falham. A spec também não diz se um 409 `BOT_CONFLICT` ou de recusa fica guardado sob a `Idempotency-Key`, nem a ordem entre a reserva da chave (F1 passo 1) e a trava do bot (passo 4). O código atual trava o bot antes da reserva da chave, com `lock_timeout` de 2 s e resposta 503; a spec pede trava sem espera e 409. | Dizer que a auditoria e a métrica de toda recusa são gravadas depois do rollback, em transação própria, como no precedente existente. Dizer se a resposta de recusa e a de conflito ficam guardadas sob a chave (recomendado: não, para o "tente de novo" da tela não repetir o 409). Fixar a ordem entre a reserva da chave e a trava do bot e dizer que a trava sem espera é um novo caminho em `LockOrder`, ao lado do `lockBot` que espera 2 s. | Resolved (reviewer) |
| R-03 | Minor | aidlc/spaces/default/intents/261201-bot-delete-discovery/construction/u2-bot-deletion/functional-design/rules.md > BR1.5; functional-spec.md > F5 passo 3; traceability.json > AC2.3.2, AC2.3.3 | O BR1.5 afirma que um bot PAPER `STOPPED` nunca tem posição aberta. O `BotOwnerDataPort.anonymizeOwnerBots` leva bots `ACTIVE`, `PAUSED` e `CLOSING_PENDING` direto a `STOPPED` "sem nenhum encerramento" e deixa as posições PAPER abertas. Esse bot é recusado com `OPEN_POSITION`, mas o F5 passo 3 não define a variante do diálogo para `STOPPED` com `OPEN_POSITION` (sem ação possível). O `traceability.json` marca a AC2.3.2 como OK, embora a história peça levar ao "caminho de encerrar posições", e a AC2.3.3 como N/A com a premissa acima. O desvio vem da decisão Q1, mas a premissa está incompleta. | Corrigir o BR1.5 para "nunca, exceto após a anonimização". Definir o texto do diálogo para `STOPPED` com `OPEN_POSITION` e registrar a AC2.3.2 como parcial e a AC2.3.3 como adiada, com esse caso. | Resolved (reviewer) |
| R-04 | Minor | aidlc/spaces/default/intents/261201-bot-delete-discovery/construction/u2-bot-deletion/functional-design/rules.md > BR2.2; functional-spec.md > F1 passo 4 | O contrato C2 declara o `If-Match` como opcional, mas a spec não diz o que acontece quando ele falta nem de onde vem a versão comparada. O `changeSelection` existente usa a versão travada quando o cabeçalho não vem. | Dizer que, sem `If-Match`, vale a versão lida sob a trava (como no `changeSelection`) e que, com ele, o valor é comparado dessa mesma leitura. | Resolved (reviewer) |

> R-01 Reviewer note: BR4.1 agora se restringe às leituras de produto. A nova BR2.8 diz que `countOwnerBots` e `anonymizeOwnerBots` continuam enxergando os bots marcados (ambos existem em `bots/api/BotOwnerDataPort.java`). A regra diz que a `BotDeletion` não guarda dado pessoal e segue o bot, e define um teste de falha. O F3 passo 2 repete isso.

> R-02 Reviewer note: BR1.6 e o F1 passo 5 gravam a auditoria e a métrica da recusa depois do rollback, em transação própria. BR1.7 diz que só o sucesso fica sob a `Idempotency-Key`, e que 409 e 404 não guardam resposta. A ordem está fixada: chave já guardada, depois a trava sem espera, depois a reserva da chave dentro da transação. BR2.2 diz que a trava sem espera é um caminho novo na ordem de travas, ao lado da trava atual de 2 s.

> R-03 Reviewer note: BR1.5 agora trata a anonimização como a única exceção. O F5 passo 3 tem a variante do diálogo para STOPPED com OPEN_POSITION.

> R-04 Reviewer note: BR2.2 define a versão comparada como a lida sob a trava. Sem `If-Match` vale essa versão, e com `If-Match` diferente dela a resposta é 409.

### Validation Tool Results

| Tool | Result | Interpretation |
|---|---|---|
| required-sections, upstream-coverage, linter, type-check, traceability | Não executadas por este revisor | A revisão foi feita por leitura dos artefatos e conferência pontual do código em `apps/`. Não há achado novo que dependa dessas ferramentas. |

### Summary

Os quatro achados anteriores foram corrigidos de forma consistente entre `rules.md`, `functional-spec.md` e `entities.md`. Não encontrei Critical nem Major novo, então a spec é implementável sem orientação arquitetural adicional.
