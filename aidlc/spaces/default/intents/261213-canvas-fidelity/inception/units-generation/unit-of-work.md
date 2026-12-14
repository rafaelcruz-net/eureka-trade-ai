# Units de trabalho — Fidelidade ao canvas

Respostas Q1 a Q3 com A e resumo confirmado em 2026-12-14 [Q1] [Q2] [Q3].

Base: `units-generation-questions.md` desta pasta, `inception/domain-design/components.md` (17 componentes) e `decisions.md` (ADR-001 a ADR-007), `inception/requirements-analysis/requirements.md`, `inception/user-stories/stories.md` e `ideation/scope-definition/intent-backlog.md` (partes B1 a B5) [desc] [scope].

## Sources

- [desc] Initial description: "Deixar os apps apps/web e apps/admin exatamente iguais ao protótipo do canvas da reestilização v2 (docs/design/reestilizacao-v2/canvas/*.dc.html): fontes, textos, links, layouts e a tela de login (painel de apresentação), inclusive os textos que os specs e os testes Jest leem, que mudam junto com os testes. Ponto de partida: a comparação em docs/design/reestilizacao-v2/comparacao-app-canvas-2026-12-13.md. O que o protótipo mostra e o produto não tem (busca de token, Criar bot PAPER com este token, intervalo de 5 min, a frase Ao entrar você aceita os Termos) vira pergunta do plano."
- [scope] Workflow-selected scope: `mvp`.
- [Q1] a [Q3]: as perguntas de `units-generation-questions.md`, nesta pasta.

## Resumo

São cinco Units, uma por parte do backlog. Cada Unit vai de ponta a ponta: código, textos nos catálogos, testes que mudam junto, captura e comparação lado a lado com as pranchetas da parte [Q1]. Nenhuma Unit implanta nada, e o produto continua um monólito por módulos mais os dois apps web (`team.md`, Deployment) [scope].

| Unit ID | Directory | Parte | Tipo | Complexidade | Implantação |
|---|---|---|---|---|---|
| U1 | `u1-base-comum` | B1 | `ui` | L | embutida nos dois apps web |
| U2 | `u2-scanner-painel` | B2 | `service` | L | embutida na API e no `apps/web` |
| U3 | `u3-resto-paper` | B3 | `ui` | M | embutida no `apps/web` |
| U4 | `u4-real-web` | B4 | `ui` | S | embutida no `apps/web` |
| U5 | `u5-admin` | B5 | `ui` | M | embutida no `apps/admin` |

## Dono de cada componente

Cada um dos 17 componentes de `components.md` tem uma Unit dona [Q1]. Dois componentes recebem textos ou mudanças pequenas de outras Units, sem trocar de dono: o `TextCatalog` (cada Unit acrescenta as seções da própria parte) e a tela do scanner (a U1 só troca "unknown" por "desconhecido"; o layout é da U2).

| Componente | Unit dona | Outras Units que tocam |
|---|---|---|
| `ThemeTokens` | U1 | — |
| `UiKit` | U1 | — |
| `TextCatalog` | U1 | U2, U3, U4, U5 (seções próprias) |
| `ProhibitedTermsScan` | U1 | — |
| `WebShell` | U1 | — |
| `AdminShell` | U1 | — |
| `WebEntryScreen` | U1 | — |
| `SliceSpec` | U1 | — |
| `CapturesSuite` | U1 | U2 (captura do detalhe), U5 (entrada do admin já entra na U1) |
| `ScannerListing` | U2 | — |
| `MarketListing` | U2 | — |
| `WebScannerScreen` | U2 | U1 (só o texto "desconhecido") |
| `WebDashboardScreen` | U2 | — |
| `ScannerLoadScenario` | U2 | — |
| `WebPaperScreens` | U3 | — |
| `WebRealScreens` | U4 | — |
| `AdminScreens` | U5 | — |

**Desvio do agrupamento do ADR-007:** o `components.md` e o ADR-007 põem o `AdminShell` na parte B5. Aqui ele fica na U1, porque o h1 por propriedade, o `NavItem` e o `PageHeading` são a mesma mudança nas duas molduras, e a fatia captura o admin nos dois temas desde a B1 (Q5 das práticas). A U5 fica com as telas e a entrada do admin, que montam essa moldura [Q1].

Os tipos vêm da Q3: a U2 é `service` porque muda a rota da lista do scanner, o contrato e a consulta e leva o cenário de carga; as outras só mudam os apps web, os testes e as capturas [Q3].

## U1 — `u1-base-comum` (a fatia)

**O que entrega** [Q1] [desc]: a base comum nos dois apps no visual do canvas e a fatia fina de ponta a ponta do intent.

**Componentes:** `ThemeTokens` (as seis variáveis novas, a tipografia no `@theme`, a JetBrains Mono 500), `UiKit` (com `PageHeading` e `NavItem`, iguais nos dois apps e com paridade), `TextCatalog`, `ProhibitedTermsScan` (lista fechada de catálogos nos dois apps e o teste de guarda), `WebShell` (h1 por propriedade, ícones no menu, segunda linha do topo abaixo de 1280 px), `AdminShell` (só a moldura, com o h1 por propriedade; cada tela do admin passa a montar a própria moldura com o título de hoje), `WebEntryScreen`, "desconhecido" no texto do scanner, `SliceSpec` e `CapturesSuite` com o admin nos dois temas e a entrada do admin.

**Fronteira:** não muda a API nem o banco. Os layouts das telas além da entrada, do scanner (só o texto) e da moldura ficam para as Units seguintes.

**Notas e restrições:**
- O spec da fatia é só de leitura (sem `zz-`), e o responsável o acrescenta ao `verify.sh`; antes do fim da Unit, o responsável sobe o `timeout-minutes` do `captures.yml` para 180 (`team.md`, pendências da CI).
- A referência de casos do `verify.sh` é 110 casos no commit `0367a99`; a causa da diferença para os 125 é apurada nesta Unit e vai ao responsável.
- O tempo do primeiro run do `captures` nos dois temas é registrado no resumo da Unit.
- Testes de paridade, contraste e `font-guard.test.ts` mudam junto com o tema e as fontes.

## U2 — `u2-scanner-painel`

**O que entrega** [Q1] [desc]: a busca de token, o botão "Criar bot PAPER com este token", o scanner e o painel no layout do canvas.

**Componentes:** `ScannerListing` (parser do termo, `ScannerQuery` com `Optional<TokenSearch>` e construtor secundário, `filtersDigest` com `|search=`), `MarketListing` (`TokenSearch` na interface pública, `starts_with(lower(symbol), lower(:prefix))` ou `mint = :mint`), entrada no `openapi-guest.yaml` e tipos do web gerados de novo, `WebScannerScreen` (busca, "Mais filtros", 7 colunas, detalhe fixo, botão), `WebDashboardScreen`, a captura do detalhe do token e `ScannerLoadScenario` com o seu `node:test` e o texto pronto do `load-test.yml`.

**Fronteira:** nenhuma tabela, migração ou índice; o worker, o TxSigner e o banco não mudam. O botão é só um link para o assistente que já existe.

**Notas e restrições:**
- Testes por risco da busca (`team.md`, Testing Posture): lista fechada de parâmetros e contrato, começo do símbolo e mint exato, 400 em `ProblemDetail`, termo no cursor, isolamento entre contas e `unknown` que nunca vira achado.
- Antes do push, rodam os testes de lista fechada que o parâmetro alcança (`U7ContractsTest`, `RouteRegistryTest`).
- O run verde do cenário de carga no SHA final fica para a publicação, com o responsável.

## U3 — `u3-resto-paper`

**O que entrega** [Q1]: as outras telas do PAPER no layout do canvas.

**Componentes:** `WebPaperScreens`: lista de bots com a coluna "Seleção", assistente nas cinco etapas do canvas, detalhe do bot, P&L com o h1 "P&L PAPER" e os blocos PAPER e REAL com h2 e selo próprios, sem soma, conta, convite, novo aceite e termos e privacidade do web com "Nesta página".

**Fronteira:** só o `apps/web`, sem rota nova; os textos que os specs leem mudam junto com os specs.

## U4 — `u4-real-web`

**O que entrega** [Q1]: as 5 telas do REAL do web no layout do canvas.

**Componentes:** `WebRealScreens`: visão geral, ativação, depósito e saque, modo e ordens.

**Fronteira:** os textos continuam os do catálogo `features/real/messages.ts`; o REAL continua desligado por padrão; os valores continuam formatados só por `features/real/money.ts`; nenhuma mudança no servidor nem no TxSigner.

## U5 — `u5-admin`

**O que entrega** [Q1]: as telas do `apps/admin` no layout das pranchetas `Admin*`.

**Componentes:** `AdminScreens`: entrada com "Conectar Phantom" e "Conectar Solflare", Estado, Feedback, Pedidos, Pedido, Tokens bloqueados, Kill switch REAL, Divergências, as abas do REAL como links e os termos públicos com "MemeTrade Admin".

**Fronteira:** só o `apps/admin`; o elemento `data-state="known|unknown"` do `SystemStatusPage` continua próprio, sem Radix.

## Assumptions & Open Questions

None.
