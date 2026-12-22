# Reverse Engineering Timestamp

## Run Record

- Date: 2026-12-21
- Commit: cbb6f9906137a471295258ad4455a58832247c8c

Varredura focada para o intent `site-comercial` (registro `261221-site-comercial`), profundidade Standard, feita só
por leitura de arquivos (nenhum teste, build ou programa do projeto executado). Ela mescla na base de conhecimento
existente, cujo estado era STALE: a base anterior era de 2026-12-20 (intent `261221-textos-legais`, commit `7729996`).
A prosa anterior foi preservada; as seções novas "2026-12-21" descrevem a superfície pública da API (CORS, filtros,
limites por IP, chave de idempotência), os convites e a tela do admin, a CSP e o tema dos dois apps, o catálogo de
retenção, o layout das migrações, a borda na AWS (ALB, ECR, sem CloudFront) e o canvas do site comercial.

Área analisada a fundo nesta execução: o middleware e o `next.config.ts` do `apps/web`, o layout, o `globals.css`, o
`theme.css` e o script do tema; o middleware, os convites, o menu, o cliente da API e o teste de paridade do
`apps/admin`; no `identity`, o CORS, os filtros públicos e administrativos, a chave de idempotência, o IP do cliente,
o limitador dos documentos legais e o domínio dos convites; no `privacy`, o catálogo de retenção, o `Enforcer` e a
origem dos pedidos de titular; o `application.yml`, o `route-registry.yml`, a v4 dos textos (política, tabela de
retenção, propriedades) e o changelog do Liquibase; o `alb.tf` e o `web-admin.tf` do módulo `services` e o módulo
`delivery`; `docs/design/site-comercial/` e `docs/privacy/`. O bloco abaixo lista os arquivos lidos, não as pastas
inteiras.

Percorridos sem leitura a fundo: o restante de `apps/web/src/` e `apps/admin/src/`, o restante do `identity` e do
`privacy`, o `administration` (só a lista de controladores), o `shared` da API, o `ScannerRateLimitFilter`, os nomes e
as asserções de lista fechada dos testes da API, os `package.json` e o ESLint dos apps, o restante do Terraform,
`.github/workflows/`, `.github/dependabot.yml` e `docs/adr/`.

Ficaram fora, sem abrir: `node_modules/`, `.next/`, `coverage/`, `target/`, `playwright-report/`, `test-results/`,
`tsconfig.tsbuildinfo`, as pastas `aidlc/` dentro dos apps, os tipos gerados do OpenAPI (`schema.d.ts`) e a
instalação do AI-DLC.

Os caminhos analisados a fundo na execução de 2026-12-20 não foram reverificados nesta (salvo `docs/privacy/`, lido de
novo) e passam para a lista superficial, ao lado da lista superficial anterior.

A cobertura detalhada está no handoff
`aidlc/spaces/default/intents/261221-site-comercial/inception/reverse-engineering/developer-scan.md`. A profundidade de
cada componente está em [component-inventory.md](component-inventory.md), seção "Atualização de 2026-12-21":
`identity`, `privacy`, `administration`, `db-migrations`, `api-resources`, `web-app`, `web-styles`, `admin-app`,
`admin-shell` e `project-docs` ganharam uma linha "2026-12-21"; `infra-terraform-services`,
`infra-terraform-delivery` e `site-comercial-canvas` são entradas novas.

## Scope of Analysis

```yaml
scope_version: 1
kind: partial
intent: site-comercial
fingerprint: 87264c78080221793b1e8853226bac547aa8180d
analyzed:
  paths:
    - apps/web/src/middleware.ts
    - apps/web/next.config.ts
    - apps/web/src/app/layout.tsx
    - apps/web/src/app/globals.css
    - apps/web/src/app/theme.css
    - apps/web/src/lib/theme/ThemeScript.tsx
    - apps/web/src/lib/theme/theme.ts
    - apps/web/src/lib/theme/theme-script-guard.test.ts
    - apps/admin/src/middleware.ts
    - apps/admin/src/features/invites/
    - apps/admin/src/features/layout/AdminNav.tsx
    - apps/admin/src/lib/api/client.ts
    - apps/admin/src/lib/api/admin-api.ts
    - apps/admin/src/lib/theme/parity.test.ts
    - apps/admin/src/app/convites/
    - apps/api/src/main/java/com/memetrade/identity/web/CorsConfig.java
    - apps/api/src/main/java/com/memetrade/identity/web/GuestCorsPolicy.java
    - apps/api/src/main/java/com/memetrade/identity/web/AdminCorsPolicy.java
    - apps/api/src/main/java/com/memetrade/identity/web/AuthenticationFilter.java
    - apps/api/src/main/java/com/memetrade/identity/web/AdminRouteFilter.java
    - apps/api/src/main/java/com/memetrade/identity/web/AdminAuthorization.java
    - apps/api/src/main/java/com/memetrade/identity/web/TermsReacceptanceFilter.java
    - apps/api/src/main/java/com/memetrade/identity/web/IdempotencyKeyFilter.java
    - apps/api/src/main/java/com/memetrade/identity/web/ClientIpResolver.java
    - apps/api/src/main/java/com/memetrade/identity/web/LegalDocumentsRateLimitFilter.java
    - apps/api/src/main/java/com/memetrade/identity/web/AdminInviteController.java
    - apps/api/src/main/java/com/memetrade/identity/web/AdminInviteDtos.java
    - apps/api/src/main/java/com/memetrade/identity/domain/invite/
    - apps/api/src/main/java/com/memetrade/identity/domain/ratelimit/LegalDocumentsRateLimiter.java
    - apps/api/src/main/java/com/memetrade/privacy/domain/RetentionCatalog.java
    - apps/api/src/main/java/com/memetrade/privacy/domain/Enforcer.java
    - apps/api/src/main/java/com/memetrade/privacy/domain/request/DataRequestOrigin.java
    - apps/api/src/main/resources/application.yml
    - apps/api/src/main/resources/tenancy/route-registry.yml
    - apps/api/src/main/resources/terms/v4/privacy.txt
    - apps/api/src/main/resources/terms/v4/retention.tsv
    - apps/api/src/main/resources/terms/v4/version.properties
    - apps/api/src/main/resources/db/changelog/db.changelog-master.yaml
    - apps/api/src/main/resources/db/changelog/changes/0014-data-requests.sql
    - infra/terraform/modules/services/alb.tf
    - infra/terraform/modules/services/web-admin.tf
    - infra/terraform/modules/delivery/main.tf
    - docs/design/site-comercial/
    - docs/privacy/
  components:
    - identity
    - privacy
    - administration
    - db-migrations
    - api-resources
    - web-app
    - web-styles
    - admin-app
    - admin-shell
    - project-docs
    - infra-terraform-services
    - infra-terraform-delivery
    - site-comercial-canvas
shallow:
  paths:
    - apps/web/src/
    - apps/admin/src/
    - apps/api/src/main/java/com/memetrade/shared/
    - apps/api/src/main/java/com/memetrade/scanner/web/
    - infra/terraform/modules/services/
    - apps/admin/package.json
    - .github/workflows/
    - .github/dependabot.yml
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
    - apps/api/src/main/java/com/memetrade/identity/web/RefreshCookie.java
    - apps/api/src/main/java/com/memetrade/privacy/domain/
    - apps/api/src/main/resources/db/changelog/changes/0001-identity.sql
    - apps/api/src/main/resources/db/changelog/changes/0004-audit.sql
    - apps/api/src/main/resources/db/changelog/changes/0007-identity-access.sql
    - apps/api/src/main/resources/db/changelog/changes/0015-anonymization.sql
    - apps/web/src/features/legal/
    - apps/web/src/features/reacceptance/
    - apps/web/src/features/auth/acceptance-store.ts
    - apps/web/src/app/termos/
    - apps/web/src/app/privacidade/
    - docs/adr/
    - apps/web/package.json
    - apps/web/postcss.config.mjs
    - apps/web/jest.config.ts
    - apps/web/jest.setup.ts
    - apps/web/.prettierrc.json
    - apps/web/Dockerfile
    - apps/web/playwright.config.ts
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
    - apps/api/src/main/resources/application-worker.yml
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
