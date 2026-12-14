# RAID — Fidelidade ao canvas

Base: `feasibility-assessment.md`, `constraint-register.md`, `feasibility-questions.md` (Q1 a Q6 desta pasta, todas com A, e o resumo confirmado em 2026-12-13) e `investigation-notes.md`, no commit de partida `0367a99` [Q1] [Q6].

## Riscos

| ID | Risco | Prob. | Impacto | Mitigação |
|---|---|---|---|---|
| R-01 | Portão do `load-test` do scanner. A busca no servidor muda a lista do scanner, que é leitura pesada, e a publicação passa a exigir um run verde do `load-test` no mesmo SHA. Hoje o cenário que cobre a lista (`charts`, em `scripts/load/charts.mjs`) não está entre as opções do `load-test.yml`, então o portão não tem como passar sem o fundador (I-01) [Q1] | alta | alto (bloqueia a publicação, não o código) | a busca entra só na parte 2, com o código do cenário ampliado em `scripts/load/` e o seu teste `node:test`, e com um texto pronto para o fundador pôr no workflow (C-19). O run verde do cenário no SHA final fica como item da publicação (C-20) [Q1] [Q6] |
| R-02 | Os 33 alvos `Unverified` do `261211-canvas-charts`. Esse intent está pausado no Environment Provisioning, e o seu Build and Test fechou com Met 172, Not Met 0 e Unverified 33. Os 33 dependem do run do cenário `charts`, dos estágios de operação daquele plano e do `captures`. Este intent muda as mesmas telas (painel, scanner, detalhe do token) na mesma `main`, e o gráfico do P&L passa a abrir em 7D (Q4 da captura) [Q1] [desc] | média | médio | não fechar os 33 aqui. Quem retomar o `261211-canvas-charts` confere de novo, sobre o SHA final deste intent, os alvos de tela e de carga que este intent tocou. O run do `load-test` da publicação (R-01) e os runs do `captures` (C-17) servem aos dois intents (D-04) [Q1] [Q6] |
| R-03 | Contraste dos textos `muted` de 12 a 13 px. O canvas usa tamanhos menores que o app em rótulos e textos de apoio na cor `muted`. A regra de 4,5:1 vale igual em texto pequeno, e o teste de contraste confere pares de cor, não tamanhos [desc] [Q6] | média | médio | conferir nas duas paletas o par `muted` sobre cada fundo onde o texto pequeno aparece. Uma cor reprovada é ajustada no arquivo de tema e vai ao fundador; o tamanho segue o canvas [desc] [Q6] |
| R-04 | Volume de testes ajustados. Muda o texto lido por 9 a 11 arquivos de spec e por 25 a 35 arquivos Jest. Um ajuste pode apagar caso, baixar a cobertura ou passar a conferir outro comportamento [Q6] [desc] | média | médio | contar os casos do `verify.sh` no fim de cada parte contra a base de 110 (C-06); listar cada ajuste no resumo da Unit; antes do push, rodar os testes antigos com lista fechada que a mudança alcança (regra de `project.md` de 2026-12-13) [Q6] |
| R-05 | Um desvio escapa da lista do fundador. A comparação lado a lado acha uma diferença que não está na lista, ou um conflito novo com regra do produto aparece na comparação tela a tela [Q2] [Q3] [Q4] [Q5] | média | baixo | a comparação lado a lado de cada parte compara cada diferença com a lista consolidada do `feasibility-assessment.md`. Um conflito novo volta ao fundador como pergunta antes do código (Q4 da captura) [Q4] [desc] |
| R-06 | A busca no servidor fura o isolamento ou trata `unknown` como valor. O mint exato ou o começo do símbolo devolve dado de outra conta, ou um token com símbolo `unknown` aparece como achado [Q1] | baixa | alto | testes de isolamento e de `unknown` na rota, como pede a Q1; a lista do scanner não tem dado de cliente, mas o teste confere o tenant mesmo assim [Q1] |
| R-07 | A mudança do texto-base para 15 px e do h1 para o topo quebra a largura de 360 px de alguma tela, nos dois temas [Q6] [desc] | média | baixo | os specs de largura (`zz-u2-screen-width`, `u4-admin-width`) e as capturas em 360 px, a cada parte (C-13) [Q6] |
| R-08 | A captura nova do detalhe do token fica instável, porque precisa de um token selecionado e do detalhe pronto antes da foto [Q6] | média | baixo | a captura espera o detalhe pronto pelo `data-testid` dele, como as capturas de hoje esperam a lista [Q6] |

## Premissas

Nenhuma premissa retida: os pontos abaixo foram conferidos no código ou decididos nas perguntas [Q1] [Q6].

| ID | Fato conferido | Origem |
|---|---|---|
| A-01 | O assistente de bot já recebe `?chain=&mint=` do scanner, já começa em "Escolher tokens" com o token e já mostra "Token vindo do scanner adicionado à seleção." Falta só o link no detalhe do token [desc] [Q5] | `investigation-notes.md` §3.1 |
| A-02 | O canvas não tem largura nem altura calculada em estilo. Os 29 SVG são ícones e minigráficos [desc] [Q6] | `investigation-notes.md` §7 |
| A-03 | As 24 frases conferidas das 5 telas do REAL do web já estão no catálogo [Q6] | `investigation-notes.md` §2 |
| A-04 | O código dos apps no commit de partida `0367a99` é o mesmo do `b08d6de`, que o fundador testou [desc] | `investigation-notes.md`, cabeçalho |

## Problemas

| ID | Problema | Situação |
|---|---|---|
| I-01 | O `load-test.yml` não oferece o cenário `charts`. As opções são `u1`, `u4`, `u3`, `growth`, `u7`, `u7-jobs`, `u6`, `u5`, `legal`, `reacceptance`, `data-requests`, `real` e `pnl-by-mode`. Pôr o cenário no workflow é pendência do fundador desde o `261211-canvas-charts` (`team.md`, "Pendências da CI deste intent") [Q1] | aberto, com o fundador (D-01) |
| I-02 | O `261211-canvas-charts` está pausado no Environment Provisioning, com 33 alvos `Unverified` aceitos pelo fundador no Build and Test. Este intent roda na mesma `main` antes de ele terminar [Q1] [desc] | aberto; tratado em R-02 |
| I-03 | O `captures.yml` está com `timeout-minutes: 90`. O run nos dois temas foi estimado entre 1,5 e 2 h, e o limite precisa subir para 180 antes do primeiro run deste intent. A mudança é do fundador (C-18; Q8 da captura) [Q6] [desc] | aberto, com o fundador (D-02) |
| I-04 | Diferença sem explicação na base de casos. O `team.md` registra 125 casos em 29 arquivos no commit `6dab7e7` (`261210-restyle-v2`), e a medida deste intent no `0367a99` dá 110 casos em 31 arquivos (29 pastas). A diferença de 125 para 110 não foi investigada. Para este intent vale a medida do commit de partida (C-06) [Q6] [desc] | aberto; a ser explicado antes de a prática do `team.md` ser atualizada com a referência nova |

## Dependências

| ID | Dependência | Situação |
|---|---|---|
| D-01 | O fundador põe o cenário do scanner (`charts`, ampliado com a busca) nas opções do `load-test.yml`, a partir do texto pronto da parte 2, e roda o cenário no SHA final antes da publicação (C-19, C-20) [Q1] | pendente (I-01) |
| D-02 | O fundador sobe o `timeout-minutes` do job do `captures.yml` de 90 para 180 antes do primeiro run do `captures` deste intent (C-18) [Q6] [desc] | pendente (I-03) |
| D-03 | O fundador revisa as capturas e a comparação lado a lado no fim de cada uma das cinco partes, e aceita a lista de desvios do `feasibility-assessment.md` (C-14, C-22) [Q6] [Q4] | a cada parte |
| D-04 | Quem retomar o `261211-canvas-charts` confere de novo os alvos de tela e de carga que este intent tocou, sobre o SHA final dele (R-02) [Q1] [desc] | depois deste intent |
| D-05 | O canvas (`docs/design/reestilizacao-v2/canvas/*.dc.html`) e a comparação de 2026-12-13, como referência visual e ponto de partida [desc] | prontos |
| D-06 | A publicação na AWS e os convites esperam o fim deste intent (Q1 da captura) [desc] | depois deste intent |

## Sources

- [desc] Initial description: "Deixar os apps apps/web e apps/admin exatamente iguais ao protótipo do canvas da reestilização v2 (docs/design/reestilizacao-v2/canvas/*.dc.html): fontes, textos, links, layouts e a tela de login (painel de apresentação), inclusive os textos que os specs e os testes Jest leem, que mudam junto com os testes. Ponto de partida: a comparação em docs/design/reestilizacao-v2/comparacao-app-canvas-2026-12-13.md. O que o protótipo mostra e o produto não tem (busca de token, Criar bot PAPER com este token, intervalo de 5 min, a frase Ao entrar você aceita os Termos) vira pergunta do plano."
- [scope] Workflow-selected scope: `mvp`.
- [Q1] a [Q6]: `feasibility-questions.md`, nesta pasta, todas com a opção A e o resumo confirmado ("Looks correct"). As perguntas da captura são citadas como "Qn da captura" e vêm de `ideation/intent-capture/intent-capture-questions.md`, todas com A [Q1] [Q6].
- Evidência do código, do canvas e dos workflows: `investigation-notes.md`, nesta pasta; `.github/workflows/load-test.yml` e `.github/workflows/captures.yml` no commit de partida `0367a99`; `build-and-test-summary.md` do intent `261211-canvas-charts` [Q1] [Q6].

## Assumptions & Open Questions

None.
