# Riscos e justificativa da ordem — Fidelidade ao canvas

Um Bolt é uma passada de construção sobre uma parte do trabalho que termina em algo que roda; a fatia fina (walking skeleton, de Cockburn) é a versão mínima que atravessa o caminho inteiro para provar que as peças se ligam. Respostas Q1 a Q3 com A [Q1] [Q3].

Base: `delivery-planning-questions.md` e `bolt-plan.md` desta pasta, `inception/units-generation/unit-of-work-dependency.md`, `ideation/scope-definition/intent-backlog.md` e `ideation/feasibility/raid-log.md` [desc] [scope].

## Sources

- [desc] Initial description: "Deixar os apps apps/web e apps/admin exatamente iguais ao protótipo do canvas da reestilização v2 (docs/design/reestilizacao-v2/canvas/*.dc.html): fontes, textos, links, layouts e a tela de login (painel de apresentação), inclusive os textos que os specs e os testes Jest leem, que mudam junto com os testes. Ponto de partida: a comparação em docs/design/reestilizacao-v2/comparacao-app-canvas-2026-12-13.md. O que o protótipo mostra e o produto não tem (busca de token, Criar bot PAPER com este token, intervalo de 5 min, a frase Ao entrar você aceita os Termos) vira pergunta do plano."
- [scope] Workflow-selected scope: `mvp`.
- [Q1] a [Q3]: as perguntas de `delivery-planning-questions.md`, nesta pasta.

## Heurística

"Fatia primeiro, depois valor" (Cockburn para o primeiro Bolt; ordem de valor de Cohn para os demais), sem pontuação WSJF (Weighted Shortest Job First, valor e urgência divididos pelo tamanho) [Q1]. A pontuação não mudaria nada: a regra de revisão visual do escopo (Q4) já fixa B2 → B3 → B4 → B5, e o valor para o convidado segue a mesma ordem.

## Por que esta ordem

1. **B1 (U1) primeiro:** é a única Unit de que todas as outras dependem no grafo, e é a fatia. Ela concentra os riscos de base [Q3]: a tipografia nova nos dois apps, o h1 por propriedade em todas as telas com sessão (o maior raio de impacto nos specs), a varredura de termos nos dois apps e o primeiro run do `captures` nos dois temas, cujo tempo pode passar de 180 minutos (R-08).
2. **B2 (U2):** entrega o que o convidado mais vê (scanner e painel) e a única mudança no servidor, a busca, a leitura pesada que aciona o portão de carga (R-01). A busca é o primeiro item do Bolt, para que o cenário de carga e o texto do `load-test.yml` saiam cedo.
3. **B3 (U3):** fecha o caminho do convidado (criar e acompanhar o bot, P&L, conta e textos legais).
4. **B4 (U4):** as telas do REAL só chegam ao convidado depois do rollout do REAL; ficam depois do caminho PAPER.
5. **B5 (U5):** a ferramenta do fundador, sem convidado; fica por último.

## Desvios da ordem topológica

Nenhum. Pelo grafo, qualquer ordem de U2 a U5 depois da U1 é válida; a ordem escolhida é uma delas, justificada acima pela revisão visual e pelo valor.

## Riscos acompanhados

| Risco | Onde é atacado | Sinal |
|---|---|---|
| h1 por propriedade quebra specs que buscam o h1 | B1 | specs do `verify.sh` verdes no `ci` e contagem de casos sem perda |
| `captures` nos dois temas passa de 180 min (R-08) | B1 | tempo do primeiro run no resumo da Unit; acima disso, a divisão volta ao fundador |
| busca sem índice fora da meta (R-01) | B2 | cenário de carga com a busca; NFR5.2 devolve a decisão ao fundador |
| texto que os specs leem muda e um caso some (R-04) | todos | contagem contra 110 casos no fim de cada Bolt |
| link do botão perde o token sem sessão | B2 | C6: origem do login com a query |

## Assumptions & Open Questions

None.
