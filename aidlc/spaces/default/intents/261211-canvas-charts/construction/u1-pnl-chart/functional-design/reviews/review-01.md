## Review

**Verdict:** READY
**Reviewer:** aidlc-architecture-reviewer-agent
**Date:** 2026-12-12T02:19:13Z
**Iteration:** 1
**Verdict Dictated:** no

O desenho da U1 é coerente com as decisões e os contratos da inception (ADR-004 e ADR-007, C1, C5, C8), as regras BR1 a BR6 cobrem gatilho, lógica e violação, e as fronteiras de módulo (SeriesPass em shared.scheduling, série no pnl, consulta fora do tenant restrita) são implementáveis. Há duas lacunas Major (dentro do limite de 2) e três Minor que o desenvolvedor teria de adivinhar; vale corrigi-las no gate.

### Findings

| ID | Severity | Location | Finding | Required action | Status |
|---|---|---|---|---|---|
| R-01 | Major | aidlc/spaces/default/intents/261211-canvas-charts/construction/u1-pnl-chart/functional-design/functional-spec.md > F1 passos 3 e 5; rules.md > BR1.2, BR1.3 | A "tentativa de hh:15" não tem definição operacional: o spec não diz se o agendador dispara alinhado ao relógio (cron em hh:00, 05, 10, 15) nem se a janela "hh:00 a hh:15" inclui o minuto 15 inteiro. Um disparo com atraso (hh:15:03) cai fora da janela e a hora nunca vira `UNKNOWN(PRICE_UNKNOWN)`; ela é lida como `NOT_RECORDED`, o que quebra BR1.3. A entidade também exige `recordedAt` entre `hourStart` e `hourStart + 15 min`. | Fixar como o agendador é alinhado (cron em minutos múltiplos de 5, não `fixedRate` desde a subida), definir a janela como `[hh:00, hh:16)` ou equivalente e dizer como a passada identifica a última tentativa. Acrescentar o cenário determinístico do disparo atrasado e o do servidor que reinicia entre hh:10 e hh:15. | New |
| R-02 | Major | aidlc/spaces/default/intents/261211-canvas-charts/construction/u1-pnl-chart/functional-design/rules.md > BR1.1; functional-spec.md > F1 passo 5 | BR1.1 manda reaproveitar o cálculo do painel, mas esse cálculo (`PaperModeBlockReader.block` e `PnlQueryService.reportSince`) recebe um `Principal` e roda em transação `REPEATABLE_READ` somente leitura. O worker só tem `AccountRef` (tenantId e userId), e o spec não diz como montar o `Principal`, nem como a leitura convive com a transação curta de gravação do retrato (BR3.2). | Definir o ponto de entrada de leitura sem `Principal` (por exemplo, um método do `pnl` que receba `AccountRef`) ou o modo de montar um `Principal` de sistema, sem copiar o cálculo. Dizer se leitura e gravação são duas transações e como o teste de igualdade com o painel (BR1.1) a cobre. | New |
| R-03 | Minor | aidlc/spaces/default/intents/261211-canvas-charts/construction/u1-pnl-chart/functional-design/rules.md > BR2.6; entities.md > PnlSeries.points | No 30D, o bloco corrente de 4 h pode não ter nenhuma hora fechada (por exemplo, às 04:10 a hora 04 ainda não fechou). BR2.6 só trata blocos com pelo menos uma hora fechada, e `points` exige 180 pontos fixos. | Dizer se o bloco sem hora fechada é omitido (179 pontos) ou fica `UNKNOWN(NOT_RECORDED)`, e ajustar a contagem de pontos e o teste. | New |
| R-04 | Minor | aidlc/spaces/default/intents/261211-canvas-charts/construction/u1-pnl-chart/functional-design/functional-spec.md > F3 passo 4; rules.md > BR5.4 | A releitura "no primeiro instante depois de cada hh:20" não prevê abas em segundo plano nem vários convidados relendo no mesmo segundo, o que concentra a carga da rota em hh:20:00 (e o cenário de carga mede 20 pessoas em regime constante). | Acrescentar um jitter pequeno na releitura (por exemplo, até 30 s depois de hh:20) ou registrar a decisão de não ter, e conferir o efeito no cenário de carga (BR6.2). | New |
| R-05 | Minor | aidlc/spaces/default/intents/261211-canvas-charts/construction/u1-pnl-chart/functional-design/functional-spec.md > F4; rules.md > BR6.1 | O seeder grava retratos para a conta do smoke na subida, mas o bot PAPER dela só nasce no `zz-paper-real-unico`. Até lá `hasPaperBot` é falso e o cartão mostra "vazio sem bot", apesar dos retratos. O spec `zz-pnl-chart` depende dessa ordem, e o desenho não diz isso nem o que acontece se o spec rodar sozinho. | Registrar a dependência na regra BR6.1 e no texto do spec da fatia (rodar só depois do `zz-paper-real-unico`), ou fazer o seeder criar o que o spec precisa, sem mudar a conta do smoke para os specs anteriores. | New |

### Validation Tool Results

| Tool | Result | Interpretation |
|---|---|---|
| traceability sensor | PASS (informado no despacho; não executado de novo) | Rastreabilidade de ACs, BRs e NFRs sem pendência declarada |
| Conferência no código (`RuntimeSettingsGuard`, `RetentionCatalog`, `PaperModeBlockReader`, `PnlQueryService`) | Pools 31 e 39 confirmados; linha `PAPER_HISTORY` existe com `Enforcer.guard()`; o cálculo reaproveitável exige `Principal` | Sustenta o segundo Major; a linha de retenção já foi decidida na inception (ADR-004) |

### Summary

O desenho é implementável e respeita as fronteiras e os contratos passados; antes da geração de código, definir o alinhamento do agendador e a janela de hh:15, e a entrada de leitura do cálculo do painel sem `Principal`, evita as duas decisões que o desenvolvedor teria de adivinhar.
