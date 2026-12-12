## Review

**Verdict:** READY
**Reviewer:** aidlc-product-lead-agent
**Date:** 2026-12-11T23:25:46Z
**Iteration:** 1
**Verdict Dictated:** no

Os mockups cobrem as histórias US1.1 a US3.2 com todos os estados (com dados, parcial, `unknown`, vazio, sem bot, carregando, erro e 360 px), seguem as respostas Q1 a Q3 e a prancheta, e respeitam a regra de não usar `style` (as medidas viram classes e os valores calculados viram atributos do SVG). Um engenheiro consegue começar sem voltar com perguntas. Fica um ponto que o fundador deve pesar antes de aprovar: o contraste da grade e da linha do zero em `--divider`. O resto é de acabamento.

### Findings

| ID | Severity | Location | Finding | Required action | Status |
|---|---|---|---|---|---|
| R-01 | Major | aidlc/spaces/default/intents/261211-canvas-charts/inception/refined-mockups/mockups.md > M1.1 (grade e linha do zero) e accessibility-checklist.md > A7 | A grade e a linha do zero ficam em `--divider` (`#eef0f4` no claro e `#1e2025` no escuro, sobre o fundo do cartão), que tem contraste perto de 1,1:1. A7 exige 3:1 para "linha, grade, tendência e anel" nos dois temas. Os dois textos se contradizem: ou o teste de contraste reprova, ou a grade é excluída do teste sem dizer. A linha do zero é a única referência do eixo Y sem rótulos (Q3), e com esse contraste ela some. | Decidir e escrever: ou a linha do zero usa uma cor do tema com pelo menos 3:1 (a grade pode continuar em `--divider`, como na prancheta, e A7 passa a excluir a grade decorativa), ou o fundador aceita a linha do zero quase invisível. Se a cor mudar, o ajuste vai no `theme.css` e ao fundador. | New |
| R-02 | Minor | aidlc/spaces/default/intents/261211-canvas-charts/inception/refined-mockups/mockups.md > M2 (Tendência) e M1.3 (lacuna) e design-system-mapping.md > Cores | `--unknown` serve a dois sentidos: "tendência estável" (dado conhecido) e "lacuna sem dado". Isso fere a regra de que cada cor tem um único sentido. Q1 escolheu essa cor para a estável, então só a lacuna precisa de cuidado. | Manter a escolha de Q1 e registrar a ambiguidade na lista do fundador; o texto "estável" lido por leitor de tela e o selo `unknown` distinguem os casos. | New |
| R-03 | Minor | aidlc/spaces/default/intents/261211-canvas-charts/inception/refined-mockups/mockups.md > M1.3 | A lacuna no meio da série é só um traço pontilhado dentro do SVG, sem texto visível nem no nome acessível. A8 e A9 dizem que `unknown` tem sempre texto fora do SVG, e isso só vale hoje para o trecho inicial ("histórico desde"). | Dizer como a lacuna interior é anunciada (por exemplo, o nome acessível ou uma linha de apoio abaixo do gráfico com "dados ausentes em N horas"), ou declarar que é aceito no beta. | New |
| R-04 | Minor | aidlc/spaces/default/intents/261211-canvas-charts/inception/refined-mockups/mockups.md > M3 | O detalhe não descreve a lacuna no meio do 1h e do 4h (balde de 5 min sem amostra, AC3.1.2), os rótulos do eixo X por janela nem o número deles em 360 px. O M1 tem tudo isso. | Acrescentar uma linha em M3 com o número de rótulos por janela e a regra de lacuna igual à do M1.3. | New |
| R-05 | Minor | aidlc/spaces/default/intents/261211-canvas-charts/inception/refined-mockups/mockups.md > M1.1 (eixo X do desenho) | Os 7 rótulos do desenho vão de 4 em 4 horas (10h a 06h) e o último é 09h, só 3 horas depois do anterior. O texto diz que o último rótulo é a última hora fechada, mas o espaçamento não é regular. | Corrigir o exemplo ou escrever a regra de escolha dos rótulos do 1D. | New |
| R-06 | Minor | aidlc/spaces/default/intents/261211-canvas-charts/inception/refined-mockups/mockups.md > M1.1 e M1.5 | O desenho do cartão não mostra o número atual do P&L PAPER que o Q2 usa como substituto do valor ao passar o mouse, nem diz que ele fica fora do cartão do gráfico. M1.5 também não separa "nunca teve bot PAPER" de "todos os bots excluídos" (AC1.2.3, em que a série continua). | Indicar onde está o número do bloco PAPER em relação ao gráfico e escrever a frase de M1.5 só para a conta que nunca teve bot PAPER. | New |

### Summary

Os mockups estão completos e fiéis às histórias e a Q1 a Q3, e podem ir para a engenharia. Antes de aprovar, o fundador deve decidir o contraste da linha do zero e da grade, que hoje contradiz o critério de 3:1.
