# Varredura de código do developer — intent `261206-frontend-redesign`

Varredura FOCADA, profundidade Standard, commit `182af9bfabed5024e18f43e3ea1f407ad6abc91b`, feita só por leitura
(nenhum teste, build ou programa do projeto executado). Área: `apps/web/` e `apps/admin/`.

## Developer Code Scan Results

### Scan Coverage
- **Analyzed deeply**:
  - apps/web/
  - apps/admin/
- **Skimmed only**:
  - apps/web/src/features/ (telas por feature: contagens, nomes e controles nativos; lidas a fundo só as peças de
    shell, diálogo, tooltip, badge e tabela)
  - apps/admin/src/features/ (mesma regra)
  - apps/web/e2e/ (estratégias de localização contadas e amostradas; corpo dos specs não lido inteiro)
  - apps/web/src/lib/api/guest-api.ts e apps/admin/src/lib/api/admin-api.ts (só a forma; não mudam no intent)
- **Left out**:
  - apps/web/node_modules/
  - apps/admin/node_modules/
  - apps/web/.next/
  - apps/admin/.next/
  - apps/web/.swc/
  - apps/admin/.swc/
  - apps/web/coverage/
  - apps/admin/coverage/
  - apps/web/test-results/
  - apps/web/playwright-report/
  - apps/web/src/lib/api/schema.d.ts
  - apps/admin/src/lib/api/schema.d.ts
  - apps/web/aidlc/
  - apps/web/tsconfig.tsbuildinfo, apps/admin/tsconfig.tsbuildinfo, next-env.d.ts

### Packages Found
- `memetrade-web` — app Next.js 15 (App Router) — TypeScript 5.9 `strict` — app do convidado, porta 3000; 294 arquivos
  em `src/` (96 de teste), 27.294 linhas de produção; 20 telas (rotas `page.tsx`, uma é só redirecionamento:
  `/real/carteira` → `/real`)
- `memetrade-admin` — app Next.js 15 (App Router) — TypeScript 5.9 `strict` — app do administrador, `dev` na 3001 e
  `start` na 3000 dentro do contêiner; 108 arquivos em `src/` (22 de teste), 8.144 linhas de produção; 17 telas
- `apps/web/e2e` — suíte Playwright — TypeScript — 27 arquivos `*.spec.ts`, 94 chamadas `test(`, suporte em
  `e2e/support/` (carteira de teste, trilha de auditoria, limite de login); roda contra o ambiente do
  `scripts/verify.sh` e também abre o `apps/admin` (specs `u8-admin-feedback`, `anonymization`, `real-ui`,
  `zz-admin-default-filter`)

### Build System
- **Type**: pnpm 10.18.3 (`packageManager`), um lockfile por app (sem workspace pnpm), Node `>=24 <25`; `next build`
  com `output: 'standalone'`, `poweredByHeader: false`, `reactStrictMode: true`
- **Config Files**: `apps/{web,admin}/package.json`, `pnpm-lock.yaml`, `next.config.ts`, `tsconfig.json` (`strict`,
  `noUncheckedIndexedAccess`, `noImplicitOverride`, `paths` `@/*` → `./src/*`), `jest.config.ts`, `jest.setup.ts`,
  `eslint.config.mjs` (flat config com `FlatCompat`), `.prettierrc.json` (aspas simples, vírgula final, 100 colunas,
  LF), `.prettierignore`, `Dockerfile` (deps → build → runtime, `node:24-alpine` por digest, usuário não root,
  `pnpm install --frozen-lockfile`), `.dockerignore`, `apps/web/playwright.config.ts`; scripts
  `scripts/check-api-types.mjs` (nos dois) e `scripts/guest-bundle-test.mjs` (web). NÃO existe `postcss.config.*`,
  `tailwind.config.*` nem `components.json`.
- **Build Dependencies**: os dois apps geram `src/lib/api/schema.d.ts` de `apps/api/openapi/openapi-guest.yaml` e
  `openapi-admin.yaml` (`gen:api`, conferido por `check:api`); nenhum app depende do outro; `pnpm.overrides` fixa
  `cross-spawn` 7.1.2, `postcss` 8.5.28 e `ws` 8.23.1 nos dois.

### APIs Discovered
- REST consumido (não muda no intent) — `apps/web/src/lib/api/guest-api.ts` (979 linhas) sobre `client.ts`;
  `apps/admin/src/lib/api/admin-api.ts` (440 linhas)
- Rota própria de saúde — `src/app/api/health/route.ts` nos dois apps (fora do matcher do middleware no admin)
- Middleware de segurança — `src/middleware.ts` nos dois apps (CSP por nonce, cabeçalhos, `Cache-Control`)

### Frameworks & Libraries
- next — 15.5.28 — framework (App Router, middleware, `next/jest`)
- react / react-dom — 19.2.9 — UI
- @wallet-standard/app, base, features — 1.1.0; @solana/wallet-standard-features — 1.3.0 — conexão e assinatura pela
  carteira
- typescript — 5.9.3; eslint — 9.39.5; eslint-config-next — 15.5.28; @eslint/eslintrc — 3.3.1; prettier — 3.6.2
- jest / jest-environment-jsdom — 30.2.0; @testing-library/react 16.3.0, user-event 14.6.1, jest-dom 6.10.0;
  ts-node 10.9.2
- @playwright/test — 1.56.1; pg 8.16.3 (web, leitura da trilha nos specs)
- openapi-typescript — 7.9.1
- Nenhuma biblioteca de UI, de CSS, de ícones ou de estado: hoje NÃO há Tailwind, shadcn/ui, Radix, lucide-react,
  `clsx`, `tailwind-merge` nem `class-variance-authority`.

### Test Coverage
- **Test Directories**: testes Jest ao lado do código em `apps/{web,admin}/src/**` (`*.test.ts(x)`), mais
  `apps/web/src/lib/*.test.*` e `apps/web/e2e/support/test-wallet.test.ts` (o `testPathIgnorePatterns` do web roda só
  `e2e/support/`); Playwright em `apps/web/e2e/`
- **Test Frameworks**: Jest 30 + jsdom + Testing Library; Playwright 1.56 (Chromium, 1440x900, `pt-BR`,
  `America/Sao_Paulo`, 1 worker, sem repetição)
- **Coverage Config**: presente — `coverageThreshold.global.lines = 80` nos dois `jest.config.ts`; `collectCoverageFrom`
  `src/**/*.{ts,tsx}` menos `schema.d.ts`, `*.config.*`, `src/app/layout.tsx` e `*.d.ts`; relatórios `text-summary`,
  `lcov`, `json-summary`. Qualquer componente novo em `src/components/ui` entra na conta.

### Code Quality Indicators
- **Linting**: `eslint.config.mjs` de cada app: `next/core-web-vitals` + `next/typescript`, `no-console` (só
  `warn`/`error`), `no-explicit-any`; no web, blocos por pasta: sem `EventSource` em `src/**`; `react/no-danger` em
  scanner, auth, conta, convite, P&L, bots, painel e REAL; proibição de `Number(`, `parseFloat`, `+x`, `toFixed`,
  `Math.round` em P&L, bots e painel; sem `bigint` no P&L; bloco REAL (sem biblioteca de transação, sem envio, sem
  `localStorage`/`sessionStorage`/`console`/`document.cookie`, sem `Math.floor/ceil/round`), com exceção nomeada para
  `features/real/money.ts`. No admin: `react/no-danger` global e o mesmo bloco REAL. Testes que leem o código-fonte
  repetem as regras: `features/dashboard/lint-rules.test.ts`, `features/real/real-lint.test.ts` (nos dois apps),
  `lib/shell.test.tsx` (nenhum `NEXT_PUBLIC_`), `content/prohibited-terms.test.ts`.
- **CI/CD**: fora da área desta varredura (`.github/` não relido); o `team.md` descreve os jobs `frontend` e `admin`
  (lint, formatação, tipos, Jest com piso) e `smoke`/`e2e` (`scripts/verify.sh`).
- **Documentation**: Javadoc/TSDoc de abertura em quase todo componente, citando BR, NFR, Unit e intent de origem;
  comentários de configuração explicam o porquê.

### Technical Debt Signals
- Tema em dois lugares em cada app: `src/lib/theme/tokens.ts` e o bloco `:root` de `src/app/globals.css`, mantidos
  iguais à mão; o comentário dos dois (`tokens.ts` do web e `globals.css`) cita um `tokens.test.ts` que no web não
  existe (o teste de contraste do web está em `src/lib/shell.test.tsx` e em `features/real/components/base.test.tsx`;
  o admin tem `src/lib/theme/tokens.test.ts`).
- CSS global grande e plano: `apps/web/src/app/globals.css` com 897 linhas, cerca de 90 classes e 5 blocos
  `@media (max-width: 767px)`; `apps/admin/src/app/globals.css` com 457 linhas e cerca de 40 classes; 474 usos de
  `className="..."` no web e 115 no admin.
- Três diálogos no web (`features/bots/Dialog.tsx` com trava de foco manual, `features/real/components/ModalDialog.tsx`
  com `<dialog>` nativo, `features/feedback/FeedbackDialog.tsx`) e dois no admin (`components/Dialog.tsx`,
  `features/real/components/AdminActionDialog.tsx`); o `jest.setup.ts` do web cria `showModal`/`close` para o jsdom.
- Duplicação entre os apps: `TableScroll`, `SiteFooter`, a feature `legal` inteira (`LegalDocument`, `LegalPage`,
  `RetentionTable`, `VersionHistory`, `DeploymentFields`, `RequestButton`), `money.ts` do REAL, `base58.ts`, tokens e
  CSS base.
- Arquivos grandes: `features/pnl/PnlModeBlock.tsx` 894 linhas, `features/bots/BotDetail.tsx` 851, `BotWizard.tsx` 584,
  `BotList.tsx` 551, `dashboard-reducer.ts` 547, `ComparisonView.tsx` 490, `auth/InviteScreen.tsx` 464,
  `admin/.../default-filter/DefaultFilterPage.tsx` 464.
- Seis `eslint-disable-next-line react-hooks/exhaustive-deps` (web: `BotDetail`, `BotList`, `BotModeFilter`,
  `ComparisonView` duas vezes, `PeriodSelector`); nenhum `TODO`, `FIXME` ou `HACK`.
- Aviso "só computador" (`components/DesktopOnlyNotice.tsx`, abaixo de 1280 px, NFR14.1) convive com a exigência de
  360 px sem rolagem lateral.
- A navegação do admin (`features/layout/AdminLayout.tsx`) não marca o item atual (`aria-current`); a do web marca.

## Handoff Summary
- **Intent-relevant finding**: a troca de visual tem quatro travas no código que não são CSS:
  1. **CSP estrita do web**: `apps/web/src/middleware.ts` (função `buildCsp`) monta `style-src 'self' 'nonce-…'` sem
     `'unsafe-inline'`; um atributo `style="…"` vindo do HTML do servidor é bloqueado. Hoje nenhum componente dos dois
     apps usa `style={…}`. O admin já aceita `'unsafe-inline'` em `style-src` (limitação R-07 registrada no próprio
     middleware). Componentes do Radix que posicionam ou travam rolagem por estilo precisam ser provados com a CSP do
     web.
  2. **Lista fechada de dependências**: `apps/web/src/features/real/real-lint.test.ts` (teste "the dependencies of the
     app are the allowed list", linha 118) e `apps/admin/src/features/real/real-lint.test.ts` (linha 109) exigem que
     `dependencies` seja exatamente as 7 entradas de hoje. Radix, lucide-react, `clsx`, `tailwind-merge` e
     `class-variance-authority` em `dependencies` derrubam esse teste de segurança (U6-NFR1.3); Tailwind e o plugin do
     PostCSS podem ir em `devDependencies`.
  3. **Specs Playwright**: 559 `getByTestId`, 35 `getByRole`, 6 `getByText`, 3 `getByLabel`, 179 asserções de texto
     (`toHaveText`/`toContainText`), 25 `check()`, 6 `selectOption` em `<select>` nativo (`data-request-type`,
     `admin-real-network`, `issue-invite-tenant`, `compare-paper-select`, `compare-real-select`) e 21 seletores CSS, entre
     eles estruturais: `tbody tr`/`td` (`zz-paper-real-unico/paper-real-unico.spec.ts:414`), `th[title=…]`
     (`zz-real-discovery/real-discovery.spec.ts:229`), `#invite-terms-heading`, `[data-status]`, `[data-deleted]` e
     `[role="tooltip"]` DENTRO da célula de valor (`u1-walking-skeleton/smoke.spec.ts:34`, `keyboard.spec.ts:56`). Os
     specs medem `scrollWidth - clientWidth` em 320 e 360 px.
  4. **Tooltip dentro da célula**: `features/scanner/MarketValueCell.tsx` mantém o `role="tooltip"` como filho da
     célula, sempre no DOM com `hidden`; um Tooltip do Radix (conteúdo em portal, montado só quando aberto) quebra os
     dois specs acima.
- **Risks / follow-up**:
  - O atributo `data-state` do Radix colide com `data-state="known|unknown"` de
    `admin/src/features/status/SystemStatusPage.tsx:145`, conferido por `u8-admin-feedback/smoke.spec.ts:53`.
  - Tailwind v4 precisa de um `postcss.config.mjs` com `@tailwindcss/postcss`; a versão do `postcss` está fixada por
    `pnpm.overrides` (8.5.28) nos dois apps; o `Dockerfile` instala só do lockfile.
  - Os tokens de cor e o teste de contraste (`textPairs`, `contrastRatio` em `lib/theme/tokens.ts`) são a prova da
    acessibilidade do tema; o tema novo precisa manter os pares (inclusive `real`, `bannerBackground` no admin) e o
    teste de 4,5:1.
  - Os bloqueios de ESLint por pasta (decimal, `bigint`, REAL) não cobrem `src/components/ui`; os textos ficam no
    catálogo `lib/i18n/messages.ts` e nos `messages.ts` por feature, verificados por `prohibited-terms.test.ts`.
  - `font-src 'self'` e `img-src 'self' data:` limitam fontes e ícones a arquivos do próprio app.
  - A cobertura de 80% conta os componentes copiados do shadcn; telas sem `AppShell` (entrar, convite, novo aceite,
    termos, privacidade) e o `AdminShell` do admin têm cabeçalhos próprios.
