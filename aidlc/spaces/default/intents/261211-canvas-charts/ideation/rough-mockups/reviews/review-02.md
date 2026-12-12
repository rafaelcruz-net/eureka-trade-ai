## Review

**Verdict:** READY
**Reviewer:** aidlc-product-lead-agent
**Date:** 2026-12-11T20:16:18Z
**Iteration:** 1
**Verdict Dictated:** no

### Findings

| ID | Severity | Location | Finding | Required action | Status |
|---|---|---|---|---|---|
| R-01 | Major | aidlc/spaces/default/intents/261211-canvas-charts/ideation/rough-mockups/wireframes.md > E2, estado "Sem amostras de 24 h" | A tendência de um token sem dado aparece como linha plana. Uma linha plana lê-se como "variação zero", e o gráfico do P&L (E1) e o detalhe (E3) tratam o dado ausente de outro modo: sem linha, só `unknown`. Isso contradiz a regra de que dado ausente é `unknown` e nunca zero. A decisão de seguir a prancheta não aparece na lista de diferenças do fim do arquivo. | Decidir e escrever uma regra só para o dado ausente nos três gráficos. Ou a célula da tendência fica vazia, ou mostra o texto `unknown`. Ou a linha plana tracejada fica registrada como exceção da prancheta, com o motivo, na lista do fundador. | Resolved (reviewer) |
| R-02 | Minor | aidlc/spaces/default/intents/261211-canvas-charts/ideation/rough-mockups/wireframes.md > E2 e E3, estados | O E1 define os estados de carregando e de erro. O E2 (colunas 24h e Tendência) e o E3 (gráfico de preço) não dizem o que aparece enquanto a série carrega nem quando a rota da série falha. Nesse caso a tabela do scanner não pode quebrar. | Acrescentar, em E2 e E3, os estados de carregando e de erro. Dizer também se uma falha da série afeta só as colunas novas ou o scanner todo. | Resolved (reviewer) |
| R-03 | Minor | aidlc/spaces/default/intents/261211-canvas-charts/ideation/rough-mockups/wireframes.md > E2, acessibilidade | A coluna "Tendência" é `aria-hidden`, mas o cabeçalho fica como `columnheader`. Um leitor de tela anuncia uma coluna de células vazias. A tendência de um token com amostras parciais também não tem equivalente em texto. | Dizer se o cabeçalho "Tendência" também fica oculto aos leitores de tela. Dizer se a direção está só na variação de 24h, que é `unknown` nas amostras parciais, e aceitar essa perda de informação por escrito. | Resolved (reviewer) |
| R-04 | Minor | aidlc/spaces/default/intents/261211-canvas-charts/ideation/rough-mockups/wireframes.md > E1 e E3, janelas e períodos | Os estados do E1 e do E3 usam textos diferentes para o mesmo caso ("histórico desde 12/12" e "histórico desde <hora>"), e o texto de E3 "sem nenhum ponto" difere do de E1. O E1 não define a granularidade do rótulo quando o histórico passa de um dia. | Fixar um formato do rótulo "histórico desde" por janela (hora ou data) e a frase de "sem histórico" dos dois gráficos, ou registrar que a diferença é intencional. | Resolved (reviewer) |
| R-05 | Minor | aidlc/spaces/default/intents/261211-canvas-charts/ideation/rough-mockups/wireframes.md > E2, wireframe da tabela (linha TOKEN B) | A linha do TOKEN B, com preço `unknown`, ainda desenha uma linha plana (`————————`) na coluna "Tendência". É exatamente o que o texto do estado "Sem amostras de 24 h" e a regra comum proíbem. Quem olhar só o desenho vai ler variação zero. | Trocar o desenho da célula do TOKEN B pelo selo neutro `unknown`, sem traço. | New |
| R-06 | Minor | aidlc/spaces/default/intents/261211-canvas-charts/ideation/rough-mockups/wireframes.md > E3, acessibilidade | O E2 define a direção em texto para o leitor de tela, incluindo "sem dados suficientes". O E3 só pede um nome acessível "com o token, a janela e a direção". Não diz o que o nome diz sem dado nem com histórico parcial, ao contrário do E1 ("sem dados suficientes"). | Repetir no E3 a regra do E1: com dado insuficiente ou sem nenhum ponto, o nome acessível termina em "sem dados suficientes". | New |

> R-01 Reviewer note: A regra comum "Dado ausente" proíbe linha plana ou no zero nos três gráficos. O E2 aplica a regra, e a diferença 4 vai para a lista do fundador. Resta só o desenho do E2, tratado em um achado novo.

> R-02 Reviewer note: O E2 e o E3 agora têm carregando e erro da série. O alcance da falha está dito: a tabela do scanner e o painel de detalhe continuam funcionando, e a regra comum reforça isso.

> R-03 Reviewer note: O desenho é `aria-hidden`, e a célula leva a direção em texto, inclusive "sem dados suficientes" e o caso de amostras parciais. O cabeçalho "Tendência" continua visível e como `columnheader`.

> R-04 Reviewer note: Os formatos "histórico desde HH:mm" e "histórico desde dd/mm" estão fixados por janela. A frase de "sem histórico" é única, com prazo por gráfico (1 hora e 5 minutos).

### Summary

A revisão resolveu os quatro achados anteriores. Os três gráficos têm agora uma regra única para dado ausente, formatos de janela fixos, estados de carregando e erro e acessibilidade coerente com o `unknown`. Sobram duas inconsistências menores, o desenho de TOKEN B no E2 e o nome acessível do E3 sem dado. Nenhuma impede a engenharia de começar.
