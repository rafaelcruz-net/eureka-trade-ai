## Developer Code Scan Results

Varredura focada e incremental do intent `261213-canvas-fidelity` (escopo `mvp`, brownfield), profundidade Standard,
no commit `200ed216fa9ddb0238e9f3093b1281a3b24e3489` (código dos apps igual ao `b08d6de`). Só leitura: nenhum build,
teste ou programa do projeto foi executado. Elo único do pipeline (colaboradores desligados): a mesma varredura
sintetizou os 9 artefatos no staging `aidlc/spaces/default/intents/261213-canvas-fidelity/.aidlc-engine/codekb-stage-eureka-trader-ai/`.

### Scan Coverage
- **Analyzed deeply**:
  - apps/web/src/components/shell/
  - apps/web/src/components/screen-classes.ts
  - apps/web/src/app/layout.tsx
  - apps/web/src/app/font-guard.test.ts
  - apps/web/src/lib/i18n/
  - apps/web/src/features/dashboard/messages.ts
  - apps/web/src/features/scanner/ScannerScreen.tsx
  - apps/web/src/features/scanner/ScannerFiltersForm.tsx
  - apps/web/src/features/scanner/filters.ts
  - apps/web/src/features/scanner/ScannerTable.tsx
  - apps/web/src/features/scanner/AssessmentPanel.tsx
  - apps/web/e2e/u1-walking-skeleton/
  - apps/admin/src/features/layout/AdminLayout.tsx
  - apps/admin/src/features/layout/AdminNav.tsx
  - apps/api/src/main/java/com/memetrade/scanner/domain/ScannerQueryParser.java
  - apps/api/src/main/java/com/memetrade/scanner/domain/ScannerQuery.java
  - apps/api/src/main/java/com/memetrade/scanner/domain/ScannerService.java
  - apps/api/src/main/java/com/memetrade/scanner/domain/ScannerCursor.java
  - apps/api/src/main/java/com/memetrade/scanner/web/ScannerController.java
  - apps/api/src/main/java/com/memetrade/marketdata/api/MarketListingQuery.java
  - apps/api/src/main/java/com/memetrade/marketdata/infra/JdbcMarketListingQuery.java
  - apps/api/src/main/java/com/memetrade/marketdata/infra/ListingMembership.java
  - scripts/verify.sh
- **Skimmed only**: apps/web/src/features/ (auth, reacceptance, account, legal, dashboard, bots, pnl, real e os
  catálogos de feature), apps/web/src/components/ui/, apps/web/src/lib/theme/, apps/web/src/lib/api/guest-api.ts
  (`ScannerFilters`, `listQuery`), apps/web/src/app/ (theme.css, theme.test.ts, styles-guard.test.ts, layout.test.tsx),
  apps/web/jest.setup.ts, apps/web/e2e/ (busca das asserções de texto), apps/web/e2e-captures/, apps/web/scripts/,
  apps/admin/src/ (catálogo, telas do REAL, legal, tema), apps/api/src/main/java/com/memetrade/scanner/ (DTOs, filtro
  de limite), apps/api/src/test/java/com/memetrade/scanner/, apps/api/src/test/java/com/memetrade/contract/,
  apps/api/openapi/openapi-guest.yaml (operação `listScannerTokens`), DDL da tabela `token` (`0003-marketdata.sql`),
  scripts/load/charts.mjs (parte do scanner).
- **Left out**: node_modules/, .next/, coverage/, target/, apps/web/src/lib/api/schema.d.ts (gerado), a instalação do
  AI-DLC (.claude/, aidlc/), docs/design/reestilizacao-v2/canvas/ (lido pela viabilidade).

### Packages Found
- apps/web — app Next.js do convidado — TypeScript — moldura, telas e catálogos de texto
- apps/admin — app Next.js da administração — TypeScript — moldura com ícones, telas e catálogo
- apps/api (módulos `scanner` e `marketdata`) — Spring Boot — Java — rota e consulta da lista do scanner
- scripts/ — Bash e Node — `verify.sh` (29 pastas de specs) e cenários de carga

### Build System
- **Type**: pnpm (dois apps web, Node 24) e Maven wrapper (API)
- **Config Files**: apps/{web,admin}/package.json, jest.config.ts, jest.setup.ts, eslint.config.mjs; apps/api/pom.xml
- **Build Dependencies**: apps/web `gen:api`/`check:api` ← apps/api/openapi/openapi-guest.yaml ← anotações do
  `ScannerController` (comparadas pelo `GuestOpenApiContractTest`)

### APIs Discovered
- REST — `GET /api/v1/scanner/tokens` (`ScannerController`) — 1 operação, 11 parâmetros aceitos (10 + `tenantId`
  ignorado), sem parâmetro de busca

### Frameworks & Libraries
- Next.js com `next/font/local` (Plus Jakarta Sans 400/600/700, JetBrains Mono 400/600) — fontes servidas pelo app
- Tailwind CSS v4, shadcn/ui copiado, Radix, lucide-react — visual (sem mudança desde 2026-12-11)
- Spring Boot, JdbcClient, springdoc, Micrometer — rota e consulta da lista

### Test Coverage
- **Test Directories**: apps/web/src (139 arquivos de teste), apps/admin/src (42), apps/web/e2e (32 pastas; 29 no
  `verify.sh`, 110 casos em 31 arquivos), apps/web/e2e-captures, apps/api/src/test/java/com/memetrade/scanner,
  scripts/load
- **Test Frameworks**: Jest com Testing Library, Playwright, JUnit 5 com Testcontainers, node:test
- **Coverage Config**: presente (Jest `coverageThreshold.global.lines = 80` nos dois apps; JaCoCo 80% na API)

### Code Quality Indicators
- **Linting**: ESLint (`eslint-config-next`, `react/forbid-dom-props`, `react/no-danger`), Prettier; Spotless na API
- **CI/CD**: `.github/workflows/ci.yml` (jobs `frontend`, `admin`, `contract`, `smoke`, `e2e`), `captures.yml` manual,
  `load-test.yml` manual
- **Documentation**: comentários de contexto em todos os componentes lidos, com os IDs de regra (BR, AC, NFR) e o intent

### Technical Debt Signals
- Sete catálogos do web e todo o admin fora do `prohibited-terms.test.ts` (que só varre `messages` e os 3 catálogos
  que ele importa).
- Textos fora de catálogo: `aria-label="Paginação"` (`ScannerScreen.tsx:443`) e `aria-label="Carteiras disponíveis"`
  (`LoginScreen.tsx:101`).
- `ScannerFilters` e `listQuery` escritos à mão em `guest-api.ts`.
- h1 com classes diferentes por tela (scanner peso 700 na tela; `pageTitleClasses` peso 600).
- `captures.spec.ts` fotografa o admin só no tema claro, embora o admin já tenha o script do tema; sem captura do
  detalhe do token nem da entrada do admin.
- Base de casos do `verify.sh`: 110 medidos contra 125 registrados no `team.md`.

## Handoff Summary
- **Intent-relevant finding**: a busca de token entra na rota existente pela lista fechada
  `ScannerQueryParser.ACCEPTED` (`apps/api/src/main/java/com/memetrade/scanner/domain/ScannerQueryParser.java:32-43`),
  com `@RequestParam` em `ScannerController.list` (gera o contrato), e filtra na CTE `cand` sobre a tabela `token` em
  `JdbcMarketListingQuery.build` (`symbol varchar(32)`, `mint varchar(44)`, sem índice em `symbol`). O termo precisa
  entrar no `ScannerQuery.filtersDigest` (cursor). No web: `ScannerFilters`/`listQuery` (`guest-api.ts:80-115`) e
  `FILTER_NAMES`/`toSearchParams` (`features/scanner/filters.ts`). Os textos das telas vivem em
  `apps/web/src/lib/i18n/messages.ts` e nos catálogos de feature listados em `code-structure.md`.
- **Risks / follow-up**: um campo novo em `MarketListingQuery.Filters` muda o construtor usado por
  `ScannerQueryParser`, `ledger/loadtest/LoadtestTokens` e testes; a lista, a tendência e o histórico de preço dividem
  60 leituras por minuto por pessoa (busca por envio, não por tecla); mudar a rota aciona o portão do `load-test`
  (cenário `charts` mede a lista sem busca); o `keyboard.spec.ts` (10 Tabs até conectar, 30 até o primeiro valor do
  scanner) e o `LoginScreen.test.tsx` (um Tab do h1 ao botão) medem caminhos de teclado que a moldura e o login novos
  mudam; o `GuestOpenApiContractTest` proíbe `CHANGE` no enum `sort` (ordenar por variação de 24 h exigiria mudar o
  teste e a consulta).
