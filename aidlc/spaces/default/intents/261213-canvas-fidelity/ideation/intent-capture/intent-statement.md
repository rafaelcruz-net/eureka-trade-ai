# Declaração do objetivo — Fidelidade ao canvas

## Problem Statement

O pedido é deixar os apps `apps/web` e `apps/admin` exatamente iguais ao protótipo do canvas da reestilização v2, nas fontes, nos textos, nos links, nos layouts e na tela de login, inclusive nos textos que os specs e os testes Jest leem, que mudam junto com os testes [desc].

O app não mostra o produto que o fundador desenhou e aprovou no canvas: os links, os textos, os layouts e o login estão diferentes [Q1]. A comparação de 2026-12-13 achou no `apps/web` cerca de 17 diferenças mantidas de propósito pela decisão de não mudar texto, 9 lacunas e 4 itens que o produto não tem [desc].

## Target Customer

- Os convidados do beta usam o `apps/web` [Q1].
- O fundador usa o `apps/admin`, que entra com a mesma régua do `apps/web` [Q1] [Q2].

## Success Metrics

| Métrica | Como medir | Fonte |
|---|---|---|
| Cada tela dos dois apps é igual à sua prancheta do canvas | comparação lado a lado de cada prancheta com a tela do app, cuja lista de diferenças termina vazia ou só com os desvios aceitos pelo fundador | [Q8] |
| A revisão visual do fundador aprova cada parte | run do `captures` de cada parte nos dois temas, em 1280 e 360 px, no Chromium, no Firefox e no WebKit | [Q8] |
| A CI fica verde no commit de cada parte, com os testes ajustados ao texto novo, sem baixar a cobertura e sem apagar caso | workflow `ci` (piso de 80% no backend e em cada app web) | [Q6] [Q8] |
| A CSP estrita do `apps/web` continua igual e nada usa `style` | teste da CSP, ESLint e specs de CSP no navegador | [Q6] [memory:M1] |

## Initiative Trigger

O fundador testou o app local (commit `b08d6de`) e viu que as telas não seguem o protótipo. O produto precisa aparecer como foi desenhado antes da publicação na AWS e dos convites [Q1].

## Initial Scope Signal

**Escopo do fluxo (workflow-selected):** `mvp` [scope].

**Dentro** [Q2] [Q3] [Q4] [Q5] [Q7]:
- todas as telas dos dois apps com a régua de "exatamente igual", começando pela comparação do `apps/admin` com o canvas [Q2];
- a busca de token no scanner e o botão "Criar bot PAPER com este token" no detalhe do token [Q3];
- no scanner, as 7 colunas do canvas. Holders, Idade e Risco passam para o detalhe do token. Ficam 3 filtros à vista e os outros 5 em "Mais filtros" [Q5];
- "desconhecido" no texto da tela, com o código mantendo o tipo `unknown` explícito [Q5] [memory:M3];
- a marca "MemeTrade" em todas as telas [Q5];
- no login, o painel de apresentação do canvas e os links de Termos de uso e de Política de privacidade, sem a frase "Ao entrar, você aceita…". O aceite explícito continua [Q7];
- o gráfico do P&L PAPER abrindo em 7D, com o spec da fatia ajustado [Q4].

**Onde a regra do produto vence o canvas (o visual segue o canvas, e cada desvio entra na lista do fundador)** [Q4]:
- "Carteira do bot" só aparece no menu com o REAL ligado [Q4];
- o rodapé legal fica nas telas logadas [Q4];
- o painel continua mostrando o resultado "desde o início" [Q4];
- a lista de bots mantém PAPER e REAL, o filtro e a coluna Modo, e ganha a coluna "Seleção" [Q4].

Também entram na lista do fundador o seletor do gráfico do detalhe sem o 5 min [Q3] e a marca "MemeTrade" no login, onde a prancheta diz "MemeTrade Analytics" [Q5].

**Fora** [Q3] [Q6]:
- o intervalo de 5 min no gráfico do detalhe (o seletor mostra 1h, 4h e 1D) [Q3];
- qualquer regra de negócio nova além da busca e do botão [Q3] [Q6];
- pacote novo de produção, CSP afrouxada e `style` [Q6] [memory:M1];
- soma de PAPER e REAL [Q6] [memory:M2];
- promessa de lucro [Q6] [memory:M4];
- os dados de exemplo e os marcadores entre colchetes do canvas como texto real [Q6];
- implantação [Q6].

**Encaminhado aos estágios seguintes (Feasibility e Scope Definition)** [Q2] [Q3] [Q6]:
- A comparação do `apps/admin` com o canvas é a primeira tarefa, e só depois dela se conhece o volume do trabalho no admin [Q2]. Um conflito com regra do produto que ela achar volta ao fundador como pergunta, como os da Q4 [Q4].
- "Sem apagar caso" usa como base o número de casos do `verify.sh` medido no commit de partida deste intent, como no `261210-restyle-v2` [Q6].
- A Feasibility responde se a busca de token e o botão "Criar bot PAPER com este token" precisam de mudança no servidor. Se precisarem, o escopo deixa de ser só visual, e o portão do `load-test` passa a valer na publicação [Q3].

## Sources

- [desc] Initial description: "Deixar os apps apps/web e apps/admin exatamente iguais ao protótipo do canvas da reestilização v2 (docs/design/reestilizacao-v2/canvas/*.dc.html): fontes, textos, links, layouts e a tela de login (painel de apresentação), inclusive os textos que os specs e os testes Jest leem, que mudam junto com os testes. Ponto de partida: a comparação em docs/design/reestilizacao-v2/comparacao-app-canvas-2026-12-13.md. O que o protótipo mostra e o produto não tem (busca de token, Criar bot PAPER com este token, intervalo de 5 min, a frase Ao entrar você aceita os Termos) vira pergunta do plano."
- [scope] Workflow-selected scope: `mvp`.
- [Q1] a [Q8]: `intent-capture-questions.md`, todas com a opção A e o resumo confirmado.
- [memory:M1] `aidlc/spaces/default/memory/project.md#Forbidden`: NEVER afrouxar a CSP do `apps/web` sem uma decisão registrada do fundador.
- [memory:M2] `aidlc/spaces/default/memory/project.md#Forbidden`: NEVER somar os modos PAPER e REAL num total geral.
- [memory:M3] `aidlc/spaces/default/memory/project.md#Mandated`: ALWAYS representar dado de mercado ausente como `unknown`, nunca como zero.
- [memory:M4] `aidlc/spaces/default/memory/project.md#Forbidden`: NEVER prometer lucro ou garantia de detecção de fraude.

## Assumptions & Open Questions

None.
