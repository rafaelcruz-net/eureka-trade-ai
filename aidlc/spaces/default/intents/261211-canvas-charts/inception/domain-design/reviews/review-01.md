## Review

**Verdict:** READY
**Reviewer:** aidlc-architecture-reviewer-agent
**Date:** 2026-12-11T23:42:33Z
**Iteration:** 1
**Verdict Dictated:** no

O catálogo é implementável: nomes únicos, referências declaradas, depends_on e dependents simétricos, uma só dona por entidade e grafo sem ciclo (conferido à mão contra o yaml e o diagrama). A rastreabilidade cobre as 15 histórias. Há um achado Major (pool do agendador contra o overlay REAL) e dois Minor para o fundador pesar antes de aprovar.

### Findings

| ID | Severity | Location | Finding | Required action | Status |
|---|---|---|---|---|---|
| R-01 | Major | aidlc/spaces/default/intents/261211-canvas-charts/inception/domain-design/decisions.md > ADR-003 (Decision, pool de 31 para 33) | O ADR sobe o pool do agendador do worker de 31 para 33 (dois jobs novos) e diz que a guarda aceita de 31 a 33. No código, `RuntimeSettingsGuard` já tem o overlay REAL em 32 (um a mais para o swap registrado) e `MAX_WORKER_SCHEDULER_POOL` é 33. Com os dois jobs, o overlay REAL pede 34 e a guarda recusa a subida do worker. O pool de conexões do worker (`MIN_WORKER_POOL` = 39, "4 ciclos + 4 reserva + 31 jobs") também sobe para 41, e o ADR não cita isso. | Registrar no ADR-003 o novo mínimo e o novo máximo do pool do agendador (inclusive o overlay REAL, por exemplo 33 base e 34 REAL, com `MAX` em 34) e o novo mínimo do pool de conexões (41). Incluir os dois no ajuste da guarda e do teste de contagem. | New |
| R-02 | Minor | aidlc/spaces/default/intents/261211-canvas-charts/inception/domain-design/decisions.md > ADR-004 (anonimização e exclusão) e components.md > PrivacyRetention | O ADR-004 mantém os retratos na anonimização e na exclusão ("ficam sem vínculo"). Mas a prática do time (Testing Posture, série do intent, C-19) manda testar que "a anonimização e a exclusão de conta alcançam a tabela de retratos". O retrato guarda `accountId`, então "sem vínculo" depende de a linha da conta continuar existindo anonimizada. Não está dito o que acontece com os retratos no pedido de exclusão da conta. | Dizer no ADR-004 o resultado exato nos dois casos: o retrato permanece com o `accountId` de uma conta anonimizada, ou é apagado. Alinhar a frase de C-19 com a decisão do fundador (Q4), para o teste de privacidade ter um critério único. | New |
| R-03 | Minor | aidlc/spaces/default/intents/261211-canvas-charts/inception/domain-design/components.md > PnlTotals (responsibilities: listar as contas não anonimizadas com histórico PAPER) | Não diz de onde vem "tem ou já teve bot PAPER": do módulo de bots, do ledger ou de outra tabela. `PnlTotals` declara dependência só de Ledger, MarketObservations e Identity. Uma dependência escondida de bots pode violar a regra de módulos verificada por ArchUnit. | Declarar a fonte (por exemplo, contas com lançamento PAPER no `LedgerReadModel`, ou uma interface pública de bots) e acrescentá-la a depends_on e dependents, ou registrar que o ledger basta. | New |

### Validation Tool Results

| Tool | Result | Interpretation |
|---|---|---|
| components.md yaml (nomes únicos, referências, simetria, dono único, ciclos) | PASS (conferido à mão) | 13 componentes, nenhuma referência órfã, nenhum ciclo |
| traceability.json (sensor) | PASS (conferido à mão) | 15 IDs upstream, todos OK com alvo existente no catálogo |

### Summary

O desenho de domínio é consistente e implementável. A ressalva principal é o dimensionamento do pool do agendador e do pool de conexões, que ignora o overlay REAL já existente. Ela deve ser fechada no ADR-003 antes da geração de código.
