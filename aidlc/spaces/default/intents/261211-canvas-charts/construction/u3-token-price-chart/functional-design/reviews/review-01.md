## Review

**Verdict:** READY
**Reviewer:** aidlc-architecture-reviewer-agent
**Date:** 2026-12-13T17:18:34Z
**Iteration:** 1
**Verdict Dictated:** no

### Findings

| ID | Severity | Location | Finding | Required action | Status |
|---|---|---|---|---|---|
| R-01 | Major | aidlc/spaces/default/intents/261211-canvas-charts/construction/u3-token-price-chart/functional-design/rules.md > BR5.3 e functional-spec.md > Estados do gráfico do detalhe | A derivação do estado do gráfico deixa casos sem resposta. Não há precedência quando a série tem trecho inicial `BEFORE_HISTORY` e também uma lacuna depois do primeiro `KNOWN` (partial ou gap?). Não está definido o caso de um único ponto `KNOWN` sem lacuna (ready exige dois ou mais, partial exige `BEFORE_HISTORY`, gap exige `UNKNOWN`). O texto de gap ("depois do primeiro KNOWN ou que não seja BEFORE_HISTORY") é ambíguo. Quem implementa vai ter de adivinhar, e o Jest antes do código não tem oráculo. | Escrever a derivação como tabela de decisão total e ordenada sobre os pontos (por exemplo: sem `firstPointAt` é empty; qualquer `UNKNOWN` que não seja `BEFORE_HISTORY` depois do primeiro `KNOWN` é gap; senão `BEFORE_HISTORY` inicial é partial; senão ready). Dizer o que acontece com um único `KNOWN` e acrescentar um exemplo de cálculo para cada combinação. | New |
| R-02 | Minor | aidlc/spaces/default/intents/261211-canvas-charts/construction/u3-token-price-chart/functional-design/rules.md > BR5.3 (texto de empty) | A frase de empty ("O primeiro ponto aparece em até 5 minutos.") é verdadeira para o 1h e o 4h, que leem amostras de 5 min. No 1D o primeiro ponto horário só existe depois de H + 1 h 5 min (BR1.5), então a promessa pode estar errada por até mais de uma hora e contradiz o 1D vazio de BR3.4. | Decidir se a frase muda por janela (texto do catálogo) ou se o empty do 1D usa outra frase, e registrar a decisão em BR5.3. | New |
| R-03 | Minor | aidlc/spaces/default/intents/261211-canvas-charts/construction/u3-token-price-chart/functional-design/functional-spec.md > Exemplos de cálculo, "Recuperação longa" | O exemplo diz que a passada grava de `C − 23 h` a `C − 1 h`. Pela BR1.5, a hora `C − 1 h` só é gravável a partir de `C + 5 min`, e antes disso a última é `C − 2 h`. O exemplo, escrito para os testes antes do código, não bate com a regra. | Corrigir o exemplo para "até a última hora com `H + 1 h 5 min ≤ agora`", ou fixar o instante da passada no exemplo. | New |
| R-04 | Minor | aidlc/spaces/default/intents/261211-canvas-charts/construction/u3-token-price-chart/functional-design/rules.md > BR1.1, BR3.3 e BR3.4 | A regra de "fonte habilitada" é avaliada no instante da passada para o ponto horário gravado, e no instante da leitura para os baldes de 5 min. Se uma fonte for desabilitada depois, o 1D (gravado) e o 1h e o 4h (lidos) deixam de concordar para a mesma hora, e a direção do mesmo token pode mudar entre janelas. A spec não registra esse efeito como aceito. | Registrar a divergência como suposição aceita em Assumptions & Open Questions, ou dizer que o 1h e o 4h usam o mesmo conjunto de fontes. | New |
| R-05 | Minor | aidlc/spaces/default/intents/261211-canvas-charts/construction/u3-token-price-chart/functional-design/rules.md > BR1.5 e BR1.8 | O desenho grava a hora inteira (até 5 000 tokens) numa só transação e uma hora que falha bloqueia as seguintes até sair da faixa de 23 h. A duração e o tamanho da transação não têm limite funcional nem alarme definido. A spec só diz que a duração entra no relatório de carga sem portão. | Registrar como pendência para o desenho não funcional que a métrica de falha da passada tenha alarme com janela de duas leituras, e que o tamanho da transação por hora seja medido no cenário de carga. | New |

### Validation Tool Results

| Tool | Result | Interpretation |
|---|---|---|
| required-sections, upstream-coverage, linter, type-check, traceability | Não executadas por este revisor | Revisão de leitura. O C4 e o C6 do `contract-summary.md` foram conferidos à mão contra a rota, os motivos de `UNKNOWN`, o `TOKEN_NOT_FOUND`, `PriceHistoryQuery.series` e os tipos selados, e batem com `entities.md` e `rules.md`. |

### Summary

O desenho é implementável e coerente com os contratos C4, C5 e C6: ponto horário imutável com chave única, recuperação ordenada de até 23 horas, retenção compatível com as amostras de 24 h, falha isolada da passada do P&L e ausência de zero no lugar de `unknown`. A principal lacuna é a derivação dos estados partial, gap e ready do gráfico, que deve virar uma tabela total antes da geração de código. Há um Major e quatro Minor, sem bloqueio.
