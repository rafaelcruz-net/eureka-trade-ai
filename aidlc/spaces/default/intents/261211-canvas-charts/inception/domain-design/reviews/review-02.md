## Review

**Verdict:** READY
**Reviewer:** aidlc-architecture-reviewer-agent
**Date:** 2026-12-11T23:51:44Z
**Iteration:** 1
**Verdict Dictated:** no

Os três achados anteriores foram corrigidos. O pool agora usa um único método agendado (`ChartSeriesScheduler`), o que fecha a conta contra o teto da `RuntimeSettingsGuard`. As regras do yaml foram conferidas de novo: dependências e dependentes são simétricos, cada entidade tem um só dono e o grafo não tem ciclo.

### Findings

| ID | Severity | Location | Finding | Required action | Status |
|---|---|---|---|---|---|
| R-01 | Major | aidlc/spaces/default/intents/261211-canvas-charts/inception/domain-design/decisions.md > ADR-003 (Decision, pool de 31 para 33) | O ADR sobe o pool do agendador do worker de 31 para 33 (dois jobs novos) e diz que a guarda aceita de 31 a 33. No código, `RuntimeSettingsGuard` já tem o overlay REAL em 32 (um a mais para o swap registrado) e `MAX_WORKER_SCHEDULER_POOL` é 33. Com os dois jobs, o overlay REAL pede 34 e a guarda recusa a subida do worker. O pool de conexões do worker (`MIN_WORKER_POOL` = 39, "4 ciclos + 4 reserva + 31 jobs") também sobe para 41, e o ADR não cita isso. | Registrar no ADR-003 o novo mínimo e o novo máximo do pool do agendador (inclusive o overlay REAL, por exemplo 33 base e 34 REAL, com `MAX` em 34) e o novo mínimo do pool de conexões (41). Incluir os dois no ajuste da guarda e do teste de contagem. | Resolved (reviewer) |
| R-02 | Minor | aidlc/spaces/default/intents/261211-canvas-charts/inception/domain-design/decisions.md > ADR-004 (anonimização e exclusão) e components.md > PrivacyRetention | O ADR-004 mantém os retratos na anonimização e na exclusão ("ficam sem vínculo"). Mas a prática do time (Testing Posture, série do intent, C-19) manda testar que "a anonimização e a exclusão de conta alcançam a tabela de retratos". O retrato guarda `accountId`, então "sem vínculo" depende de a linha da conta continuar existindo anonimizada. Não está dito o que acontece com os retratos no pedido de exclusão da conta. | Dizer no ADR-004 o resultado exato nos dois casos: o retrato permanece com o `accountId` de uma conta anonimizada, ou é apagado. Alinhar a frase de C-19 com a decisão do fundador (Q4), para o teste de privacidade ter um critério único. | Resolved (reviewer) |
| R-03 | Minor | aidlc/spaces/default/intents/261211-canvas-charts/inception/domain-design/components.md > PnlTotals (responsibilities: listar as contas não anonimizadas com histórico PAPER) | Não diz de onde vem "tem ou já teve bot PAPER": do módulo de bots, do ledger ou de outra tabela. `PnlTotals` declara dependência só de Ledger, MarketObservations e Identity. Uma dependência escondida de bots pode violar a regra de módulos verificada por ArchUnit. | Declarar a fonte (por exemplo, contas com lançamento PAPER no `LedgerReadModel`, ou uma interface pública de bots) e acrescentá-la a depends_on e dependents, ou registrar que o ledger basta. | Resolved (reviewer) |
| R-04 | Minor | aidlc/spaces/default/intents/261211-canvas-charts/inception/domain-design/components.md > componente Bots (depends_on: []) e PnlTotals | O resumo de `Bots` diz que ele implementa o `BotDirectory` do `pnl`. `Bots` depende então do módulo `pnl` em tempo de compilação, e `PnlTotals` depende de `Bots` pela chamada. O yaml mostra só um dos sentidos, e o ArchUnit atual deve aceitar a inversão (o `ownedByAnotherTenant` já segue esse padrão). Um desenvolvedor pode estranhar um ciclo aparente. | Acrescentar ao comportamento de `Bots` ou `PnlTotals` uma frase dizendo que a consulta nova fica na interface `BotDirectory`, que pertence ao `pnl` e é implementada pelo `bots` (inversão de dependência). Assim a dependência `bots` para `pnl` fica explícita e não é lida como ciclo. | New |

> R-01 Reviewer note: O ADR-003 passa a usar uma só thread (`ChartSeriesScheduler`): o pool vai de 31 a 32 no padrão e de 32 a 33 com o REAL. O teto `MAX_WORKER_SCHEDULER_POOL` de 33 no código comporta isso, e `MIN_WORKER_POOL` sobe de 39 para 40. A rejeição de um método por job também está registrada em Alternatives Rejected.

> R-02 Reviewer note: O ADR-004 diz o resultado exato: os retratos já gravados ficam presos ao identificador da conta anonimizada, a passada para de gravar novos, a limpeza de 31 dias apaga o resto, e a exclusão (`DELETION`) segue o mesmo caminho da anonimização.

> R-03 Reviewer note: `PnlTotals` agora declara `Bots` em `depends_on`, com a consulta nova no `BotDirectory`, e `Bots` lista `PnlTotals` como dependente. O diagrama e a tabela de resumo foram atualizados juntos.

### Validation Tool Results

| Tool | Result | Interpretation |
|---|---|---|
| Leitura do yaml de `components.md` | Simétrico, sem ciclo, uma entidade por dono | As referências de `PnlSnapshot` e `HourlyTokenPrice` resolvem para `Account` (Identity) e `Token` (MarketObservations). |
| `RuntimeSettingsGuard.java` | `MIN_WORKER_SCHEDULER_POOL` 31, `MAX_WORKER_SCHEDULER_POOL` 33, `MIN_WORKER_POOL` 39 | Batem com as contas do ADR-003 (32/33 e 40). |

### Summary

A correção de R-01 a R-03 resolve os problemas de capacidade, de privacidade e de dependência oculta. Resta um ponto menor de clareza sobre a inversão `Bots` e `pnl`, que não bloqueia.
