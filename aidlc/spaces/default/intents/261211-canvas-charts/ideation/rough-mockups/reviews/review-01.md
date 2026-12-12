## Review

**Verdict:** READY
**Reviewer:** aidlc-product-lead-agent
**Date:** 2026-12-11T20:12:29Z
**Iteration:** 1
**Verdict Dictated:** no

### Findings

| ID | Severity | Location | Finding | Required action | Status |
|---|---|---|---|---|---|
| R-01 | Major | aidlc/spaces/default/intents/261211-canvas-charts/ideation/rough-mockups/wireframes.md > E2, estado "Sem amostras de 24 h" | A tendência de um token sem dado aparece como linha plana. Uma linha plana lê-se como "variação zero", e o gráfico do P&L (E1) e o detalhe (E3) tratam o dado ausente de outro modo: sem linha, só `unknown`. Isso contradiz a regra de que dado ausente é `unknown` e nunca zero. A decisão de seguir a prancheta não aparece na lista de diferenças do fim do arquivo. | Decidir e escrever uma regra só para o dado ausente nos três gráficos. Ou a célula da tendência fica vazia, ou mostra o texto `unknown`. Ou a linha plana tracejada fica registrada como exceção da prancheta, com o motivo, na lista do fundador. | New |
| R-02 | Minor | aidlc/spaces/default/intents/261211-canvas-charts/ideation/rough-mockups/wireframes.md > E2 e E3, estados | O E1 define os estados de carregando e de erro. O E2 (colunas 24h e Tendência) e o E3 (gráfico de preço) não dizem o que aparece enquanto a série carrega nem quando a rota da série falha. Nesse caso a tabela do scanner não pode quebrar. | Acrescentar, em E2 e E3, os estados de carregando e de erro. Dizer também se uma falha da série afeta só as colunas novas ou o scanner todo. | New |
| R-03 | Minor | aidlc/spaces/default/intents/261211-canvas-charts/ideation/rough-mockups/wireframes.md > E2, acessibilidade | A coluna "Tendência" é `aria-hidden`, mas o cabeçalho fica como `columnheader`. Um leitor de tela anuncia uma coluna de células vazias. A tendência de um token com amostras parciais também não tem equivalente em texto. | Dizer se o cabeçalho "Tendência" também fica oculto aos leitores de tela. Dizer se a direção está só na variação de 24h, que é `unknown` nas amostras parciais, e aceitar essa perda de informação por escrito. | New |
| R-04 | Minor | aidlc/spaces/default/intents/261211-canvas-charts/ideation/rough-mockups/wireframes.md > E1 e E3, janelas e períodos | Os estados do E1 e do E3 usam textos diferentes para o mesmo caso ("histórico desde 12/12" e "histórico desde <hora>"), e o texto de E3 "sem nenhum ponto" difere do de E1. O E1 não define a granularidade do rótulo quando o histórico passa de um dia. | Fixar um formato do rótulo "histórico desde" por janela (hora ou data) e a frase de "sem histórico" dos dois gráficos, ou registrar que a diferença é intencional. | New |

### Summary

Os esboços cobrem bem os três gráficos: estados vazios, histórico parcial, acessibilidade, 360 px e a lista de diferenças em relação às pranchetas, e cada item traça ao escopo (B1 a B3, Q1 a Q3). O ponto que merece decisão antes de aprovar é o tratamento do dado ausente na tendência do scanner, que contradiz o `unknown` dos outros dois gráficos. Os demais são lacunas pequenas de estados e de texto.
