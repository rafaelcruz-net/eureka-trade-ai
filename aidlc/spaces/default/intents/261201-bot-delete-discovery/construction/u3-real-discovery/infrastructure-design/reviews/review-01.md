## Review

**Verdict:** READY
**Reviewer:** aidlc-architecture-reviewer-agent
**Date:** 2026-12-04T12:41:21Z
**Iteration:** 1
**Verdict Dictated:** no

### Findings

| ID | Severity | Location | Finding | Required action | Status |
|---|---|---|---|---|---|
| R-01 | Major | aidlc/spaces/default/intents/261201-bot-delete-discovery/construction/u3-real-discovery/infrastructure-design/cicd-pipeline.md > Implantação (Ordem) e Rollback (O que se vê); infrastructure-specification.md > Rollback (O que a versão anterior faz) | O desenho diz que a versão anterior "ignora a tabela dos aceites e a coluna nova" e que o rolling é seguro porque a migração `0033` é só de expansão. Mas a migração amplia a restrição de estado do registro do ciclo com o valor `BLOCKLIST_UNAVAILABLE`. O código atual lê esse registro com `SelectionStatus.valueOf(outcome)` (`apps/api/src/main/java/com/memetrade/decision/infra/CycleSelectionRecordRepository.java`, linha 179), e esse enum não tem o valor novo. Uma linha gravada pela U3 derruba a leitura do histórico ("Tokens do último ciclo", lista da seleção) em qualquer imagem anterior. Isso acontece em dois momentos: durante a atualização rolling, quando tarefas antigas da API convivem com o worker novo, e depois do rollback das imagens. O texto não trata nenhum dos dois casos. | Registrar na esteira e no rollback que linhas com `BLOCKLIST_UNAVAILABLE` quebram a leitura da imagem anterior. Escolher e documentar uma mitigação: (a) uma Unit anterior que torne a leitura tolerante a valor desconhecido antes da U3; (b) gravar o valor novo só depois de a implantação terminar, atrás de um passo próprio; ou (c) ordenar o rolling com a API antes do worker e aceitar a janela, com o runbook pedindo para pausar os bots REAL em descoberta. Acrescentar ao ensaio do rollback o passo de ler o histórico com a imagem anterior depois de uma recusa por lista indisponível. | New |
| R-02 | Minor | aidlc/spaces/default/intents/261201-bot-delete-discovery/construction/u3-real-discovery/infrastructure-design/cicd-pipeline.md > tabela de estágios, linha `backend`, `promtool` | A linha promete que as regras de `infra/observability/` "que leiam `bot_deletion_audit_failures`" serão conferidas com a etiqueta `operation`. Nenhum arquivo em `infra/observability/` cita essa métrica hoje (ela só aparece em `BotDeletionMetrics.java` e `DeletionAuditExecutor.java`), e o `monitoring-design.md` diz que não há alerta novo. A linha descreve um portão que não confere nada. | Remover a linha, ou dizer que o portão é condicional a uma regra que a Code Generation acrescentar, indicando qual arquivo e qual regra. | New |
| R-03 | Minor | aidlc/spaces/default/intents/261201-bot-delete-discovery/construction/u3-real-discovery/infrastructure-design/cicd-pipeline.md > Implantação (Caminho) e Pendências do responsável | A esteira manda implantar "só pelo `deploy.yml`", mas `.github/workflows/` só tem `ci.yml`, `load-test.yml` e `security.yml`. A Pendência do responsável lista apenas o `zz-real-discovery` no `verify.sh`. O `deploy.yml` e o ajuste do `WorkflowsTest` para `id-token: write` são pendências já registradas na `team.md`, e a ordem da implantação (migração `0033` pelo `db-migrate`, depois API e worker) depende deles. | Listar o `deploy.yml` como pré-requisito da primeira implantação da U3, ou dizer que a implantação segue o fluxo manual da `team.md` enquanto ele não existir. | New |

### Validation Tool Results

| Tool | Result | Interpretation |
|---|---|---|
| check traceability.json | PASS: os 12 IDs `NFRx.y` de `upstream_ids` têm uma linha `OK` com alvo nomeado, e todos os alvos existem nos artefatos | A cobertura está completa. O alvo de NFR10.1 ("expansão") é verdadeiro para o esquema, mas a compatibilidade da leitura com a imagem anterior não está coberta (ver o Major). |
| verify.sh e specs | `e2e/zz-bot-deletion` é o último spec do `verify.sh`, e `e2e/zz-real-discovery` ainda não existe | A posição declarada e o prefixo `zz-` são coerentes. O spec e a entrada no `verify.sh` ficam com o responsável. |
| load-test | O cenário `real` existe, com `real.mjs` e `real-stats.mjs`, e o timeout de 75 min comporta o cenário | O portão do `load-test` do mesmo SHA é viável. |

### Summary

A esteira é coerente com as regras do time (nenhum workflow muda, sem devnet, REAL desligado por padrão, `load-test` do mesmo SHA exigido) e a rastreabilidade está completa. A falha principal é afirmar que a migração é só de expansão e que a imagem anterior apenas "ignora" o que é novo. O estado novo `BLOCKLIST_UNAVAILABLE` quebra a leitura do histórico em tarefas antigas, durante o rolling e depois do rollback. Isso precisa de mitigação decidida antes da Code Generation. Há um Major e dois Minor, dentro do limite para READY.
