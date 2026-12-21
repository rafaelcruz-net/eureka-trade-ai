# Reverse Engineering Timestamp

## Run Record

- Date: 2026-12-20
- Commit: 77299966dde47461ff2b0c1556632c3d72d739db

Varredura focada para o intent `261221-textos-legais`, profundidade Minimal, feita só por leitura de arquivos (nenhum
teste, build ou programa do projeto executado). Ela mescla na base de conhecimento existente, cujo estado era
UNVERIFIED: a base anterior era de 2026-12-16 (intent `261216-web-canvas-fidelity`, commit `6d0ecfc`). A prosa anterior
foi preservada; as seções novas "2026-12-20" descrevem onde os textos legais vivem, como são servidos, versionados,
aceitos e reaceitos, e quais fatos de dado pessoal os textos precisam descrever.

Área analisada a fundo nesta execução: o catálogo `apps/api/src/main/resources/terms/` (v1, v2 e v3); no módulo
`identity`, `domain/legal/`, `domain/terms/`, `domain/realterms/`, o `LegalCatalogReader`, as propriedades dos termos,
do reaceite e dos documentos legais, os controladores dos documentos e do aceite, a trava de novo aceite e o cookie de
renovação; o `domain/` do módulo `privacy` (catálogo de retenção, anonimização, pedidos de titular); as migrações
`0001`, `0004`, `0007`, `0014` e `0015` (colunas de dado pessoal); no `apps/web`, as features `legal` e `reacceptance`,
o armazenamento das marcas do convite e as rotas `/termos` e `/privacidade`; `docs/privacy/` e `docs/adr/`.

Percorridos sem leitura a fundo: o restante do `identity` (login, sessões, convites, expurgos), `infra/` e `web/` do
`privacy`, as demais migrações, o `application.yml`, o adaptador da CoinGecko (só a existência), os nomes dos testes da
API, as telas de convite e de entrada, o armazenamento do tema e do token, as rotas do `apps/web`, o `apps/admin/src/`
(features `legal`, `data-requests`, `accounts`), o checklist `docs/api/u1-legal-documents.md`, as variáveis do
Terraform e o `.env.example`.

Ficaram fora, sem abrir: `node_modules/`, `.next/`, `coverage/`, `target/`, `playwright-report/`, `test-results/`, os
tipos gerados do OpenAPI e a instalação do AI-DLC.

Os caminhos analisados a fundo na execução de 2026-12-16 não foram reverificados nesta e passam para a lista
superficial, ao lado da lista superficial anterior.

A cobertura detalhada está no handoff
`aidlc/spaces/default/intents/261221-textos-legais/inception/reverse-engineering/developer-scan.md`. A profundidade de
cada componente está em [component-inventory.md](component-inventory.md): `identity`, `privacy`, `db-migrations`,
`api-resources` e `project-docs` ganharam uma linha "2026-12-20"; `web-legal` e `web-reacceptance` são entradas novas.

## Scope of Analysis

```yaml
scope_version: 1
kind: partial
intent: 261221-textos-legais
fingerprint: f47988ced2313ce21461de5670a26578f875a407
analyzed:
  paths:
    - apps/api/src/main/resources/terms/
    - apps/api/src/main/java/com/memetrade/identity/domain/legal/
    - apps/api/src/main/java/com/memetrade/identity/domain/terms/
    - apps/api/src/main/java/com/memetrade/identity/domain/realterms/
    - apps/api/src/main/java/com/memetrade/identity/infra/LegalCatalogReader.java
    - apps/api/src/main/java/com/memetrade/identity/infra/LegalProperties.java
    - apps/api/src/main/java/com/memetrade/identity/infra/TermsProperties.java
    - apps/api/src/main/java/com/memetrade/identity/infra/ReacceptanceProperties.java
    - apps/api/src/main/java/com/memetrade/identity/web/LegalDocumentsController.java
    - apps/api/src/main/java/com/memetrade/identity/web/TermsAcceptanceController.java
    - apps/api/src/main/java/com/memetrade/identity/web/TermsReacceptanceFilter.java
    - apps/api/src/main/java/com/memetrade/identity/web/RefreshCookie.java
    - apps/api/src/main/java/com/memetrade/privacy/domain/
    - apps/api/src/main/resources/db/changelog/changes/0001-identity.sql
    - apps/api/src/main/resources/db/changelog/changes/0004-audit.sql
    - apps/api/src/main/resources/db/changelog/changes/0007-identity-access.sql
    - apps/api/src/main/resources/db/changelog/changes/0014-data-requests.sql
    - apps/api/src/main/resources/db/changelog/changes/0015-anonymization.sql
    - apps/web/src/features/legal/
    - apps/web/src/features/reacceptance/
    - apps/web/src/features/auth/acceptance-store.ts
    - apps/web/src/app/termos/
    - apps/web/src/app/privacidade/
    - docs/privacy/
    - docs/adr/
  components:
    - identity
    - privacy
    - db-migrations
    - api-resources
    - web-legal
    - web-reacceptance
    - project-docs
shallow:
  paths:
    - apps/web/package.json
    - apps/web/next.config.ts
    - apps/web/postcss.config.mjs
    - apps/web/jest.config.ts
    - apps/web/jest.setup.ts
    - apps/web/.prettierrc.json
    - apps/web/Dockerfile
    - apps/web/playwright.config.ts
    - apps/web/src/middleware.ts
    - apps/web/src/app/globals.css
    - apps/web/src/app/theme.css
    - apps/web/src/app/layout.tsx
    - apps/web/src/app/fonts/
    - apps/web/src/app/theme.test.ts
    - apps/web/src/app/font-guard.test.ts
    - apps/web/src/app/styles-guard.test.ts
    - apps/web/src/components/ui/
    - apps/web/src/components/screen-classes.ts
    - apps/web/src/components/shell/AppShell.tsx
    - apps/web/src/components/shell/TopBar.tsx
    - apps/web/src/components/shell/PrimaryNav.tsx
    - apps/web/src/components/shell/Logo.tsx
    - apps/web/src/components/shell/WalletBadge.tsx
    - apps/web/src/components/shell/ThemeToggle.tsx
    - apps/web/src/components/shell/SiteFooter.tsx
    - apps/web/src/features/auth/LoginScreen.tsx
    - apps/web/src/features/dashboard/DashboardScreen.tsx
    - apps/web/src/features/dashboard/DashboardHeader.tsx
    - apps/web/src/features/dashboard/layout.ts
    - apps/web/src/features/bots/BotsShell.tsx
    - apps/web/src/features/real/components/real-classes.ts
    - apps/web/src/features/real/components/RealArea.tsx
    - apps/web/e2e-captures/
    - apps/web/src/features/
    - apps/web/src/components/shell/
    - apps/web/src/components/
    - apps/web/src/lib/
    - apps/web/src/app/
    - apps/web/src/content/
    - apps/web/e2e/
    - apps/web/eslint.config.mjs
    - apps/web/scripts/
    - apps/admin/src/app/globals.css
    - apps/admin/src/app/theme.css
    - apps/admin/src/app/fonts/
    - apps/admin/src/components/ui/
    - apps/admin/src/lib/theme/parity.test.ts
    - scripts/verify.sh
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
    - apps/web/src/lib/theme/
    - apps/web/src/lib/api/guest-api.ts
    - apps/admin/src/
    - apps/api/src/main/java/com/memetrade/scanner/
    - apps/api/src/test/java/com/memetrade/scanner/
    - apps/api/src/test/java/com/memetrade/contract/
    - apps/api/openapi/openapi-guest.yaml
    - scripts/load/charts.mjs
    - apps/api/src/main/java/com/memetrade/pnl/
    - apps/api/src/main/java/com/memetrade/ledger/api/LedgerReadModel.java
    - apps/api/src/main/java/com/memetrade/ledger/infra/LedgerReadModelImpl.java
    - apps/api/src/main/java/com/memetrade/marketdata/
    - apps/api/src/main/resources/db/changelog/
    - apps/api/openapi/
    - apps/web/src/features/dashboard/
    - apps/web/src/features/scanner/
    - scripts/load/pnl-by-mode.mjs
    - .github/workflows/load-test.yml
    - apps/web/
    - apps/admin/
    - apps/api/src/main/java/com/memetrade/bots/
    - apps/api/src/main/java/com/memetrade/decision/
    - apps/api/src/main/java/com/memetrade/riskcontrol/
    - apps/api/src/main/java/com/memetrade/administration/
    - apps/web/src/features/bots/
    - apps/web/src/app/bots/
    - apps/admin/src/features/
    - apps/admin/src/app/
    - apps/api/src/main/java/com/memetrade/realexecution/
    - apps/api/src/main/java/com/memetrade/ledger/
    - apps/api/src/main/java/com/memetrade/realexits/
    - apps/web/src/features/real/
    - apps/web/src/app/pnl/
    - apps/api/
    - infra/
    - scripts/
    - scripts/load/
    - docs/
    - .github/
    - .githooks/
    - security/
    - docker-compose.yml
    - .env.example
    - PRD_MemeTrade_Analytics_v1.3_SaaS.md
    - apps/api/src/main/java/com/memetrade/identity/
    - apps/api/src/main/java/com/memetrade/audit/
    - apps/api/src/main/java/com/memetrade/privacy/
    - apps/api/src/main/java/com/memetrade/feedback/
    - apps/api/src/main/java/com/memetrade/riskassessment/
    - apps/api/src/test/
    - apps/api/src/test/java/com/memetrade/architecture/
    - apps/api/src/main/resources/application.yml
    - apps/api/src/main/resources/application-worker.yml
    - apps/api/src/main/resources/tenancy/route-registry.yml
    - infra/postgres/
    - README.md
    - PromptInicial.txt
    - apps/web/e2e/real-swap/
    - apps/web/src/features/pnl/
    - apps/web/src/app/real/
    - apps/web/src/lib/api/
    - apps/api/src/main/java/com/memetrade/privacy/web/
    - apps/api/src/main/java/com/memetrade/privacy/infra/
    - apps/api/src/main/java/com/memetrade/marketdata/infra/coingecko/
    - apps/web/src/features/auth/
    - apps/web/src/lib/auth/token-store.ts
    - docs/api/u1-legal-documents.md
    - infra/terraform/
```
