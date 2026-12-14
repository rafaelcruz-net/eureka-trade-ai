# Instruções dos testes de unidade — U1 `u1-base-comum`

Base: `code-generation-plan.md` desta pasta (Testing Contract, estratégia `standard`), `nfr-design/performance-design.md` e `security-design.md`, `functional-design/frontend-components.md` e `team.md` (Testing Posture) [desc] [scope].

## Sources

- [desc] Initial description: "Deixar os apps apps/web e apps/admin exatamente iguais ao protótipo do canvas da reestilização v2 (docs/design/reestilizacao-v2/canvas/*.dc.html): fontes, textos, links, layouts e a tela de login (painel de apresentação), inclusive os textos que os specs e os testes Jest leem, que mudam junto com os testes. Ponto de partida: a comparação em docs/design/reestilizacao-v2/comparacao-app-canvas-2026-12-13.md. O que o protótipo mostra e o produto não tem (busca de token, Criar bot PAPER com este token, intervalo de 5 min, a frase Ao entrar você aceita os Termos) vira pergunta do plano."
- [scope] Workflow-selected scope: `mvp`.

## Ferramentas

- Jest com Testing Library nos dois apps, com a configuração de hoje (`jest.config` e `jest.setup.ts` de cada app, que já simulam `next/font/local`). Nenhuma configuração muda: sem exclusão nova em `collectCoverageFrom` e com `coverageThreshold.global.lines = 80`.
- Playwright só na CI, no `verify.sh` (jobs `smoke` e `e2e`). O `verify.sh` e os specs de ponta a ponta nunca rodam na máquina local (`project.md`, 2026-12-12). A suíte de capturas roda só no workflow `captures`.

## Comandos desta Unit (só os arquivos da U1)

Comando que precisa rodar antes do primeiro teste novo (passo 1 do plano), com os testes de hoje que a U1 alcança:

```bash
pnpm --dir apps/web exec jest src/components/shell/AppShell.test.tsx src/components/shell/TopBar.test.tsx src/app/font-guard.test.ts src/app/layout.test.tsx src/lib/theme/theme.test.ts src/content/prohibited-terms.test.ts src/middleware.test.ts src/features/auth/LoginScreen.test.tsx
pnpm --dir apps/admin exec jest src/features/layout/AdminFrame.test.tsx src/features/layout/layout.test.tsx src/app/font-guard.test.ts src/app/layout.test.tsx src/lib/theme/theme.test.ts src/lib/theme/parity.test.ts src/middleware.test.ts src/app/routes.test.tsx
```

Os testes da Unit, depois de criados, no `apps/web`:

```bash
pnpm --dir apps/web exec jest src/components/ui/page-heading.test.tsx src/components/ui/nav-item.test.tsx src/components/shell/AppShell.test.tsx src/components/shell/TopBar.test.tsx src/components/shell/SiteFooter.test.tsx src/components/shell/h1-guard.test.ts src/app/font-guard.test.ts src/app/layout.test.tsx src/lib/theme/theme.test.ts src/lib/i18n/prohibited-terms-scan.test.ts src/content/prohibited-terms.test.ts src/middleware.test.ts src/features/auth/LoginScreen.test.tsx src/features/bots/BotScreens.test.tsx src/features/bots/BotDetail.test.tsx src/features/bots/BotWizard.test.tsx src/features/account/AccountScreen.test.tsx src/features/pnl/PnlScreen.test.tsx src/features/dashboard/DashboardScreen.test.tsx src/features/real/screens/ActivationScreen.test.tsx src/features/real/screens/OverviewScreen.test.tsx src/features/scanner/AssessmentPanel.test.tsx src/features/scanner/token-price-detail.test.tsx src/features/scanner/cells.test.tsx src/features/scanner/ScannerScreen.test.tsx src/features/bots/LastCycleTokens.test.tsx
```

No `apps/admin`:

```bash
pnpm --dir apps/admin exec jest src/components/ui/page-heading.test.tsx src/components/ui/nav-item.test.tsx src/features/layout/AdminFrame.test.tsx src/features/layout/layout.test.tsx src/features/layout/h1-guard.test.ts src/app/font-guard.test.ts src/app/layout.test.tsx src/lib/theme/theme.test.ts src/lib/theme/parity.test.ts src/lib/i18n/prohibited-terms-scan.test.ts src/lib/i18n/prohibited-terms.test.ts src/middleware.test.ts src/app/routes.test.tsx src/features/status/SystemStatusPage.test.tsx
```

O piso de 80% é conferido com a suíte inteira de cada app, que é o comando da CI. Ele também roda localmente antes do push (passo 24):

```bash
pnpm --dir apps/web exec jest --coverage
pnpm --dir apps/admin exec jest --coverage
```

## Cobertura esperada

- 80% de linhas em cada app, sem exclusão nova. `page-heading.tsx`, `nav-item.tsx` e `prohibited-terms-scan.ts` contam na cobertura.
- Cada componente novo ou mudado tem de 5 a 8 testes (estratégia `standard`).

## Testes por componente

| Componente | Arquivo de teste | Testes |
|---|---|---|
| `PageHeading` (os dois apps) | `components/ui/page-heading.test.tsx` | 7: id e testid; classe de título; tag dentro do h1; sem tag; `focusKey` ao montar e na troca; `focusable`; nenhum `[style]` |
| `NavItem` (os dois apps) | `components/ui/nav-item.test.tsx` | 6: ícone `aria-hidden`; nome acessível; `aria-current`; selo; `href`; nenhum `[style]` |
| `AppShell` | `components/shell/AppShell.test.tsx` | 8: um h1 por estado; `aria-labelledby`; selo da conta com `undefined`; sem selo com `null`; selo da tela; nunca dois selos; `focusTitleKey`; `titleFocusable` |
| `TopBar` e `PrimaryNav` | `components/shell/TopBar.test.tsx` | 6: duas linhas abaixo de 1280 px; sem `sticky`; sem controle duplicado; ícones `aria-hidden`; REAL condicional nos dois estados; marca "MemeTrade" |
| Rodapé | `components/shell/SiteFooter.test.tsx` | ajuste: dentro do `footer` |
| Guarda do h1 (web) | `components/shell/h1-guard.test.ts` | 5: nenhuma tela com `AppShell` escreve `<h1`; a lista de telas fora da moldura; um arquivo plantado reprova; as telas do REAL; o `BotsShell` |
| `AdminShell`/`AdminLayout`/`AdminNav` | `features/layout/AdminFrame.test.tsx`, `layout.test.tsx` | 7: h1 no topo; título dinâmico do pedido; `RealLabel` dentro do h1; foco do pedido; duas linhas; `NavItem` com `aria-current`; nenhum `[style]` no `AdminLayout` |
| Guarda do h1 (admin) | `features/layout/h1-guard.test.ts` | 5: nenhuma tela com `AdminShell` escreve `<h1`; telas fora da moldura; arquivo plantado; `RealSection`; detalhe do pedido |
| Rotas do admin | `app/routes.test.tsx` | ajuste: título de cada uma das 15 rotas |
| Tema (os dois apps) | `lib/theme/theme.test.ts` | 5 novos: as seis variáveis nas duas paletas; paridade dos nomes; escala tipográfica; contraste dos pares novos; anel grafite do admin |
| Fontes (os dois apps) | `app/font-guard.test.ts`, `app/layout.test.tsx` | 6 novos: lista fechada com o 500; soma de bytes ≤ 107 520; cada `.woff2` no `OFL.txt`; linha do 500 pela regex com tamanho e SHA-256; paridade de bytes; pesos 400, 500 e 600 |
| Entrada | `features/auth/LoginScreen.test.tsx` | 7: painel e nome da `section`; único h1; `href` dos links; sem a frase do aceite; Phantom visível; primeira parada; número de paradas |
| Módulo puro da varredura (os dois apps) | `lib/i18n/prohibited-terms-scan.test.ts` | 5: `normalize`; `catalogTexts` com função; `findProhibited` com e sem achado; acento e caixa |
| Varredura do web | `content/prohibited-terms.test.ts` | lista fechada; guarda dos `*messages.ts`; termo plantado |
| Varredura do admin | `lib/i18n/prohibited-terms.test.ts` (novo) | 5: lê o JSON do web pelo caminho; lista fechada; guarda; termo plantado; nenhum achado nos catálogos |
| CSP (os dois apps) | `middleware.test.ts` | 1 novo em cada: a CSP inteira contra a string de hoje |
| Telas migradas | os testes de `BotScreens`, `BotDetail`, `BotWizard`, `AccountScreen`, `PnlScreen`, `DashboardScreen`, `ActivationScreen` e telas do REAL | ajustes: o h1 no `header`, o selo e o foco de hoje |
| Texto "desconhecido" | `AssessmentPanel`, `token-price-detail` (com a negação), `cells`, `BotDetail` (`'volume: desconhecido'`) | ajustes de texto; `ScannerScreen`, `LastCycleTokens` e `SystemStatusPage` seguem o catálogo |

## Simulações e dados de teste

- Fontes: o `jest.setup.ts` de cada app já simula `next/font/local`. O `font-guard.test.ts` lê os arquivos reais de `src/app/fonts/` e calcula o SHA-256 com `node:crypto`, sem rede.
- Varredura do admin: lê o JSON do web com `fs`, por um caminho resolvido a partir de `__dirname`. O termo plantado vai num catálogo em memória, nunca num arquivo do repositório.
- Moldura: sessão e REAL simulados com os provedores de teste de hoje (`test-support.tsx` no web, `AdminSessionProvider` simulado no admin). Larguras abaixo de 1280 px são conferidas pelas classes, sem layout real no jsdom.
- Fixtures sem carteira, mint ou dado pessoal real; relógio injetável onde houver horário.

## Ponta a ponta (só na CI)

- O spec novo `apps/web/e2e/canvas-fidelity-slice/slice.spec.ts` e os ajustes em `u1-walking-skeleton/smoke.spec.ts`, `u1-walking-skeleton/keyboard.spec.ts` e `zz-discovery-paper/discovery-paper.spec.ts` rodam só no `verify.sh` da CI.
- A contagem de casos usa `pnpm --dir apps/web exec playwright test --list` sobre as pastas do `verify.sh`, que só lista e não roda nenhum spec.

## Assumptions & Open Questions

None.
