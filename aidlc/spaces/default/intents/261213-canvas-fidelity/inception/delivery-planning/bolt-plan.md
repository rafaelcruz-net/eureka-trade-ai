# Plano de Bolts — Fidelidade ao canvas

Um Bolt é uma passada de construção sobre uma parte do trabalho que termina em algo que roda. Respostas Q1 a Q3 com A, por pedido do fundador de 2026-12-14 [Q1] [Q2] [Q3].

Base: `delivery-planning-questions.md` desta pasta, `inception/requirements-analysis/requirements.md` (FR1 a FR23, NFR1 a NFR15), `inception/domain-design/components.md` (17 componentes), `inception/units-generation/unit-of-work.md`, `unit-of-work-dependency.md` e `unit-of-work-story-map.md`, `inception/contract-design/contract-summary.md`, `inception/user-stories/stories.md`, `inception/refined-mockups/mockups.md` e `inception/practices-discovery/team-practices.md` [desc] [scope].

## Sources

- [desc] Initial description: "Deixar os apps apps/web e apps/admin exatamente iguais ao protótipo do canvas da reestilização v2 (docs/design/reestilizacao-v2/canvas/*.dc.html): fontes, textos, links, layouts e a tela de login (painel de apresentação), inclusive os textos que os specs e os testes Jest leem, que mudam junto com os testes. Ponto de partida: a comparação em docs/design/reestilizacao-v2/comparacao-app-canvas-2026-12-13.md. O que o protótipo mostra e o produto não tem (busca de token, Criar bot PAPER com este token, intervalo de 5 min, a frase Ao entrar você aceita os Termos) vira pergunta do plano."
- [scope] Workflow-selected scope: `mvp`.
- [Q1] a [Q3]: as perguntas de `delivery-planning-questions.md`, nesta pasta.

## Como a construção roda

- Um Bolt por Unit, em série: B1 → B2 → B3 → B4 → B5 [Q1]. A ordem respeita o grafo (U2 a U5 dependem só da U1) e acrescenta a regra de revisão visual do escopo: um Bolt só começa quando o anterior fecha com a revisão aprovada.
- Commits direto em `main`, sem branch nem worktree por Bolt (`team.md`, Way of Working).
- Construção uma Unit de cada vez, em série, com ponto de controle no fim de cada uma (`aidlc-state.md`: checkpoints `enabled`, iteração `unit-major`, execução `serial`). A prova de cada ponto de controle é o run verde do `ci` do commit (jobs `smoke` e `e2e`), com a árvore limpa fora dos registros do AI-DLC e o commit no remoto (`team.md`, Walking Skeleton).
- Critério de pronto comum a todos os Bolts (US1.6): a comparação lado a lado das pranchetas da parte, o run do `captures` nos dois temas aprovado pelo fundador, a contagem dos casos do `verify.sh` contra a referência do commit de partida (110 casos no `0367a99`) e a lista dos ajustes de teste no resumo da Unit; piso de 80% nos dois apps e no backend.

## B1 — U1 `u1-base-comum` (fatia fina de ponta a ponta)

**Fatia fina (walking skeleton):** sim. É a versão mínima que atravessa o caminho inteiro para provar que as peças se ligam.

**O que prova da arquitetura:** navegador → entrada com o painel "Sobre o MemeTrade" e os links legais → moldura do web com o h1 no topo pela propriedade `title` e o selo do modo → scanner com "desconhecido" → API → banco, com o adaptador simulado, nos dois temas, sob a CSP estrita.

**Pronto quando:**
- tema com as seis variáveis novas e a tipografia do canvas (h1 700, texto-base 15 px, JetBrains Mono 500) nos dois apps, com contraste e paridade verdes;
- `PageHeading` e `NavItem` iguais nos dois apps, com paridade;
- todas as telas com sessão dos dois apps entregam o h1 por `title` (contrato C3/C4), com o teste de um h1 por tela;
- varredura de termos proibidos nos dois apps com a lista fechada de catálogos e o teste de guarda;
- entrada no layout de `Entrar` e "desconhecido" no scanner;
- spec novo da fatia verde no `ci`, com a linha no `verify.sh` acrescentada pelo fundador;
- run do `captures` nos dois temas, com o admin, e o tempo medido no resumo da Unit;
- causa da diferença 110 × 125 casos levada ao fundador.

**O que vamos aprender:** se a moldura com o h1 por propriedade aguenta todas as telas sem quebrar os specs, e se o run do `captures` nos dois temas cabe nos 180 minutos.

**Demo:** entrar pelo painel novo, ver o h1 no topo com o selo e a marca "MemeTrade", trocar o tema e ver "desconhecido" no scanner; comparação lado a lado de `Estilo`, `WebNav`, `WebTop` e `Entrar`.

**Ações do fundador:** `timeout-minutes: 180` no `captures.yml` e a linha do spec da fatia no `verify.sh` [Q2].

## B2 — U2 `u2-scanner-painel`

**Pronto quando:**
- busca no servidor pelo contrato C1/C2 (primeiro item do Bolt [Q3]), com os testes por risco da busca, os testes de lista fechada (`U7ContractsTest`, `RouteRegistryTest`) e os tipos do web gerados de novo;
- scanner com a busca, "Mais filtros", as 7 colunas e o detalhe fixo com o botão "Criar bot PAPER com este token" (C6);
- painel no layout de `Main` e `PainelEscuro`;
- captura nova do detalhe do token;
- cenário de carga do scanner com a busca e o seu `node:test` verde na CI, e o texto pronto do `load-test.yml` entregue ao fundador.

**O que vamos aprender:** se a busca sem índice cabe na meta do NFR5 com os tokens do beta.

**Demo:** buscar `bo` e um mint inteiro, abrir o detalhe e criar um bot PAPER com o token; comparação de `Scanner`, `ScannerEscuro`, `Main` e `PainelEscuro`.

## B3 — U3 `u3-resto-paper`

**Pronto quando:** lista de bots, assistente nas cinco etapas, detalhe do bot, P&L com os blocos PAPER e REAL separados, conta, convite, novo aceite e termos do web nas pranchetas `Web*`, com a entrada `/bots/new?chain=&mint=` mantida (C6).

**O que vamos aprender:** se o caminho inteiro do convidado (entrar, achar um token, criar o bot, acompanhar) fica igual ao canvas.

**Demo:** o caminho do convidado de ponta a ponta nos dois temas.

## B4 — U4 `u4-real-web`

**Pronto quando:** as 5 telas do REAL do web nas pranchetas `WebReal*`, com o REAL desligado por padrão e os valores só por `money.ts`.

**O que vamos aprender:** se as telas do REAL ficam iguais ao canvas sem tocar em nenhuma regra do REAL.

**Demo:** as 5 telas nos dois temas, com o selo "REAL".

## B5 — U5 `u5-admin`

**Pronto quando:** entrada e telas do admin nas pranchetas `Admin*`, termos públicos com "MemeTrade Admin" e o `data-state` do Estado sem Radix.

**O que vamos aprender:** se a ferramenta do fundador fica igual ao canvas nos dois temas.

**Demo:** as telas do admin nos dois temas; comparação de `AdminNav`, `AdminTop` e `AdminRealTabs`.

## Assumptions & Open Questions

None.
