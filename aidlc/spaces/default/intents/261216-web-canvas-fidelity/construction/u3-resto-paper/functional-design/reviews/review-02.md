## Review

**Verdict:** READY
**Reviewer:** aidlc-architecture-reviewer-agent
**Date:** 2026-12-17T17:24:42Z
**Iteration:** 2
**Verdict Dictated:** no

### Findings

| ID | Severity | Location | Finding | Required action | Status |
|---|---|---|---|---|---|
| R-01 | Critical | aidlc/spaces/default/intents/261216-web-canvas-fidelity/construction/u3-resto-paper/functional-design/functional-spec.md > F3 Decisão dos tokens do último ciclo (itens 2 e 3); rules.md > BR3.7 | A decisão por token não existe no modelo atual. A tabela `decision` (changeset 0010) tem `UNIQUE (cycle_id)`, ou seja, uma decisão por ciclo, com um único `token_mint` que é nulo em HOLD e NO_TRADE. A tabela `cycle_selection_record` (changeset 0030) guarda `bot_id` e `cycle_at`, sem `cycle_id`, e `CycleSelectionHistory.NewRecord` também não leva o ciclo. O spec afirma uma "leitura em lote para os tokens do ciclo" e que registro e decisões são gravados "na mesma transação", mas não verificou nenhuma das duas coisas. Deixa para a geração de código "confirmar a chave" e, se não houver, criar uma migração. Com o modelo atual, quase todos os tokens de um ciclo com até 10 selecionados voltariam `UNKNOWN`, ou o "Sem sinal" teria de ser inferido, o que o próprio BR3.7 proíbe. Um desenvolvedor não consegue implementar BR3.7 sem decidir o desenho. | Decidir no design como a decisão chega ao token: a chave de ligação (por exemplo `cycle_id` no registro de seleção, por migração aditiva já descrita), a regra para tokens selecionados que não geraram decisão própria (HOLD e NO_TRADE sem mint) e a prova de que as duas gravações estão na mesma transação. Reescrever o F3 e o BR3.7 com o resultado, com cenários de resultado conhecido para cada caso. | Resolved (reviewer) |
| R-02 | Major | aidlc/spaces/default/intents/261216-web-canvas-fidelity/construction/u3-resto-paper/functional-design/functional-spec.md > F3 item 5; rules.md > BR3.7 | A tela promete "Compra REAL" e "Venda REAL" para o bot REAL, mas a tabela `decision` tem `CHECK (mode = 'PAPER')`, então um bot REAL não tem linha nessa tabela. A fonte da decisão do REAL (o registro de pedido de decisão REAL) não é citada, e a regra BR3.7 só descreve BUY, SELL, HOLD e NO_TRADE do módulo `decision`. Um bot REAL ficaria com `UNKNOWN` em todos os tokens, ou a leitura passaria a alcançar dado do REAL sem que isso esteja desenhado nem tenha regra de separação. | Dizer de onde vem a decisão de um bot REAL, por qual interface pública e com qual regra de separação REAL e PAPER. Se não houver fonte, mostrar `UNKNOWN` no REAL e tirar "Compra REAL" e "Venda REAL" do F3. | Resolved (reviewer) |
| R-03 | Major | aidlc/spaces/default/intents/261216-web-canvas-fidelity/construction/u3-resto-paper/functional-design/rules.md > BR3.5 (logic) | O BR3.5 manda os tipos novos entrarem nas listas do `NeverSumModesArchitectureTest` "com a decisão registrada no resumo do código". A prática do time diz que essas listas fechadas não ganham entrada sem decisão registrada do responsável. Uma decisão registrada pelo próprio agente no resumo de código não cumpre isso, e o design não pede a decisão ao fundador antes. | Trocar por: a entrada só entra com a decisão explícita do fundador, pedida no gate deste estágio ou da geração de código. Listar quais tipos entram (`PnlPeriodComparison`, `PnlSnapshotTotal`, `paperOrders`, `tokenSymbol`). | Resolved (reviewer) |
| R-04 | Minor | aidlc/spaces/default/intents/261216-web-canvas-fidelity/construction/u3-resto-paper/functional-design/functional-spec.md > F1 itens 2, 5 e 7; rules.md > BR3.1 | A janela atual da comparação usa o retrato da hora cheia anterior a `to` (agora). Isso descarta até 59 minutos do P&L atual, enquanto o "Total do período" ao lado vem do ledger até o instante exato. Os dois valores têm bases diferentes e aparecem lado a lado em "Período anterior:". Em dias de mudança de horário, a janela de ontem também pode ter 23 ou 25 horas contra a de hoje. O design não diz que o valor anterior é uma aproximação por hora cheia nem como a tela avisa. | Registrar a diferença de base no texto do cartão ou no catálogo (por exemplo, "até a última hora cheia") e acrescentar um cenário de teste de resultado conhecido para a mudança de horário. | Resolved (reviewer) |
| R-05 | Minor | aidlc/spaces/default/intents/261216-web-canvas-fidelity/construction/u3-resto-paper/functional-design/traceability.json > coverage AC3.5.1 e AC3.10.1; functional-spec.md > D3-4 e D3-11 | O AC3.5.1 diz "cada número" mostra o período anterior, mas o desenho cobre só "Total do período" (D3-4), e a rastreabilidade o marca `OK`. O AC3.10.1 está `Deferred` por decisão do fundador, enquanto a regra afirmada em 2026-12-17 manda fechar cada parte só depois do run do `captures` da parte aprovado. Nenhum dos dois registros diz que o critério ou a regra foi alterada. | Marcar o AC3.5.1 como coberto parcialmente, com a nota do D3-4 e a aprovação do fundador, e registrar que a regra do `captures` por parte fica suspensa para esta Unit por decisão dele (ou levar essa mudança ao ritual de aprendizado). | Unresolved |

> R-01 Reviewer note: O F3 e a BR3.7 foram reescritos: a coluna "Decisão" sai (Q13, opção A), a tabela fica com Token, Liquidez e Holders e a rota do último ciclo não muda. Não depende mais de decisão por token.

> R-02 Reviewer note: "Compra REAL" e "Venda REAL" saíram do F3 junto com a coluna. Nenhuma tela promete decisão REAL por token.

> R-03 Reviewer note: A BR3.5 e o F1 item 11 citam a decisão explícita do fundador (Q14, opção A) e listam os três tipos: `PnlPeriodComparison`, `PnlSnapshotTotal` e `paperOrders`. Nenhum outro tipo entra.

> R-04 Reviewer note: O F1 itens 5 e 8 e a BR3.1 registram a diferença de base na tela ("até a última hora cheia"), e a lista de cenários do F1 item 9 inclui a mudança de horário (23 h e 25 h).

> R-05 Reviewer note: O D3-11 e a AC3.10.1 (`Deferred`) agora registram a suspensão da regra do `captures`. Resta que o `traceability.json` mantém AC3.5.1 como `OK`, sem nota de cobertura em parte, embora o D3-4 e a BR3.23 digam que é em parte. Não bloqueia: o alvo cita a BR3.23.

### Validation Tool Results

| Tool | Result | Interpretation |
|---|---|---|
| required-sections, upstream-coverage, linter, type-check, traceability | Não executadas por este revisor; revisão por leitura dos artefatos e das respostas Q13 e Q14 | Cruzamento manual: todas as ACs de US3.1 a US3.10 aparecem no `traceability.json` com alvo que existe em `rules.md` |

### Summary

Os cinco achados anteriores foram tratados no design: a decisão por token foi removida por decisão do fundador, e a regra de listas PAPER e a base horária da comparação estão registradas. Resta apenas um ajuste menor no `traceability.json` (AC3.5.1), e o design é implementável sem ambiguidade arquitetural.
