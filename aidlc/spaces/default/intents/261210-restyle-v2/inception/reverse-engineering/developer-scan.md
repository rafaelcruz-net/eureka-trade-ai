# Varredura de código do desenvolvedor — intent `261210-restyle-v2`

Varredura focada em `apps/web/` e `apps/admin/`, profundidade Standard, feita só por leitura (nenhum teste, build ou
programa do projeto executado), no commit `6dab7e7fc8ec68e8845215ce1d5f43dffa9ba0f4`. A base anterior (commit
`182af9b`, intent `261206-frontend-redesign`) descrevia os apps ANTES do redesenho; desde então 272 arquivos dos dois
apps mudaram (89 novos, 177 alterados, 6 apagados). Esta varredura descreve o estado DEPOIS do redesenho, que é o ponto
de partida da reestilização v2.

## Developer Code Scan Results

### Scan Coverage
- **Analyzed deeply**:
  - `apps/web/package.json`, `apps/admin/package.json` (dependências, scripts, `pnpm.overrides`)
  - `apps/web/postcss.config.mjs`, `apps/admin/postcss.config.mjs`, `apps/web/next.config.ts`
  - `apps/web/src/app/theme.css`, `apps/admin/src/app/theme.css` (iguais byte a byte), `apps/web/src/app/globals.css`, `apps/admin/src/app/globals.css`, `apps/web/src/app/icon.svg`
  - `apps/web/src/app/layout.tsx`, `apps/admin/src/app/layout.tsx` (fontes por `next/font/google`, nonce)
  - `apps/web/src/middleware.ts`, `apps/admin/src/middleware.ts` (CSP)
  - `apps/web/src/lib/csp/NonceProvider.tsx`, `apps/web/src/lib/utils.ts`, `apps/web/src/lib/theme/contrast.ts` (e as cópias do admin)
  - `apps/web/src/components/` inteiro: `ui/*` (kit shadcn/ui), `shell/*` (`AppShell`, `TopBar`, `PrimaryNav`, `Logo`, `WalletBadge`, `NoticesRegion`, `SiteFooter`), `SimulatedBadge`, `TableScroll`, `screen-classes.ts`
  - `apps/admin/src/components/` inteiro e `apps/admin/src/features/layout/` (`AdminLayout`, `AdminNav`, `AdminShell`, `KillSwitchBanner`)
  - selos: `features/real/components/RealBadge.tsx`, `OrderStateBadge.tsx`, chamadas de `<Badge>` nas features, `features/bots/states.ts` (texto de estado)
  - testes que leem o código ou o tema: `app/theme.test.ts`, `app/styles-guard.test.ts`, `app/streaming-guard.test.ts`, `app/durations.test.ts`, `lib/shell.test.tsx`, `features/real/components/base.test.tsx`, `features/real/real-lint.test.ts` (dois apps), `content/prohibited-terms.test.ts`, `scripts/guest-bundle-test.mjs`, `apps/admin/src/app/styles.test.ts`, `apps/admin/src/features/real/real-admin.test.tsx` (trecho de contraste)
  - `eslint.config.mjs`, `jest.config.ts`, `jest.setup.ts` dos dois apps
  - `apps/web/playwright.config.ts`, `apps/web/e2e-captures/` (README, configuração) e as estratégias de localização dos 31 specs de `apps/web/e2e/` (contagens por padrão)
  - rotas `src/app/**/page.tsx` dos dois apps (lista)
- **Skimmed only**:
  - `apps/web/src/features/` e `apps/admin/src/features/` (corpo das telas; só nomes de arquivos, chamadas de selo, controles nativos e diálogos)
  - `apps/web/e2e/` (corpo dos specs; lidos `csp-radix/csp.spec.ts` no cabeçalho e as linhas com texto de modo)
  - `apps/web/src/lib/api/` e `apps/admin/src/lib/api/` (sem mudança relevante para o visual)
- **Left out**:
  - `apps/web/node_modules/`, `apps/admin/node_modules/`
  - `apps/web/.next/`, `apps/admin/.next/`, `apps/web/.swc/`, `apps/admin/.swc/`
  - `apps/web/coverage/`, `apps/admin/coverage/`, `apps/web/test-results/`, `apps/web/playwright-report/`
  - `apps/web/src/lib/api/schema.d.ts`, `apps/admin/src/lib/api/schema.d.ts` (gerados)
  - `apps/web/tsconfig.tsbuildinfo`, `apps/admin/tsconfig.tsbuildinfo`, `next-env.d.ts` (ignorados pelo git)
  - `apps/web/aidlc/` (instalação do AI-DLC)

### Packages Found
- `memetrade-web` — app Next.js (App Router) — TypeScript — app do convidado: 20 telas, 336 arquivos em `src/` (115 de teste), 29.271 linhas de produção sem `schema.d.ts`
- `memetrade-admin` — app Next.js (App Router) — TypeScript — app do administrador: 17 telas, 140 arquivos em `src/` (34 de teste), 9.428 linhas de produção sem `schema.d.ts`

### Build System
- **Type**: pnpm 10.18.3 (`packageManager`), Node `>=24 <25`, Next.js 15.5.28 com `output: 'standalone'`
- **Config Files**: `package.json`, `pnpm-lock.yaml`, `postcss.config.mjs` (só `@tailwindcss/postcss`), `next.config.ts`, `tsconfig.json`, `jest.config.ts`, `jest.setup.ts`, `eslint.config.mjs`, `.prettierrc.json`, `Dockerfile`; no web também `playwright.config.ts` e `e2e-captures/playwright.config.ts`
- **Build Dependencies**: os dois apps são independentes (sem workspace); o kit `src/components/ui`, `theme.css`, `lib/utils.ts` e `lib/theme/contrast.ts` são cópias iguais nos dois; `theme.test.ts` do web compara o `theme.css` dos dois apps

### APIs Discovered
- REST consumido — `src/lib/api/guest-api.ts` (web) e `admin-api.ts` (admin) — sem mudança desde 2026-12-06
- Rota de saúde — `src/app/api/health/route.ts` nos dois apps — `GET` só
- Cabeçalhos de página — `src/middleware.ts` nos dois apps — CSP com nonce e `x-nonce` repassado na requisição; sem mudança desde 2026-12-06

### Frameworks & Libraries
- `next` — 15.5.28 — framework
- `react`, `react-dom` — 19.2.9 — UI
- `tailwindcss`, `@tailwindcss/postcss` — 4.3.5 (dev) — estilo, configurado só em CSS (`@theme`)
- `@radix-ui/react-dialog` 1.3.1, `react-alert-dialog` 1.2.1, `react-label` 2.1.17, `react-separator` 1.2.0, `react-slot` 1.5.0 — primitivas do kit
- `class-variance-authority` 0.7.1, `clsx` 2.1.1, `tailwind-merge` 3.7.2 — variantes e `cn()`
- `lucide-react` 1.84.0 — ícones (14 nomes distintos em uso no web)
- `get-nonce` 1.0.1 — só no web, para o `<style>` da trava de rolagem do Radix sob a CSP estrita
- `next/font/google` — Inter (400, 500, 600) e JetBrains Mono (400), baixadas no build e servidas pelo app
- Wallet Standard (`@wallet-standard/*` 1.1.0, `@solana/wallet-standard-features` 1.3.0) — carteira

### Test Coverage
- **Test Directories**: testes Jest ao lado do código em `src/` (115 no web, 34 no admin); `apps/web/e2e/` (31 specs em 29 pastas, 127 chamadas `test(`); `apps/web/e2e-captures/` (capturas manuais em três motores)
- **Test Frameworks**: Jest 30.2 + jsdom + Testing Library; Playwright 1.56.1
- **Coverage Config**: presente — `collectCoverageFrom` `src/**/*.{ts,tsx}` menos `schema.d.ts`, `*.config.*`, `src/app/layout.tsx` e `*.d.ts`; `coverageThreshold.global.lines = 80` nos dois apps

### Code Quality Indicators
- **Linting**: ESLint 9 (`eslint-config-next`) com `react/forbid-dom-props` e `react/forbid-component-props` proibindo `style` e `react/no-danger` em todo `src/**` nos dois apps, mais os blocos por pasta (decimal, `bigint`, REAL, `EventSource`); Prettier 3.6.2
- **CI/CD**: fora do escopo desta varredura (`.github/` não relido); os scripts `lint`, `format:check`, `typecheck`, `test:coverage`, `check:api` e `check:bundle` existem nos `package.json`
- **Documentation**: TSDoc de abertura em quase todo componente citando BR, NFR, contrato e intent; `e2e-captures/README.md` em pt-BR

### Technical Debt Signals
- `apps/web/src/lib/theme/contrast.ts` (`themeColors`): lê só o PRIMEIRO bloco `:root` do arquivo de tema; uma segunda paleta (`.dark` ou `[data-theme]`) fica fora de todos os testes de contraste se o helper não mudar (`theme.test.ts`, `lib/shell.test.tsx`, `base.test.tsx`, `real-admin.test.tsx`)
- `apps/web/src/app/theme.css:9`: `color-scheme: dark` fixo no `:root`; `bg-black/60` (sobreposição dos diálogos em `components/ui/dialog.tsx`) é a única cor fora do tema
- `apps/web/jest.setup.ts` e `apps/admin/jest.setup.ts`: o mock de `next/font/google` devolve só `Inter` e `JetBrains_Mono`; outra fonte importada fica sem mock
- `apps/web/src/app/icon.svg`: cores do tema escuro escritas à mão (`#6ea8fe`, `#0b0f17`), fora do `theme.css`
- `Logo.tsx` e `PrimaryNav.tsx` (web) mantêm as classes `app-name` e `app-nav` sem regra CSS (sobra do CSS antigo; nenhum teste do guard as procura)
- Seis `eslint-disable-next-line react-hooks/exhaustive-deps` no web (`BotDetail`, `BotList`, `BotModeFilter`, `ComparisonView` duas vezes, `PeriodSelector`); nenhum `TODO`, `FIXME` ou `HACK`
- Arquivos grandes: `BotDetail.tsx` (996 linhas), `guest-api.ts` (979), `PnlModeBlock.tsx` (941), `BotWizard.tsx` (666), `BotList.tsx` (637); no admin `DefaultFilterPage.tsx` (529)
- Ainda dois níveis de diálogo: o kit (`components/ui/dialog.tsx`, `alert-dialog.tsx`, `sheet.tsx`) e os invólucros das features (`features/bots/Dialog.tsx`, `features/real/components/ModalDialog.tsx`, `admin/src/components/Dialog.tsx`, `AdminActionDialog.tsx`), que mantêm as propriedades antigas sobre o Radix

## Handoff Summary
- **Intent-relevant finding**: o tema já está num arquivo só por app (`apps/web/src/app/theme.css`, igual ao do admin e conferido por `theme.test.ts:94`), mas é escuro e único: `:root` com `color-scheme: dark` e 21 cores, sem segunda paleta, sem seletor de tema, sem script antes da primeira pintura e sem `localStorage` de tema. Três travas mudam o desenho do botão "Tema escuro": (1) `react/no-danger` em todo `src/**` (`apps/web/eslint.config.mjs`, bloco do U1; `apps/admin/eslint.config.mjs:101` e `:113`) impede um script embutido por `dangerouslySetInnerHTML`, e nenhum dos apps tem pasta `public/`; (2) a CSP do web aceita script só com o nonce e `'strict-dynamic'` (`apps/web/src/middleware.ts:12-19`); o layout do web já lê `x-nonce` (`layout.tsx`), o do admin não lê, embora o middleware do admin também o repasse; (3) `contrast.ts` lê só o primeiro `:root`. O selo do kit (`components/ui/badge.tsx`) tem 4 variantes (`simulated`, `real`, `unknown`, `state`) e os ícones vêm das telas (`◇`, `◆`, `○`...`⊘`, todos `aria-hidden`); os specs leem `SIMULADO`, `REAL` e `MODO PAPER (simulado)` por `toContainText`, não os símbolos. As fontes são Inter e JetBrains Mono por `next/font/google` nos dois `layout.tsx`, com o mock de Jest preso a esses dois nomes.
- **Risks / follow-up**: lista fechada de `dependencies` em `features/real/real-lint.test.ts` dos dois apps (web com `get-nonce`, admin sem) barra `next-themes` ou qualquer pacote novo; o bloco REAL do ESLint proíbe `localStorage` em `src/features/real/**` e `src/app/real/**`, então o botão e a leitura do tema não podem morar ali; `styles-guard.test.ts` (web) e `styles.test.ts` (admin) recusam qualquer declaração escrita à mão no `globals.css` (só `@apply` na camada `base`), o que vale também para regras do tema escuro fora do `theme.css`; `durations.test.ts` limita animações a 200 ms; 608 `getByTestId`, 179 asserções de texto, 6 `selectOption`, 27 `check()` e 14 medições de `scrollWidth` nos specs continuam sendo a lista do que não muda; `SystemStatusPage` do admin mantém `data-state="known|unknown"` num `<div>` (linha 165).
