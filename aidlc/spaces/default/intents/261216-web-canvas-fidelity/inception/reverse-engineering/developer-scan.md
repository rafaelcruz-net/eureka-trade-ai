# Varredura de código do desenvolvedor — `apps/web` (intent `261216-web-canvas-fidelity`)

Varredura focada no `apps/web/`, profundidade Standard, commit `6d0ecfce5eb4cc8148aed1ad6dfe6498a20ae377`, feita só por
leitura de arquivos: nenhum teste, build ou programa do projeto foi executado. O foco foi o que desenha o visual das
telas (regras de base, tema, fontes, kit, moldura, classes compartilhadas) e os testes que travam esse visual, inclusive
a paridade com o `apps/admin` (lido só para descrever a paridade). Os valores do canvas citados abaixo vêm do mapa de
telas do intent (`ideation/rough-mockups/wireframes.md`); as pranchetas `.dc.html` ficam em `docs/` e não foram abertas.

## Developer Code Scan Results

### Scan Coverage
- **Analyzed deeply**:
  - `apps/web/package.json`
  - `apps/web/next.config.ts`
  - `apps/web/postcss.config.mjs`
  - `apps/web/jest.config.ts`
  - `apps/web/jest.setup.ts`
  - `apps/web/.prettierrc.json`
  - `apps/web/Dockerfile`
  - `apps/web/playwright.config.ts`
  - `apps/web/src/middleware.ts`
  - `apps/web/src/app/globals.css`
  - `apps/web/src/app/theme.css`
  - `apps/web/src/app/layout.tsx`
  - `apps/web/src/app/fonts/`
  - `apps/web/src/app/theme.test.ts`
  - `apps/web/src/app/font-guard.test.ts`
  - `apps/web/src/app/styles-guard.test.ts`
  - `apps/web/src/components/ui/` (as fontes do kit por inteiro; os testes pelas asserções de classe)
  - `apps/web/src/components/screen-classes.ts`
  - `apps/web/src/components/shell/AppShell.tsx`
  - `apps/web/src/components/shell/TopBar.tsx`
  - `apps/web/src/components/shell/PrimaryNav.tsx`
  - `apps/web/src/components/shell/Logo.tsx`
  - `apps/web/src/components/shell/WalletBadge.tsx`
  - `apps/web/src/components/shell/ThemeToggle.tsx`
  - `apps/web/src/components/shell/SiteFooter.tsx`
  - `apps/web/src/features/auth/LoginScreen.tsx`
  - `apps/web/src/features/dashboard/DashboardScreen.tsx`
  - `apps/web/src/features/dashboard/DashboardHeader.tsx`
  - `apps/web/src/features/dashboard/layout.ts`
  - `apps/web/src/features/bots/BotsShell.tsx`
  - `apps/web/src/features/real/components/real-classes.ts`
  - `apps/web/src/features/real/components/RealArea.tsx`
  - `apps/web/e2e-captures/` (README, configuração, `run-captures.sh` e a estrutura do `captures.spec.ts`)
- **Skimmed only**:
  - `apps/web/src/features/` (as demais telas, por busca de classes, `<Link>`, `buttonVariants`, `pageTitleClasses`,
    `noticeClasses`, larguras e cabeçalhos; `BotsCard.tsx`, `ScannerScreen.tsx` e `ScannerTable.tsx` em parte)
  - `apps/web/src/components/shell/` (os testes, `NoticesRegion.tsx`, `session-account.ts`, `h1-guard.test.ts`)
  - `apps/web/src/components/` (`TableScroll.tsx`, `DesktopOnlyNotice.tsx`, `charts/`)
  - `apps/web/src/lib/` (`theme/`, `i18n/`, `api/` por nome e cabeçalho)
  - `apps/web/src/app/` (as rotas finas, `layout.test.tsx`, `streaming-guard.test.ts`, `durations.test.ts`)
  - `apps/web/src/content/`
  - `apps/web/e2e/` (por contagem de specs e de asserções de texto e de estilo calculado)
  - `apps/web/eslint.config.mjs` (blocos e regras por busca)
  - `apps/web/scripts/` (cabeçalhos de `check-api-types.mjs` e `guest-bundle-test.mjs`)
  - `apps/admin/src/app/globals.css`, `apps/admin/src/app/theme.css`, `apps/admin/src/app/fonts/`,
    `apps/admin/src/components/ui/` e `apps/admin/src/lib/theme/parity.test.ts`, só para descrever a paridade (fora
    da área analisada)
  - `scripts/verify.sh` (a lista de pastas de specs; fora do `apps/web`)
- **Left out**:
  - `apps/web/node_modules/`
  - `apps/web/.next/`
  - `apps/web/.swc/`
  - `apps/web/coverage/`
  - `apps/web/playwright-report/`
  - `apps/web/test-results/`
  - `apps/web/tsconfig.tsbuildinfo`
  - `apps/web/src/lib/api/schema.d.ts` (gerado do OpenAPI)
  - `apps/web/aidlc/` (pasta de trabalho do AI-DLC, não versionada)

### Packages Found
- `memetrade-web` — app Next.js (App Router, saída `standalone`) — TypeScript/React — app do convidado: entrada por
  carteira, convite, painel, scanner, bots PAPER, P&L PAPER, conta e pedidos LGPD, documentos legais, novo aceite e a
  área REAL (carteira do bot, ativação, modo, ordens, depósito e saque).

### Build System
- **Type**: pnpm 10.18.3 (`packageManager`), Node `>=24 <25`; Next.js `next build` com saída `standalone`; PostCSS com
  `@tailwindcss/postcss` (sem `tailwind.config.js`).
- **Config Files**: `package.json`, `pnpm-lock.yaml`, `next.config.ts`, `postcss.config.mjs`, `tsconfig.json`,
  `eslint.config.mjs`, `.prettierrc.json`, `.prettierignore`, `jest.config.ts`, `jest.setup.ts`,
  `playwright.config.ts`, `e2e-captures/playwright.config.ts`, `Dockerfile`, `.dockerignore`.
- **Build Dependencies**: `src/app/layout.tsx` → `globals.css` → `tailwindcss` + `theme.css`; `layout.tsx` →
  `next/font/local` → `src/app/fonts/*.woff2`; `src/lib/api/schema.d.ts` ← `../api/openapi/openapi-guest.yaml`
  (`gen:api`, conferido por `check:api`); a imagem Docker copia `.next/standalone` e `.next/static`.

### APIs Discovered
- Rota própria do Next.js — `src/app/api/health/route.ts` — 1 (`GET /api/health`, saúde da imagem).
- Cliente HTTP da API guest — `src/lib/api/guest-api.ts` e `src/features/real/api.ts` — sem mudança neste intent
  (os tipos vêm do `schema.d.ts` gerado). A API não muda (C-01).
- 20 páginas no App Router: `/`, `/entrar`, `/convite`, `/convite/[codigo]`, `/novo-aceite`, `/termos`, `/privacidade`,
  `/scanner`, `/bots`, `/bots/new`, `/bots/new/[botId]`, `/bots/[botId]`, `/pnl`, `/conta`, `/real`,
  `/real/carteira` (redireciona), `/real/ativacao`, `/real/deposito-saque`, `/real/modo`, `/real/ordens`; sem
  `not-found.tsx` próprio.

### Frameworks & Libraries
- `next` — 15.5.28 — framework do app (App Router, `next/font/local`, middleware)
- `react` / `react-dom` — 19.2.9 — interface
- `tailwindcss` / `@tailwindcss/postcss` — 4.3.5 — estilo (configuração no CSS, `@theme`)
- `@radix-ui/react-alert-dialog` 1.2.1, `react-dialog` 1.3.1, `react-label` 2.1.17, `react-separator` 1.2.0,
  `react-slot` 1.5.0 — primitivos do kit
- `class-variance-authority` 0.7.1, `clsx` 2.1.1, `tailwind-merge` 3.7.2 — variantes e `cn()`
- `lucide-react` 1.84.0 — ícones
- `get-nonce` 1.0.1 — nonce do `<style>` da trava de rolagem do Radix
- `@wallet-standard/*` e `@solana/wallet-standard-features` — descoberta das carteiras na entrada
- Teste: `jest` 30.2.0, `jest-environment-jsdom`, `@testing-library/react` 16.3.0, `@testing-library/jest-dom`
  6.10.0, `@testing-library/user-event` 14.6.1, `@playwright/test` 1.56.1
- Qualidade: `eslint` 9.39.5 com `eslint-config-next` 15.5.28, `prettier` 3.6.2, `typescript` 5.9.3,
  `openapi-typescript` 7.9.1

### Test Coverage
- **Test Directories**: `src/**` (150 arquivos `*.test.ts(x)`, 30.315 linhas, ao lado do código), `e2e/` (34
  arquivos `*.spec.ts` em 32 pastas, 113 chamadas `test(`), `e2e-captures/` (suíte de capturas, fora do
  `verify.sh`).
- **Test Frameworks**: Jest + Testing Library (jsdom), Playwright (Chromium 1440x900 nos specs; Chromium, Firefox e
  WebKit em 1280x900 e 360x800 nas capturas).
- **Coverage Config**: presente — `coverageThreshold.global.lines = 80`, `collectCoverageFrom: src/**/*.{ts,tsx}` menos
  `schema.d.ts`, `*.config.*`, `app/layout.tsx` e `*.d.ts`.

### Code Quality Indicators
- **Linting**: ESLint em `eslint.config.mjs` (regras por pasta: `react/forbid-dom-props` e
  `react/forbid-component-props` proíbem `style` em todo `src/**`; `react/no-danger` com a exceção só do
  `ThemeScript.tsx`; proibições de ponto flutuante e de `EventSource` no painel, no P&L e no REAL; bibliotecas de
  transação proibidas no REAL); Prettier (`singleQuote`, `printWidth: 100`, `endOfLine: lf`); `tsc --noEmit`.
- **CI/CD**: `.github/workflows/ci.yml` (jobs `frontend`, `contract`, `smoke` e `e2e` alcançam o app),
  `security.yml`, `captures.yml` (manual), `load-test.yml` (manual); só o fundador muda os workflows.
- **Documentation**: comentário de cabeçalho em todo componente, com o intent, a Unit e as regras (BR, NFR, contrato)
  que o motivaram; `e2e-captures/README.md` em português; sem README próprio do app.

### Technical Debt Signals
- `src/app/globals.css`: a camada `base` ainda dá visual a elementos sem classe — todo `a` fica `text-primary` e
  sublinhado; `p`, `dl`, `ul`, `ol` e `table` ganham `my-4`; `ul`/`ol` ganham `pl-10` e marcadores; `dd` ganha `ml-10`;
  `strong`, `b` e `th` ficam 700; `fieldset` ganha borda e `fieldset label` ganha `ml-2`; `h2` 18/600 e `h3` 16/600.
  O admin só tem `html`, `body`, `h1` e `:focus-visible`. É a causa 3 da declaração do intent.
- Links com aparência de botão sublinhados: `buttonVariants()` não tem `no-underline`, e a regra base `a` sublinha todo
  `<Link className={buttonVariants(...)}>`; 114 chamadas de `buttonVariants(` em 45 arquivos de features (por exemplo
  `bots-create`, `bots-open-<id>`, `real-overview-deposit-link`, `real-overview-orders-link`,
  `real-overview-mode-link`). Só `nav-item.tsx`, `features/bots/Dialog.tsx` e `features/legal/LegalPage.tsx` têm
  `no-underline`.
- Cor de link: `--link` (`#3047d9` / `#a9b8ff`) existe no tema, mas só `LoginScreen.tsx` (2 links) e `BotRow.tsx` (1)
  usam `text-link`; o resto dos links, o rodapé (`SiteFooter`) e a variante `link` do `Button` usam `text-primary`.
- Peso 500 sem arquivo: há 29 usos de `font-medium` (500) no código de produção (`Label`, `legendClasses`,
  `pillRadioClasses`, `segmentRadioClasses`, cabeçalhos de `plainTableClasses`, `[&>dt]` de `definitionListClasses`),
  mas a Plus Jakarta Sans só tem 400, 600 e 700; o navegador cai no 400.
- Títulos: `pageTitleClasses` (h1 fora da moldura: convite, novo aceite, documentos legais) é 24/600 com
  `font-semibold`, que ganha da regra base de 700; `sectionTitleClasses` e `CardTitle` são 18/600 (49 + 4 usos), contra
  17/700 do canvas.
- Kit: `Button` é 600 em todas as variantes (canvas: principal 700); `Card` tem `p-5 md:p-6`, `gap-4` e `shadow-none`
  (canvas: 24 px, 28 px nos formulários, sombra só na entrada e nos diálogos); `Input` e `fieldClasses` usam `text-sm`
  (14 px; canvas 15 px); `Label` é 14/500 (canvas 13/600); `TableHead` é 12/600 sem maiúsculas (canvas: maiúsculas com
  0,04em, menos no scanner); `Alert` e `noticeClasses` (94 usos) têm a faixa lateral `border-l-4` e raio de 20 px
  (canvas: avisos com 14 px).
- Sombras: o tema não declara sombra nenhuma; `dialog.tsx` e `sheet.tsx` usam o `shadow-lg` padrão do Tailwind, e o
  cartão da entrada fica sem sombra (`shadow-none` do `Card`). O teste de cores soltas recusa `shadow-black`,
  `shadow-[#…]` e `shadow-[rgb…]`, então a sombra do canvas precisa entrar como variável do tema.
- Moldura: `main` com `max-w-[75rem]` (1200 px) e `px-8 py-8` em 768 px ou mais (canvas: 1180 px, 28/32/48); topo com
  `min-h-16` (64 px; canvas 73 px); a área REAL tem larguras próprias (`realMainClasses` 1180 px, `realNarrowMainClasses`
  880 px) e cartões próprios (`realPanelClasses` com `p-5 md:p-7`), em paralelo ao kit.
- Painel: o cartão "Seus bots" é uma lista (`ul` de `BotRow`) com links de texto, não a tabela Nome, Modo, Estado, P&L,
  Última ordem nem o botão "Novo bot" da prancheta Main.
- `eslint-disable-next-line react-hooks/exhaustive-deps` em 6 lugares (`BotDetail`, `BotList`, `BotModeFilter`,
  `ComparisonView` duas vezes, `PeriodSelector`); nenhum TODO, FIXME ou HACK.
- Arquivos grandes: `lib/api/guest-api.ts` (1.053 linhas), `features/bots/BotDetail.tsx` (1.118), `features/pnl/
  PnlModeBlock.tsx` (1.000), `features/bots/BotWizard.tsx` (771), `features/bots/BotList.tsx` (697).

## Handoff Summary
- **Intent-relevant finding**: o visual do app é decidido em três lugares que o admin não compartilha por inteiro. (1)
  A camada `base` de `apps/web/src/app/globals.css` (linhas 15 a 98; a regra `a` na linha 77) sublinha todo `a` em `text-primary`, dá `my-4` a
  `p`/`dl`/`ul`/`ol`/`table`, recuo e marcadores às listas, 700 a `strong`/`b`/`th` e borda a `fieldset`; como o
  `buttonVariants` do kit (`components/ui/button.tsx`, linha 13) não tem `no-underline`, todo link com aparência de botão
  sai sublinhado. (2) As classes compartilhadas de `components/screen-classes.ts` e de
  `features/real/components/real-classes.ts` (títulos 24/600 e 18/600, avisos com faixa lateral, larguras próprias do
  REAL) e os tamanhos do kit (`text-sm` nos campos, 600 nos botões, `p-5` nos cartões) não seguem a escala do canvas.
  (3) O tema (`theme.css`) não tem sombras nem é usado para a cor de link, e a fonte não tem o peso 500 que 29 classes
  pedem. Tirar as regras de base exige mudar o `styles-guard.test.ts`, que hoje exige os seletores `h2`, `h3`, `a`,
  `fieldset` e `fieldset label` (linhas 195 a 206).
- **Risks / follow-up**:
  - Paridade com o admin, que não pode mudar de visual: o `theme.test.ts` do web compara o `theme.css` dos dois apps
    linha a linha e aceita só as 5 linhas `admin_*`; uma variável nova (sombra, cor de link, peso) no web exige a mesma
    linha no `theme.css` do admin (arquivo do admin muda, visual do admin não) ou uma mudança no teste. O
    `parity.test.ts` do admin exige cada arquivo do kit do admin igual byte a byte ao do web, mas não proíbe arquivo só
    do web em `components/ui`: uma variante própria do app cabe num arquivo novo só do web, ou numa variante nova
    copiada nos dois.
  - Fonte 500: os seis WOFF2 somam 101.108 bytes, e o `font-guard.test.ts` fixa o teto em 107.520 bytes e a lista
    fechada de seis arquivos; um arquivo de cerca de 12 KB da Plus Jakarta Sans 500 passa do teto. O mesmo teste exige a
    pasta de fontes do admin igual à do web (nomes e bytes), e o `OFL.txt` lista cada arquivo: a fonte nova entra também
    em `apps/admin/src/app/fonts/` e muda o `OFL.txt` dos dois; o `layout.test.tsx` fixa os pesos 400, 600 e 700.
  - 39 arquivos de teste Jest conferem classes com `toHaveClass` (por exemplo `layout-parts.test.tsx` espera
    `shadow-none` e `rounded-lg` no cartão; `button.test.tsx` espera `h-11` e `border-input`; `page-heading.test.tsx`
    recusa `font-semibold`); mudar o kit muda esses testes. Os specs de ponta a ponta não leem cor, peso nem sublinhado
    (só `outlineStyle`, `overflow` e `color-scheme`), mas 113 casos e cerca de 250 linhas com asserção ou busca por texto ficam expostos às
    trocas de texto do canvas.
  - A suíte `e2e-captures/` não tem filtro por tela: os casos são agrupados por parte do intent antigo (`U1: W1 to W3…`,
    `U2: W4 to W14`, `U3: W15 to W20…` e os do admin), e `--grep` só escolhe por título de caso; um filtro por tela é
    código novo na suíte, e a mudança do `captures.yml` é do fundador (D-01, C-17).
  - CSP: `style-src 'self' 'nonce-…'` e o ESLint proíbem `style`; sombra, largura e tipografia do canvas precisam virar
    classe do Tailwind ou variável do `@theme`.
  - Estruturas que mudam com o canvas e que os specs leem: o cartão "Seus bots" do painel (lista hoje, tabela no canvas,
    `data-testid` `dashboard-bots-*` e `dashboard-*-link`), os h1 fora da moldura (`login-title`, `legal-title`,
    convite, novo aceite) e os avisos com papel (`role="status"`/`alert`).
