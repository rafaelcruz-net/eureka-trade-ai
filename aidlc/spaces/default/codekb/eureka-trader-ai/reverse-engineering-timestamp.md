# Reverse Engineering Timestamp

## Run Record

- Date: 2026-12-29
- Commit: c468efa062f08609c47e28d707fe2576ec8a66d6

Varredura focada para o intent `cadastro-usuario` (registro `261229-cadastro-usuario`), profundidade Standard, feita só
por leitura de arquivos (nenhum teste, build ou programa do projeto executado). Ela mescla na base de conhecimento
existente, cujo estado era STALE: a base anterior era de 2026-12-21 (intent `261221-site-comercial`, commit `cbb6f99`,
17 commits atrás). A árvore de trabalho tinha edições não commitadas em `apps/web` e `apps/site`, lidas como estavam. A
prosa anterior foi preservada; as seções novas "2026-12-29" descrevem a entrada por convite, a criação da conta, o novo
aceite, os dados pessoais guardados, o que não existe para o cadastro e os testes que ele alcança.

Área analisada a fundo nesta execução: no `identity`, o convite, o login, a sessão, a conta, os dados da pessoa, o
aceite, a ativação dos textos, os controladores e filtros da entrada, os repositórios e os semeadores; o módulo
`waitlist`; no `privacy`, o catálogo de retenção, a anonimização e o resumo de acesso; no `audit` e no `shared`, o HMAC
da carteira, o validador de eventos, os erros, a máscara de log e a ordem dos filtros; o `application.yml`, o
`route-registry.yml`, a v5 dos textos e as migrações `0001`, `0007`, `0013`, `0015` e `0038`; o suporte de teste de
contas e convites; as telas de convite, login, conta e novo aceite do `apps/web` e três specs; as telas de convites,
lista de espera, pedidos e o menu do `apps/admin`; os segredos, papéis, KMS e banco no Terraform; `docs/privacy/` e sete
pranchetas do canvas da reestilização v2. O bloco abaixo lista os arquivos lidos, não as pastas inteiras.

Percorridos sem leitura a fundo: os testes de lista fechada da API (nomes dos casos), os contratos OpenAPI, os demais
specs, a suíte de capturas, os cenários de carga, o `administration`, o `sitevisits`, o `RuntimeSettingsGuard`, o
`api-worker.tf` e as telas do REAL no admin.

Ficaram fora, sem abrir: `node_modules/`, `.next/`, `coverage/`, `target/`, `out/`, relatórios do Playwright, a
instalação do AI-DLC, `apps/site/`, `apps/txsigner/` e os módulos de mercado, bots, ledger e P&L.

Os caminhos analisados a fundo na execução de 2026-12-21 e não relidos agora passam para a lista superficial, ao lado da
lista superficial anterior.

A cobertura detalhada está no handoff
`aidlc/spaces/default/intents/261229-cadastro-usuario/inception/reverse-engineering/developer-scan.md`. A profundidade
de cada componente está em [component-inventory.md](component-inventory.md), seção "Atualização de 2026-12-29":
`waitlist` e `sitevisits` são entradas novas.

## Scope of Analysis

```yaml
scope_version: 1
kind: partial
intent: cadastro-usuario
fingerprint: d1e5bae1f0366cf4b632968f95dfedb840b3dc8e
analyzed:
  paths:
    - apps/admin/src/features/accounts/AccountState.tsx
    - apps/admin/src/features/data-requests/AccessSummaryView.tsx
    - apps/admin/src/features/data-requests/AnonymizeAccountDialog.tsx
    - apps/admin/src/features/invites/InvitesPage.tsx
    - apps/admin/src/features/invites/IssueInviteDialog.tsx
    - apps/admin/src/features/layout/AdminNav.tsx
    - apps/admin/src/features/waitlist/InviteFromWaitlistDialog.tsx
    - apps/admin/src/features/waitlist/WaitlistPage.tsx
    - apps/api/src/main/java/com/memetrade/audit/api/AuditActions.java
    - apps/api/src/main/java/com/memetrade/audit/domain/AuditEventValidator.java
    - apps/api/src/main/java/com/memetrade/audit/infra/WalletHasher.java
    - apps/api/src/main/java/com/memetrade/identity/api/AccountAnonymizationPort.java
    - apps/api/src/main/java/com/memetrade/identity/api/IdempotentOperation.java
    - apps/api/src/main/java/com/memetrade/identity/api/IdentityAdministration.java
    - apps/api/src/main/java/com/memetrade/identity/api/InviteView.java
    - apps/api/src/main/java/com/memetrade/identity/api/IssuedInvite.java
    - apps/api/src/main/java/com/memetrade/identity/api/PersonDataPort.java
    - apps/api/src/main/java/com/memetrade/identity/domain/account/
    - apps/api/src/main/java/com/memetrade/identity/domain/invite/
    - apps/api/src/main/java/com/memetrade/identity/domain/legal/LegalActivation.java
    - apps/api/src/main/java/com/memetrade/identity/domain/legal/LegalVersion.java
    - apps/api/src/main/java/com/memetrade/identity/domain/login/ChallengeService.java
    - apps/api/src/main/java/com/memetrade/identity/domain/login/InviteAccountCreation.java
    - apps/api/src/main/java/com/memetrade/identity/domain/login/LoginVerificationService.java
    - apps/api/src/main/java/com/memetrade/identity/domain/login/RejectionReason.java
    - apps/api/src/main/java/com/memetrade/identity/domain/person/
    - apps/api/src/main/java/com/memetrade/identity/domain/realterms/RealTermsRoutes.java
    - apps/api/src/main/java/com/memetrade/identity/domain/session/
    - apps/api/src/main/java/com/memetrade/identity/domain/terms/TermsAcceptanceService.java
    - apps/api/src/main/java/com/memetrade/identity/domain/terms/TermsStatus.java
    - apps/api/src/main/java/com/memetrade/identity/infra/IdentityAdministrationImpl.java
    - apps/api/src/main/java/com/memetrade/identity/infra/IdentityProperties.java
    - apps/api/src/main/java/com/memetrade/identity/infra/IdentityRetentionDeclarationConfig.java
    - apps/api/src/main/java/com/memetrade/identity/infra/JdbcAccountAnonymizationRepository.java
    - apps/api/src/main/java/com/memetrade/identity/infra/JdbcAccountDetailsRepository.java
    - apps/api/src/main/java/com/memetrade/identity/infra/JdbcAccountRepository.java
    - apps/api/src/main/java/com/memetrade/identity/infra/JdbcAdminAccounts.java
    - apps/api/src/main/java/com/memetrade/identity/infra/JdbcFirstLogin.java
    - apps/api/src/main/java/com/memetrade/identity/infra/JdbcGuestAccountRepository.java
    - apps/api/src/main/java/com/memetrade/identity/infra/JdbcInviteRepository.java
    - apps/api/src/main/java/com/memetrade/identity/infra/JdbcPersonDataRepository.java
    - apps/api/src/main/java/com/memetrade/identity/infra/JdbcSessionRepository.java
    - apps/api/src/main/java/com/memetrade/identity/infra/LegalCatalogReader.java
    - apps/api/src/main/java/com/memetrade/identity/infra/SmokeAccountSeeder.java
    - apps/api/src/main/java/com/memetrade/identity/infra/SmokeInviteSeeder.java
    - apps/api/src/main/java/com/memetrade/identity/infra/TermsCatalog.java
    - apps/api/src/main/java/com/memetrade/identity/web/AccountController.java
    - apps/api/src/main/java/com/memetrade/identity/web/AccountDtos.java
    - apps/api/src/main/java/com/memetrade/identity/web/AdminInviteController.java
    - apps/api/src/main/java/com/memetrade/identity/web/AdminInviteDtos.java
    - apps/api/src/main/java/com/memetrade/identity/web/AuthController.java
    - apps/api/src/main/java/com/memetrade/identity/web/AuthDtos.java
    - apps/api/src/main/java/com/memetrade/identity/web/AuthenticationFilter.java
    - apps/api/src/main/java/com/memetrade/identity/web/IdempotencyKeyFilter.java
    - apps/api/src/main/java/com/memetrade/identity/web/InviteDtos.java
    - apps/api/src/main/java/com/memetrade/identity/web/InviteLookupController.java
    - apps/api/src/main/java/com/memetrade/identity/web/LoginGate.java
    - apps/api/src/main/java/com/memetrade/identity/web/TermsAcceptanceController.java
    - apps/api/src/main/java/com/memetrade/identity/web/TermsReacceptanceFilter.java
    - apps/api/src/main/java/com/memetrade/privacy/domain/Enforcer.java
    - apps/api/src/main/java/com/memetrade/privacy/domain/PendingRetention.java
    - apps/api/src/main/java/com/memetrade/privacy/domain/RetentionCatalog.java
    - apps/api/src/main/java/com/memetrade/privacy/domain/SinceTermsVersion.java
    - apps/api/src/main/java/com/memetrade/privacy/domain/anonymization/AnonymizationService.java
    - apps/api/src/main/java/com/memetrade/privacy/domain/request/AccessSummary.java
    - apps/api/src/main/java/com/memetrade/privacy/infra/AccessSummaryAssembler.java
    - apps/api/src/main/java/com/memetrade/privacy/infra/AccessSummaryJson.java
    - apps/api/src/main/java/com/memetrade/shared/error/ErrorCode.java
    - apps/api/src/main/java/com/memetrade/shared/error/ProblemDetailsHandler.java
    - apps/api/src/main/java/com/memetrade/shared/error/ProblemResponse.java
    - apps/api/src/main/java/com/memetrade/shared/logging/
    - apps/api/src/main/java/com/memetrade/shared/web/FilterOrder.java
    - apps/api/src/main/java/com/memetrade/waitlist/api/WaitlistRequests.java
    - apps/api/src/main/java/com/memetrade/waitlist/domain/EmailAddress.java
    - apps/api/src/main/java/com/memetrade/waitlist/domain/InviteRequest.java
    - apps/api/src/main/java/com/memetrade/waitlist/domain/WaitlistAdministration.java
    - apps/api/src/main/java/com/memetrade/waitlist/infra/JdbcWaitlistRequests.java
    - apps/api/src/main/java/com/memetrade/waitlist/infra/WaitlistRetentionDeclarationConfig.java
    - apps/api/src/main/resources/application.yml
    - apps/api/src/main/resources/db/changelog/changes/0001-identity.sql
    - apps/api/src/main/resources/db/changelog/changes/0007-identity-access.sql
    - apps/api/src/main/resources/db/changelog/changes/0013-reacceptance.sql
    - apps/api/src/main/resources/db/changelog/changes/0015-anonymization.sql
    - apps/api/src/main/resources/db/changelog/changes/0038-waitlist.sql
    - apps/api/src/main/resources/tenancy/route-registry.yml
    - apps/api/src/main/resources/terms/v5/
    - apps/api/src/test/java/com/memetrade/identity/infra/RequiredTermsVersionTest.java
    - apps/api/src/test/java/com/memetrade/testsupport/AuthFlow.java
    - apps/api/src/test/java/com/memetrade/testsupport/SensitiveValueScanner.java
    - apps/api/src/test/java/com/memetrade/testsupport/TestAccounts.java
    - apps/api/src/test/java/com/memetrade/testsupport/TestInvites.java
    - apps/web/e2e/anonymization/
    - apps/web/e2e/reacceptance/
    - apps/web/e2e/u3-identity-access/
    - apps/web/src/components/ui/canvas/field.tsx
    - apps/web/src/components/ui/canvas/step-pills.tsx
    - apps/web/src/components/ui/input.tsx
    - apps/web/src/components/ui/native-controls.ts
    - apps/web/src/features/account/AccountScreen.tsx
    - apps/web/src/features/auth/InviteScreen.tsx
    - apps/web/src/features/auth/LoginScreen.tsx
    - apps/web/src/features/auth/SessionProvider.tsx
    - apps/web/src/features/auth/acceptance-store.ts
    - apps/web/src/features/auth/login-flow.ts
    - apps/web/src/features/auth/useRequireSession.ts
    - apps/web/src/features/reacceptance/ReacceptanceRedirect.tsx
    - apps/web/src/features/reacceptance/ReacceptanceScreen.tsx
    - apps/web/src/features/reacceptance/messages.ts
    - apps/web/src/features/reacceptance/return-path.ts
    - apps/web/src/lib/api/client.ts
    - apps/web/src/middleware.ts
    - docs/design/reestilizacao-v2/canvas/AdminConvites.dc.html
    - docs/design/reestilizacao-v2/canvas/AdminNav.dc.html
    - docs/design/reestilizacao-v2/canvas/AdminRealUsuario.dc.html
    - docs/design/reestilizacao-v2/canvas/AdminRealUsuarios.dc.html
    - docs/design/reestilizacao-v2/canvas/WebConta.dc.html
    - docs/design/reestilizacao-v2/canvas/WebConvite.dc.html
    - docs/design/reestilizacao-v2/canvas/WebNovoAceite.dc.html
    - docs/privacy/
    - infra/terraform/modules/data/main.tf
    - infra/terraform/modules/kms/main.tf
    - infra/terraform/modules/services/iam.tf
    - infra/terraform/modules/services/secrets.tf
    - infra/terraform/tests/services_secrets.tftest.hcl
  components:
    - identity
    - waitlist
    - privacy
    - audit
    - shared
    - db-migrations
    - api-resources
    - api-tests
    - web-app
    - web-reacceptance
    - web-ui-kit
    - admin-app
    - admin-shell
    - e2e-tests
    - project-docs
    - infra-terraform-services
shallow:
  paths:
    - apps/api/src/main/java/com/memetrade/sitevisits/
    - apps/api/src/main/java/com/memetrade/waitlist/
    - apps/web/next.config.ts
    - apps/web/src/app/layout.tsx
    - apps/web/src/app/globals.css
    - apps/web/src/app/theme.css
    - apps/web/src/lib/theme/ThemeScript.tsx
    - apps/web/src/lib/theme/theme.ts
    - apps/web/src/lib/theme/theme-script-guard.test.ts
    - apps/admin/src/middleware.ts
    - apps/admin/src/features/invites/
    - apps/admin/src/lib/api/client.ts
    - apps/admin/src/lib/api/admin-api.ts
    - apps/admin/src/lib/theme/parity.test.ts
    - apps/admin/src/app/convites/
    - apps/api/src/main/java/com/memetrade/identity/web/CorsConfig.java
    - apps/api/src/main/java/com/memetrade/identity/web/GuestCorsPolicy.java
    - apps/api/src/main/java/com/memetrade/identity/web/AdminCorsPolicy.java
    - apps/api/src/main/java/com/memetrade/identity/web/AdminRouteFilter.java
    - apps/api/src/main/java/com/memetrade/identity/web/AdminAuthorization.java
    - apps/api/src/main/java/com/memetrade/identity/web/ClientIpResolver.java
    - apps/api/src/main/java/com/memetrade/identity/web/LegalDocumentsRateLimitFilter.java
    - apps/api/src/main/java/com/memetrade/identity/domain/ratelimit/LegalDocumentsRateLimiter.java
    - apps/api/src/main/java/com/memetrade/privacy/domain/request/DataRequestOrigin.java
    - apps/api/src/main/resources/terms/v4/privacy.txt
    - apps/api/src/main/resources/terms/v4/retention.tsv
    - apps/api/src/main/resources/terms/v4/version.properties
    - apps/api/src/main/resources/db/changelog/db.changelog-master.yaml
    - apps/api/src/main/resources/db/changelog/changes/0014-data-requests.sql
    - infra/terraform/modules/services/alb.tf
    - infra/terraform/modules/services/web-admin.tf
    - infra/terraform/modules/delivery/main.tf
    - docs/design/site-comercial/
    - docs/design/reestilizacao-v2/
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
    - apps/api/src/main/java/com/memetrade/identity/infra/LegalProperties.java
    - apps/api/src/main/java/com/memetrade/identity/infra/TermsProperties.java
    - apps/api/src/main/java/com/memetrade/identity/infra/ReacceptanceProperties.java
    - apps/api/src/main/java/com/memetrade/identity/web/LegalDocumentsController.java
    - apps/api/src/main/java/com/memetrade/identity/web/RefreshCookie.java
    - apps/api/src/main/java/com/memetrade/privacy/domain/
    - apps/api/src/main/resources/db/changelog/changes/0004-audit.sql
    - apps/web/src/features/legal/
    - apps/web/src/features/reacceptance/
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
