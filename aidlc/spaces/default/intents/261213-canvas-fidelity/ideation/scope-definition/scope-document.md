# Documento de escopo — Fidelidade ao canvas

Base: `scope-definition-questions.md` (Q1 a Q5 desta pasta, todas com A, e o resumo confirmado em 2026-12-13), `ideation/intent-capture/intent-statement.md` (Q1 a Q8 da captura), `ideation/feasibility/feasibility-assessment.md`, `constraint-register.md`, `raid-log.md` e `investigation-notes.md` (Q1 a Q6 da viabilidade), e a comparação `docs/design/reestilizacao-v2/comparacao-app-canvas-2026-12-13.md`, no commit de partida `0367a99` [desc] [Q1].

A régua do intent é uma só: cada tela dos dois apps fica igual à sua prancheta do canvas, inclusive nos textos que os specs e os testes Jest leem, que mudam junto com os testes. Uma diferença só fica se estiver na lista fechada de desvios do fundador (Q1, Q2 e Q8 da captura; C-14) [desc] [Q3].

## Dentro do escopo

Todas as capacidades abaixo são Must. Não há Should nem Could: o que não era necessário já ficou fora na captura e na viabilidade, e a publicação espera o intent inteiro [Q1].

| Capacidade | Prioridade | Parte | Origem |
|---|---|---|---|
| Tipografia do canvas nos dois apps: h1 com peso 700 e espaçamento −0,02em, texto-base de 15 px e a JetBrains Mono 500 servida pelos dois apps (arquivo de fonte com licença OFL, não pacote) [Q1] | Must | B1 | Q6 da viabilidade; C-05 |
| Moldura do `apps/web` como no canvas: h1 da tela no topo com o selo do modo, ícones no menu, marca "MemeTrade" e "desconhecido" no texto da tela, com o código mantendo o tipo `unknown` explícito [Q1] [desc] | Must | B1 | Q5 da captura; C-04 |
| Login com o painel de apresentação do canvas e os links de Termos de uso e de Política de privacidade, sem a frase "Ao entrar, você aceita…"; o aceite explícito continua [Q1] [desc] | Must | B1 | Q7 da captura; C-23 |
| Busca de token no scanner, no servidor: parâmetro novo da lista do scanner (começo do símbolo ou mint exato), com contrato, tipos gerados e testes [Q1] | Must | B2 | Q3 da captura; Q1 da viabilidade; C-08 |
| Botão "Criar bot PAPER com este token" no detalhe do token, só no app [Q1] [desc] | Must | B2 | Q3 da captura; C-09 |
| Scanner com as 7 colunas do canvas, 3 filtros à vista e 6 em "Mais filtros" (Idade máxima, Volume 24h mínimo, Holders mínimo, Risco máximo, Fonte e Ordem; Q2 dos esboços), detalhe fixo com Holders, Idade e Risco [Q1] | Must | B2 | Q5 da captura |
| Painel com o aviso "Fonte simulada ativa", os cartões "desde o início", "Do scanner", "Seus bots" e o gráfico do P&L PAPER abrindo em 7D [Q1] | Must | B2 | Q4 da captura |
| Assistente de bot com as 5 etapas e os nomes do canvas, mantendo na etapa 1 a escolha entre Simulado e Real e a estratégia modelo [Q1] | Must | B3 | Q5 da viabilidade; C-09 |
| Resto do PAPER no layout do canvas: lista "Bots PAPER" (com PAPER e REAL e a coluna "Seleção"), detalhe do bot, P&L, Conta, convite, novo aceite, termos e privacidade [Q1] | Must | B3 | Q4 da captura; Q3 da viabilidade |
| As 5 telas do REAL do `apps/web` no layout do canvas; os textos já estão no catálogo [Q1] | Must | B4 | Q6 da viabilidade; A-03 |
| `apps/admin` completo: moldura com o h1 no topo e a nota fixa, entrada com os dois botões de carteira à vista, layouts de Estado, Feedback e Kill switch REAL, "Vigente", páginas legais públicas com abas e o rodapé legal [Q1] | Must | B5 | Q2 da captura; Q4 da viabilidade; C-15, C-24 |
| Captura nova do detalhe do token na suíte `captures` [Q1] | Must | B2 | Q6 da viabilidade; R-08 |
| Testes que leem os textos e a estrutura novos ajustados junto, sem apagar caso e sem baixar a cobertura, cada ajuste listado no resumo da Unit [Q2] | Must | todas | Q6 e Q8 da captura; C-06, C-07 |

## Fora do escopo

| Item | MoSCoW | Origem |
|---|---|---|
| Intervalo de 5 min no gráfico do detalhe do token (o seletor mostra 1h, 4h e 1D) [Q1] | Won't | Q3 da captura |
| "Variação 24h" no "Ordenar por" do scanner [Q1] | Won't | Q2 da viabilidade; C-10 |
| "Conta criada em" na Conta [Q1] | Won't | Q2 da viabilidade; C-10 |
| Coluna "Decisão" nos tokens do último ciclo do bot [Q1] | Won't | Q2 da viabilidade; C-10 |
| Qualquer outra mudança no servidor ou regra de negócio além da busca e do botão [Q1] [desc] | Won't | Q6 da captura; C-09, C-10 |
| Pacote novo de produção, CSP afrouxada e o atributo `style` [Q1] [desc] | Won't | Q6 da captura; C-02, C-03 |
| Soma de PAPER e REAL em qualquer tela [Q1] [desc] | Won't | Q6 da captura; C-11 |
| Promessa de lucro, e os dados de exemplo e os marcadores entre colchetes do canvas como texto real [Q1] [desc] | Won't | Q6 da captura; C-12 |
| Mudança nas caixas de aceite do convite e do novo aceite (o aviso de risco continua com aceite explícito) [Q1] | Won't | Q3 da viabilidade; C-16, C-23 |
| Implantação na AWS; a publicação espera o fim do intent [Q1] [desc] | Won't | Q1 e Q6 da captura; C-20 |

## Ordem de entrega

Cinco partes, nesta ordem, cada uma com a sua revisão visual; a parte 1 vem antes das outras porque todas usam a moldura, as fontes e o login dela (Q6 da viabilidade; C-17) [Q1] [desc]:

1. **B1 — base comum (o esqueleto):** tipografia nos dois apps, moldura do web, "desconhecido", marca e login;
2. **B2 — scanner e painel:** a busca no servidor, o botão, o detalhe fixo, o painel e a captura nova do detalhe;
3. **B3 — o resto do PAPER:** bots, assistente, detalhe do bot, P&L, Conta, convite, novo aceite, termos e privacidade;
4. **B4 — as 5 telas do REAL do web;**
5. **B5 — o `apps/admin`:** moldura, entrada e telas.

Os itens, as pranchetas, a prova e as dependências de cada parte estão no `intent-backlog.md` [Q1].

## Critério de pronto de cada parte

Uma parte está pronta quando [Q2]:

- o run do `ci` do commit está verde (jobs `smoke` e `e2e`), com a árvore limpa fora dos registros do AI-DLC e o commit no remoto (C-21) [Q2];
- o `verify.sh` tem pelo menos os 110 casos da base do commit `0367a99`, sem caso apagado (C-06) [Q2];
- a cobertura fica em pelo menos 80% em cada app web e no backend (C-07) [Q2];
- cada teste ajustado está listado no resumo da Unit [Q2];
- a comparação lado a lado das pranchetas da parte termina vazia ou só com desvios da lista do fundador (C-14) [Q2] [Q3];
- o fundador aprovou o run do `captures` da parte nos dois temas, em 1280 e 360 px, no Chromium, no Firefox e no WebKit (C-22) [Q2].

Na B2 entra também o código do cenário de carga do scanner ampliado com a busca, em `scripts/load/`, com o seu teste `node:test`, e o texto pronto para o fundador pôr o cenário no `load-test.yml`. O run verde desse cenário no SHA final fica para a publicação, porque depende do fundador (I-01, D-01) [Q2] [Q5].

## Revisão visual reprovada

Se a revisão visual de uma parte reprovar, a parte não fecha e a seguinte não começa [Q4]:

- as correções entram em commits da mesma parte, e um novo run do `captures` volta ao fundador [Q4];
- se o fundador preferir aceitar uma diferença em vez de corrigi-la, ela entra na lista de desvios com a decisão dele [Q4] [Q3];
- uma cor reprovada no contraste é ajustada no arquivo de tema e também vai ao fundador (R-03) [Q4].

## Lista de desvios do fundador

A lista fechada tem 21 itens (eram 20; o nº 21, texto de ajuda "Símbolo ou endereço" no campo "Buscar token" do scanner no lugar de "Nome ou endereço" da prancheta, porque a busca não casa por nome, entrou por decisão do fundador de 2026-12-13 [desc]) e está, com o texto completo de cada um, no `ideation/feasibility/feasibility-assessment.md` ("Lista de desvios do fundador"). Em cada item a tela segue o visual do canvas, e a regra do produto ou o limite da API decide o conteúdo [Q3] [desc].

A lista é fechada: uma diferença nova que a comparação lado a lado ache volta ao fundador como pergunta antes do código, e só entra na lista com a decisão dele (R-05) [Q3]. Os dois desvios que a viabilidade acrescentou, o nº 5 (P&L com os blocos PAPER e REAL, sem soma) e o nº 9 (3 filtros à vista, os outros 6 em "Mais filtros" (Idade máxima, Volume 24h mínimo, Holders mínimo, Risco máximo, Fonte e Ordem; Q2 dos esboços), e Holders, Idade e Risco no detalhe fixo), entram como estão [Q3].

| Parte | Desvios da lista que a comparação da parte confere |
|---|---|
| B1 | nº 1 ("Carteira do bot" só com o REAL ligado), nº 2 (rodapé legal nas telas logadas do web), nº 7 (marca "MemeTrade" no login e no convite), nº 8 (login só com os links, sem a frase) [Q3] |
| B2 | nº 3 (painel "desde o início"), nº 6 (seletor do detalhe sem o 5 min), nº 9 ("Mais filtros" e o detalhe fixo), nº 10 (ordens que a API já tem) [Q3], nº 21 (texto de ajuda "Símbolo ou endereço" na busca; decisão do fundador de 2026-12-13) [desc] |
| B3 | nº 4 (lista "Bots PAPER" com PAPER e REAL, filtro, coluna Modo e coluna "Seleção"), nº 5 (P&L com os dois blocos), nº 7 (marca no convite), nº 11 (sem "Conta criada em"), nº 12 (sem "Decisão"), nº 13 (duas caixas no convite), nº 14 (duas caixas no novo aceite), nº 19 (escolha do modo na etapa 1), nº 20 (estratégia modelo na etapa 1) [Q3] |
| B4 | nenhum desvio próprio [Q3] |
| B5 | nº 15 (páginas legais públicas com abas), nº 16 ("Compensar"), nº 17 (nota fixa junto do h1), nº 18 (rodapé legal no admin) [Q3] |

## Pendências do fundador

| Pendência | Quando é pré-requisito | Origem |
|---|---|---|
| Subir o `timeout-minutes` do job do `captures.yml` de 90 para 180 [Q5] | do fim da B1, porque o primeiro run do `captures` nos dois temas vem dela | I-03, D-02, C-18 |
| Pôr o cenário do scanner, ampliado com a busca, nas opções do `load-test.yml`, a partir do texto pronto da B2, e rodá-lo no SHA final [Q5] | só da publicação | I-01, D-01, C-19, C-20 |
| Explicar a diferença entre os 125 casos registrados no `team.md` (commit `6dab7e7`) e os 110 medidos no `0367a99` [Q5] | a explicação sai na B1, antes de a prática do `team.md` ganhar a referência nova; até lá vale a medida de 110 | I-04, C-06 |

O fundador também revisa as capturas e a comparação lado a lado no fim de cada parte (D-03) e, na mesma `main`, quem retomar o `261211-canvas-charts` confere de novo os alvos de tela e de carga que este intent tocou (R-02, D-04) [Q4] [Q5].

## Validação escopo contra prazo

Nenhuma parte tem data própria; tudo fica pronto antes da publicação na AWS e dos convites, que esperam o fim do intent (Q1 da captura; D-06) [Q1] [desc]. O risco é de volume, não de prazo: 41 pranchetas, de 9 a 11 arquivos de spec e de 25 a 35 arquivos Jest com ajuste (R-04). A ordem em cinco partes, com uma revisão por parte, mantém cada revisão do tamanho de um lote; não há conflito entre escopo e prazo [Q1] [Q4].

A única dependência externa que pode atrasar a publicação, e não o código, é o cenário do scanner no `load-test.yml` (R-01); ela não trava as partes B3 a B5 [Q2] [Q5].

## Sources

- [desc] Initial description: "Deixar os apps apps/web e apps/admin exatamente iguais ao protótipo do canvas da reestilização v2 (docs/design/reestilizacao-v2/canvas/*.dc.html): fontes, textos, links, layouts e a tela de login (painel de apresentação), inclusive os textos que os specs e os testes Jest leem, que mudam junto com os testes. Ponto de partida: a comparação em docs/design/reestilizacao-v2/comparacao-app-canvas-2026-12-13.md. O que o protótipo mostra e o produto não tem (busca de token, Criar bot PAPER com este token, intervalo de 5 min, a frase Ao entrar você aceita os Termos) vira pergunta do plano."
- [scope] Workflow-selected scope: `mvp`.
- [Q1] a [Q5]: `scope-definition-questions.md`, nesta pasta, todas com a opção A e o resumo confirmado ("Looks correct"). As perguntas da captura são citadas como "Qn da captura" (`ideation/intent-capture/intent-capture-questions.md`, todas com A), e as da viabilidade como "Qn da viabilidade" (`ideation/feasibility/feasibility-questions.md`, todas com A) [Q1] [Q5].
- Restrições, riscos, problemas e dependências (C-xx, R-xx, I-xx, D-xx, A-xx): `ideation/feasibility/constraint-register.md` e `raid-log.md`; lista de desvios: `ideation/feasibility/feasibility-assessment.md` [Q3].

## Assumptions & Open Questions

None.
