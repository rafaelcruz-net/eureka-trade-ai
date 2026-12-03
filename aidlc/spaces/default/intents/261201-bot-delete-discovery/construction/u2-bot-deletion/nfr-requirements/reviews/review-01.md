## Review

**Verdict:** NOT-READY
**Reviewer:** aidlc-architecture-reviewer-agent
**Date:** 2026-12-03T17:30:14Z
**Iteration:** 1
**Verdict Dictated:** no

### Findings

| ID | Severity | Location | Finding | Required action | Status |
|---|---|---|---|---|---|
| R-01 | Major | aidlc/spaces/default/intents/261201-bot-delete-discovery/construction/u2-bot-deletion/nfr-requirements/security-requirements.md > NFR3.7 and NFR3.8 (and tech-stack-decisions.md > Limite de auditoria) | NFR3.7 pede no máximo um `TENANT_MISMATCH` por hora "para a mesma pessoa e o mesmo bot", usando "o mesmo mecanismo das leituras do P&L". O mecanismo real (`ReadRefusalAudit.submit`, `publishOncePerHour`) usa a chave `userId\|action` e a impressão digital `person\|action`, sem o bot. Com o mecanismo reaproveitado como está, o teste de NFR3.7 não passa: a pessoa que tenta dois bots de outra conta na mesma hora grava só 1 evento. O mesmo vale para NFR3.8, que pede a chave por pessoa, bot e motivo. | Escolher uma das duas: (a) o limite é por pessoa e ação, e NFR3.7 e NFR3.8 e os testes passam a dizer isso; ou (b) estender a chave e a impressão digital com o bot e o motivo, e dizer que o mecanismo existente muda e o que isso faz com as leituras do P&L. | New |
| R-02 | Major | aidlc/spaces/default/intents/261201-bot-delete-discovery/construction/u2-bot-deletion/nfr-requirements/security-requirements.md > NFR3.7 | As ações de excluir e desfazer não têm uma ação de auditoria própria definida. Se reaproveitarem a ação `TENANT_MISMATCH` do P&L, a chave `person\|action` é compartilhada: uma leitura recusada do P&L na hora esconde a tentativa de excluir bot de outra conta, e o contrário também. Além disso, NFR3.7 exige que as tentativas acima do limite "contem 10 na métrica". O mecanismo existente só conta falhas (`pnl.read_audit.failures`), e o filtro em memória descarta em silêncio as repetidas; nenhum contador do artefato cobre as tentativas suprimidas de `TENANT_MISMATCH` (NFR5.3 cobre só recusas de domínio). | Definir a ação e a chave de excluir e desfazer, separadas das do P&L, ou justificar o compartilhamento. Acrescentar em observability-requirements.md um contador das tentativas suprimidas de `TENANT_MISMATCH`, com rótulos sem dados pessoais. | New |
| R-03 | Major | aidlc/spaces/default/intents/261201-bot-delete-discovery/construction/u2-bot-deletion/nfr-requirements/tech-stack-decisions.md > Limite de auditoria; security-requirements.md > NFR3.3 e NFR3.8 | "Reaproveitar" o mecanismo esbarra na fronteira de módulos. `ReadRefusalAudit` fica em `pnl.application`, é um `@Component` com `@ProcessRole(API)`, e o limite de módulos do projeto (ArchUnit) só deixa um módulo falar com outro pela interface pública. Os chamadores de excluir e desfazer ficam em `bots.web`, e `bots` depende só de `pnl.api`. Ele também é assíncrono: fila de 16, uma thread, orçamento de 200 ms, e descarta o evento se a fila enche. NFR3.8 pede a gravação "em transação própria depois do rollback" e não diz se a recusa de domínio aceita perder o evento. Um desenvolvedor teria de adivinhar onde o mecanismo mora e se a perda é aceita. | Dizer onde mora o mecanismo (por exemplo, extrair a parte genérica para `audit.api` ou para o `shared`, com a interface pública) e que `ReadRefusalAudit` passa a usá-la. Dizer se o `BOT_DELETE_REFUSED` pode ser perdido com a fila cheia ou se usa gravação síncrona. | New |
| R-04 | Minor | aidlc/spaces/default/intents/261201-bot-delete-discovery/construction/u2-bot-deletion/nfr-requirements/security-requirements.md > NFR3.3 | O critério de aceite fala em ampliar `ONLY_THE_404_PATH_ASKS_OTHER_TENANTS` e diz que o `BotDirectory` perde o método. Hoje a regra ArchUnit também vigia `JdbcBotRepository.ownedByAnotherTenant` e a implementação `BotDirectoryImpl`. O artefato não diz que as amostras de teste (`AskingOtherTenantsSample` e a outra) migram para `BotOwnership`. | Acrescentar ao critério que as regras e as amostras de recusa passam a cobrir `BotOwnership` e suas implementações. | New |

### Validation Tool Results

| Tool | Result | Interpretation |
|---|---|---|
| required-sections, upstream-coverage, linter, type-check, traceability | Não executados por este revisor | Os achados vêm da leitura do artefato e do código (`ReadRefusalAudit`, `BotDirectory`, `PnlViewsArchitectureTest`). A cobertura de NFR1 a NFR11 em `traceability.json` parece completa. |

### Summary

O requisito de limite de auditoria (NFR3.7 e NFR3.8) afirma reaproveitar o mecanismo do P&L, mas esse mecanismo tem outra chave (pessoa e ação, sem bot), mora em outro módulo e é assíncrono com descarte. Sem decidir isso, um desenvolvedor não consegue implementar o requisito nem passar o teste de aceite escrito.
