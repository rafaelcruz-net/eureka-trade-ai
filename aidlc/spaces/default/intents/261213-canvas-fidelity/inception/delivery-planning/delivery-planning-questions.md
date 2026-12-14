# Planejamento de entrega — Fidelidade ao canvas — Perguntas

Base: a descrição inicial do intent [desc], o escopo `mvp` [scope], `inception/units-generation/unit-of-work.md`, `unit-of-work-dependency.md` e `unit-of-work-story-map.md` (U1 a U5; U2 a U5 dependem só da U1), `inception/contract-design/contract-summary.md` (C1 a C6), `inception/user-stories/stories.md`, `inception/refined-mockups/mockups.md`, `ideation/scope-definition/intent-backlog.md`, `inception/practices-discovery/team-practices.md` e `aidlc-state.md`. O modelo de formato é a etapa de planejamento de entrega do intent `261211-canvas-charts`.

Neste plano, um Bolt é uma passada de construção sobre uma parte do trabalho que termina em algo que roda.

As respostas seguem a opção recomendada, por pedido do fundador de 2026-12-14 ("Faça sempre todas as recomendadas") [desc].

## Sources

- [desc] Initial description: "Deixar os apps apps/web e apps/admin exatamente iguais ao protótipo do canvas da reestilização v2 (docs/design/reestilizacao-v2/canvas/*.dc.html): fontes, textos, links, layouts e a tela de login (painel de apresentação), inclusive os textos que os specs e os testes Jest leem, que mudam junto com os testes. Ponto de partida: a comparação em docs/design/reestilizacao-v2/comparacao-app-canvas-2026-12-13.md. O que o protótipo mostra e o produto não tem (busca de token, Criar bot PAPER com este token, intervalo de 5 min, a frase Ao entrar você aceita os Termos) vira pergunta do plano."
- [scope] Workflow-selected scope: `mvp`.
- As perguntas das etapas anteriores são citadas como "Qn do escopo", "Qn das práticas", "Qn das Units" e "Qn dos contratos", todas respondidas.

## Assumptions & Open Questions

None.

## Já decidido

- A primeira Unit é a fatia fina da B1, provada pelo spec novo só de leitura e pelo run do `captures` nos dois temas (Q2 das práticas).
- A ordem de valor do backlog é B1, B2, B3, B4 e B5, e uma parte só começa quando a anterior fecha com a revisão visual aprovada (Q1 e Q4 do escopo).
- O grafo tem só as arestas técnicas: U2 a U5 dependem só da U1 (Q2 das Units).
- Trabalhamos sozinhos, com commits direto em `main`, sem branch por Bolt; a construção roda uma Unit de cada vez, em série, com ponto de controle no fim de cada uma, provado só pelo run verde do `ci` (`team.md`; `aidlc-state.md`).

## Q1. [Sequência] Como os Bolts se organizam?

A. Um Bolt por Unit, em série, na ordem do backlog: B1 = U1 (a fatia), B2 = U2, B3 = U3, B4 = U4 e B5 = U5. Sem modelo formal de pontuação: a ordem sai de "fatia primeiro, depois valor" e da regra de revisão visual, que já pedem B2 antes de B3, B3 antes de B4 e B4 antes de B5 (Recomendada: o caminho do convidado — entrar, achar um token, criar o bot e acompanhar — fica pronto no fim do B3; cada ponto de controle tem uma comparação lado a lado de tamanho que o fundador revisa)
B. Depois da U1, as U2 a U5 em paralelo
C. Dois Bolts depois da fatia: U2 e U3 juntas, e U4 e U5 juntas
X. Other (please specify)

[Answer]: A

## Q2. [Fora do agente] Como tratamos as ações que só o fundador faz?

Quatro coisas dependem de você: subir o `timeout-minutes` do `captures.yml` de 90 para 180; acrescentar ao `verify.sh` a linha do spec da fatia; colar no `load-test.yml` o cenário do scanner ampliado com a busca e rodá-lo no SHA final; e o `deploy.yml` antes da primeira publicação.

A. Cada ação entra no Bolt que precisa dela, com o texto pronto: o `timeout-minutes` e a linha do `verify.sh` no B1; o texto do `load-test.yml` entregue no B2, com o run verde no SHA final para a publicação, sem segurar os Bolts seguintes; o `deploy.yml` fica para a publicação, fora deste intent. Uma ação atrasada segura só o ponto de controle do Bolt dela (Recomendada)
B. Todas as ações juntas no fim do B5
X. Other (please specify)

[Answer]: A

## Q3. [Risco] O que atacamos cedo?

A. Os riscos que a fatia já cobre (tipografia, h1 por propriedade em todas as telas dos dois apps, varredura nos dois apps e o primeiro run do `captures` nos dois temas, com o tempo medido contra o limite de 180 minutos) ficam no B1; a busca no servidor, a única mudança de leitura pesada, é o primeiro item do B2 (Recomendada)
B. A busca no servidor primeiro, antes da fatia
X. Other (please specify)

[Answer]: A
