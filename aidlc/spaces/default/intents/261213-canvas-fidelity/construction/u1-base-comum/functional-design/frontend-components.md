# Componentes de interface — U1 `u1-base-comum`

Base: `functional-spec.md` e `rules.md` desta pasta, `functional-design-questions.md` (Q1 a Q3 com A) [Q1] [Q2] [Q3], `inception/contract-design/contract-summary.md` (C3, C4, C5), `inception/domain-design/components.md` e `inception/refined-mockups/` (`interaction-spec.md`, `design-system-mapping.md`, `accessibility-checklist.md`), conferidos no código de hoje (`components/shell/*` do web, `features/layout/*` do admin, `features/auth/LoginScreen.tsx`) [desc] [scope].

## Sources

- [desc] Initial description: "Deixar os apps apps/web e apps/admin exatamente iguais ao protótipo do canvas da reestilização v2 (docs/design/reestilizacao-v2/canvas/*.dc.html): fontes, textos, links, layouts e a tela de login (painel de apresentação), inclusive os textos que os specs e os testes Jest leem, que mudam junto com os testes. Ponto de partida: a comparação em docs/design/reestilizacao-v2/comparacao-app-canvas-2026-12-13.md. O que o protótipo mostra e o produto não tem (busca de token, Criar bot PAPER com este token, intervalo de 5 min, a frase Ao entrar você aceita os Termos) vira pergunta do plano."
- [scope] Workflow-selected scope: `mvp`.
- [Q1] a [Q3]: as perguntas de `functional-design-questions.md`, nesta pasta.

## Hierarquia

```text
apps/web
  app/layout.tsx (fontes, ThemeScript)
  /entrar → LoginScreen
    SkipLink · LoginHero ("Sobre o MemeTrade") · LoginCard (h1 "Entrar", Carteiras disponíveis, links legais)
  telas com sessão → AppShell(current, titleId, title, titleTag?, focusTitleKey?, titleFocusable?)
    PrimaryNav → NavItem × n (Logo "MemeTrade")
    TopBar → PageHeading(id, testId, tag) · ThemeToggle · Enviar feedback · WalletBadge · Sair
    main[aria-labelledby=titleId] → conteúdo da tela (sem h1)
    SessionSiteFooter (footer)
apps/admin
  rota → AdminShell(title, titleId?, titleTag?, focusTitleKey?) → AdminLayout
    AdminNav → NavItem × n · BrandMark "MemeTrade Admin"
    topo → PageHeading · "Administração" · nota sem acesso a dado · ThemeToggle · carteira · Sair
    KillSwitchBanner · main (sem h1) · SiteFooter
src/components/ui (iguais nos dois apps, paridade)
  PageHeading · NavItem
```

## PageHeading (C3/C4) — BR1.1, BR2.1, BR2.3

| Propriedade | Tipo | Uso |
|---|---|---|
| `id` | `string` | id do h1, apontado pelo `main` |
| `children` | `ReactNode` | texto do h1, vindo do catálogo |
| `tag?` | `ReactNode` | o único selo, desenhado DENTRO do h1, depois do texto (BR2.7) |
| `testId?` | `string` | mantém o `data-testid` de hoje |
| `focusKey?` | `string` | com valor, `tabIndex=-1` e foco ao montar e a cada troca do valor (BR2.11) |
| `focusable?` | `boolean` | só `tabIndex=-1`, sem foco automático (BR2.11) |

Sem estado além do efeito de foco. Classe de título do `@theme` (700, −0,02em). Sem texto próprio, sem `style`. O selo dentro do h1 mantém o que os specs leem hoje: `bot-title` e `wizard-title` com `toContainText('SIMULADO')` e o RealBadge dentro do h1 das telas do REAL. Abaixo de 1280 px, o selo quebra para baixo do texto quando não cabe, ainda dentro do h1.

## Quem desenha cada selo (BR2.7)

O `titleTag` tem três valores: `undefined` (a moldura desenha o selo de modo da conta), `null` (sem selo, pedido explícito da tela) e um elemento (o selo da tela, que substitui o de modo da conta). Cada tela mantém o valor de hoje:

| Tela (estado) | `titleTag` | Selo no h1 | O que os testes leem hoje |
|---|---|---|---|
| `BotList` (`bots`) | `null` | nenhum | `BotScreens.test.tsx`: `bots-title` sem `paperLabel` |
| `BotCreate` (`bot-create`) | `null` | nenhum | sem selo |
| `BotWizard` carregando ou com erro | padrão do `BotsShell` | "MODO PAPER (simulado)" (Badge paper, `botMessages.paperLabel`) | o de hoje |
| `BotWizard` pronto, bot PAPER | `SimulatedBadge` testId `wizard-mode-badge` | "SIMULADO" | `wizard-title` com `toContainText('SIMULADO')` |
| `BotWizard` pronto, bot REAL | `RealBadge` testId `wizard-mode-badge` | "REAL" | o de hoje |
| `BotDetail` carregando ou "não encontrado" | padrão do `BotsShell` | "MODO PAPER (simulado)" | o de hoje |
| `BotDetail` pronto, bot PAPER | `SimulatedBadge` testId `bot-mode-badge` | "SIMULADO" | `bot-title` com `toContainText('SIMULADO')` |
| `BotDetail` pronto, bot REAL | `RealBadge` testId `bot-mode-badge` | "REAL" | `BotDetail.test.tsx`: `bot-title` contém "REAL" |
| `RealArea` e `ActivationScreen` | `RealBadge` (`<titleId>-badge`, `real-activation-badge`) | "REAL" | o de hoje |
| scanner, painel, P&L, conta | `undefined` | o de modo da conta: `app-simulated-badge`, ou `app-mode-tags` com `app-real-badge` | `TopBar.test.tsx`, `AppShell.test.tsx` |
| telas do REAL do admin (`RealSection`) | `RealLabel` | "REAL" | o de hoje |
| demais telas do admin | `undefined` | nenhum (o admin não tem selo de modo da conta) | — |

O `BotsShell` repassa o próprio `tag` como `titleTag`. Ele mantém o padrão de hoje ("MODO PAPER (simulado)") quando a tela não passa nada e repassa o `null` sem trocar. Nunca há dois selos no mesmo topo: um teste do `AppShell` confere um selo só por h1 e o `null` sem selo, e o `BotScreens.test.tsx` continua exigindo que a lista fique sem `paperLabel`.

## NavItem (C3/C4) — BR2.4

| Propriedade | Tipo | Uso |
|---|---|---|
| `href` | `string` | destino |
| `icon` | `LucideIcon` | 20 px, traço 1,8, `aria-hidden` |
| `label` | `ReactNode` | nome acessível do link |
| `current` | `boolean` | `aria-current="page"` |
| `badge?` | `ReactNode` | selo "REAL" do item "Carteira do bot" |

Alvo de pelo menos 44 px; foco visível com o anel do tema.

## AppShell e TopBar (web) — BR2.1 a BR2.9

```ts
type AppShellProps = {
  current: ShellSection;
  titleId: string;
  title: ReactNode;            // obrigatório desde a U1
  titleTag?: ReactNode | null; // undefined: selo da conta; null: sem selo
  focusTitleKey?: string;      // AccountScreen, BotsShell
  titleFocusable?: boolean;    // PnlScreen
  className?: string;
  children: ReactNode;
};
```

- Estado: só o do `Sheet` do menu (aberto ou fechado), como hoje.
- Foco (BR2.11): `AccountScreen` e `BotsShell` passam `focusTitleKey` fixo (foco no h1 ao abrir, como hoje); `PnlScreen` passa `titleFocusable` (o h1 tem `tabIndex=-1` hoje, sem foco automático); `DashboardScreen` continua focando o título do primeiro cartão (h2 no conteúdo); os focos de h2, h3 e títulos de etapa não mudam. O foco volta ao botão de feedback ao fechar o diálogo, como hoje.
- Abaixo de 1280 px: duas linhas, sem `sticky`, cada controle uma vez só (BR2.9).
- Painel: o h1 `dashboard-title` sai do `DashboardHeader` e vai para a moldura. "Atualizado às" continua no conteúdo, no `DashboardHeader`, com o `data-testid="dashboard-updated-at"` de hoje.
- Telas que mudam para passar `title`: `ScannerScreen`, `DashboardScreen`, `PnlScreen`, `AccountScreen`, `BotsShell` (e as telas de bots que o usam), `RealArea` (e as telas do REAL que o usam), `ActivationScreen`. O texto do h1 é o de hoje; o texto do canvas de cada tela muda na Unit da parte.

## AdminShell e AdminLayout (admin) — BR2.10 [Q2]

```ts
type AdminShellProps = {
  title: ReactNode;      // obrigatório desde a U1
  titleId?: string;
  titleTag?: ReactNode;
  focusTitleKey?: string;  // AdminDataRequestDetail: muda quando o pedido carrega
  children: ReactNode;
};
```

- As 15 rotas e os seus títulos estão em BR2.10. As rotas de título fixo passam o título de hoje; o detalhe do pedido (`AdminDataRequestDetail`) e as seis telas do REAL (`RealSection`, com o `RealLabel` no `titleTag` e o id `<testId>-title` de hoje) montam o próprio `AdminShell`, e a rota só entrega a tela. `/pedidos/novo` ganha o id `data-request-new-title`.
- O `AdminLayout` desenha o h1 com `PageHeading`; o componente da tela perde o h1.
- Ficam fora da moldura, com o próprio h1: `AdminSignIn`, `RestrictedAccess` e as páginas legais públicas (BR2.1).

## LoginScreen (web) — BR4.1 a BR4.3, BR2.8

- `LoginHero`: `section` com nome do catálogo (`messages.login`), frases e pílulas da prancheta; a frase não é heading.
- `LoginCard`: h1 "Entrar", lista "Carteiras disponíveis" (`aria-label` do catálogo), "Conectar Phantom" sempre visível, links "Termos de uso" e "Política de privacidade" para as páginas públicas.
- Sem formulário novo: a validação continua a do fluxo de login de hoje.
- Em 360 px: painel compacto em cima, cartão embaixo.

## Textos (C5) — BR3.1, BR5.1 a BR5.3 [Q1]

- Novos no catálogo do web: `login` (painel, pílulas, "Carteiras disponíveis", links), `app` (marca, rótulos do menu se mudarem); `scanner` ("Paginação" sai do código).
- Todo `unknown` de texto de tela dos dois apps vira "desconhecido" (rótulos e frases); valores de código não mudam. É uma ampliação declarada do `unit-of-work.md` e do C5, que citavam só o scanner na U1 (FR5 e US1.3 valem para os dois apps) [Q1]. Textos a mais no web (`lib/i18n/messages.ts`): a frase dos tokens fora "por dado ausente (unknown)", "Dados parciais: … campos unknown", `columns.unknown`, `contributionUnknown` ("unknown (conta como risco máximo)"), a frase "o não realizado total fica unknown até o preço voltar" e o `unknown` da seção do risco; no admin: o `text.unknown` do Estado do sistema.
- `prohibited-terms.test.ts` do web com a lista fechada de catálogos e o guarda; o admin ganha o mesmo teste e as funções de varredura copiadas, com paridade. Lista fechada do admin: `src/lib/i18n/messages.ts`, `src/features/real/messages.ts`, `src/features/legal/messages.ts`; o guarda reprova um `src/**/*messages.ts` fora da lista ou um da lista que não existe (BR5.3).

## Tema (C5) — BR1.1 a BR1.3, BR6.1 a BR6.3

- `theme.css` dos dois apps: as seis variáveis novas nas duas paletas, a escala tipográfica no `@theme`.
- `layout.tsx` dos dois apps: JetBrains Mono 500 por `next/font/local`; os arquivos `jetbrains-mono-latin-500-normal.woff2` entram em `src/app/fonts/` dos dois apps.

## Notas sobre os contratos C3 e C4

As mudanças abaixo são acréscimos aos contratos C3 e C4 (`contract-summary.md`). Pelas regras de dono do próprio contrato, um acréscimo é livre, e a U1 é a dona:
- `focusTitleOnMount` vira `focusTitleKey?: string` no `AppShell` e no `AdminShell`, e o `PageHeading` ganha `focusKey?` (BR2.11). O motivo é o `AdminDataRequestDetail`, que foca o h1 de novo quando o pedido carrega.
- `titleFocusable?: boolean` entra no `AppShell` e `focusable?` no `PageHeading`, para o `PnlScreen` (BR2.11).
- O `tag` do `PageHeading` fica dentro do h1. O `titleTag` aceita `undefined` (selo de modo da conta), `null` (sem selo) ou um elemento (o selo da tela), e o h1 nunca leva dois selos (BR2.7).
- O `contract-summary.md` (C3 e C5) já foi atualizado com essas mudanças.

## Validação de formulário

Nenhum formulário novo nesta Unit. Os formulários de hoje mantêm a validação e os textos de erro.

## Testes e specs que mudam texto (listados no resumo da Unit)

| Arquivo | O que muda |
|---|---|
| `TopBar.test.tsx`, `AppShell.test.tsx` | h1 no topo pelo `title`; um h1 por estado |
| testes das telas que tinham h1 no conteúdo (scanner, painel, P&L, conta, bots, REAL) | buscam o h1 no `header` |
| `AdminFrame.test.tsx`, `layout.test.tsx` do admin e testes das telas do admin | h1 pelo `AdminShell` |
| `LoginScreen.test.tsx` | painel, links legais, sem a frase do aceite, número de paradas do Tab |
| `keyboard.spec.ts` (`u1-walking-skeleton`) | número de paradas medido na U1 |
| `e2e/u1-walking-skeleton/smoke.spec.ts` (linhas 38, 54 e 65: `toContainText('unknown')`) | "desconhecido" |
| `e2e/zz-discovery-paper/discovery-paper.spec.ts` (linha 98: `not.toContainText('unknown')`) | negação de "desconhecido" (BR3.3) |
| `scanner/AssessmentPanel.test.tsx` (linha 83) | "desconhecido" |
| `scanner/token-price-detail.test.tsx` (linhas 79 e 80; linha 68 é negação) | "desconhecido"; a negação passa a negar "desconhecido" (BR3.3) |
| `scanner/cells.test.tsx` (`'? unknown'` e as demais leituras literais) | "? desconhecido" |
| `bots/BotDetail.test.tsx` (linha 351: `'volume: unknown'`) | "volume: desconhecido" |
| `scanner/ScannerScreen.test.tsx`, `bots/LastCycleTokens.test.tsx`, admin `status/SystemStatusPage.test.tsx` | leem `text.unknown` do catálogo e seguem a troca sem mudar o código; o `data-state="unknown"` não muda |
| `badge-variants.test.ts`, `dashboard-state.test.ts`, `PnlModeBlockVariants.test.tsx`, `SignedValue.test.tsx`, `trend-cells.test.tsx`, os dois `theme.test.ts` | usam `unknown` só como valor de código ou nome de variante; não mudam |
| `AccountScreen`, `BotsShell`, `PnlScreen`, `AdminDataRequestDetail` (testes de foco) | o foco continua no h1, agora no topo (BR2.11) |
| `font-guard.test.ts`, `layout.test.tsx` dos dois apps | lista fechada com a Mono 500 e os pesos novos |
| `theme.test.ts`, teste de contraste | as seis variáveis novas |
| `prohibited-terms.test.ts` | lista fechada e guarda; teste novo no admin |

Nenhum `data-testid`, `data-status`, `data-state`, `data-deleted`, `id` procurado, papel ou estrutura muda.

## Plano de testes por componente

| Componente | Testes |
|---|---|
| `PageHeading` | Jest: h1 com id, testid, classe de título, selo dentro do h1, `focusKey` foca ao montar e na troca, `focusable` só com `tabIndex=-1`, sem `style`; paridade web × admin |
| `NavItem` | Jest: ícone `aria-hidden`, nome acessível, `aria-current`, selo, anel de foco visível (BR2.12); paridade |
| `AppShell`/`TopBar` | Jest: um h1 em cada estado, `aria-labelledby`, foco ao abrir, selo do modo nos dois casos, duas linhas abaixo de 1280 px sem controle duplicado; guarda: nenhuma tela com moldura escreve h1 |
| `PrimaryNav` | Jest: ícones e REAL condicional nos dois estados |
| `AdminShell`/`AdminLayout` | Jest: h1 no topo, título dinâmico, guarda do h1 |
| `LoginScreen` | Jest: painel, links, sem a frase, Phantom visível, primeira parada do Tab |
| catálogos | `prohibited-terms.test.ts` nos dois apps com termo plantado; guarda da lista fechada |
| tema e fontes | `theme.test.ts`, contraste nas duas paletas, `font-guard.test.ts` |
| fatia | spec `canvas-fidelity-slice` nos dois temas com uma entrada só (limite de 10 entradas por minuto por IP) e coleta de CSP |

## Assumptions & Open Questions

None.
