# Reverse Engineering Timestamp

## Run Record

- Date: 2026-12-13
- Commit: 200ed216fa9ddb0238e9f3093b1281a3b24e3489

Varredura focada para o intent `261213-canvas-fidelity`, profundidade Standard, feita só por leitura de arquivos
(nenhum teste, build ou programa do projeto executado). Ela mescla na base de conhecimento existente, que estava
desatualizada: os caminhos analisados na execução de 2026-12-11 (intent `261211-canvas-charts`, commit `c4b3d80`)
mudaram depois, com a construção desse intent. O código dos apps no commit desta execução é o mesmo do `b08d6de`. A
prosa anterior foi preservada; as seções novas "2026-12-13" descrevem a área que o intent vai mudar.

Área analisada a fundo nesta execução: no `apps/web`, a moldura (`components/shell/`), `components/screen-classes.ts`,
o layout raiz com as fontes (`app/layout.tsx`) e o `font-guard.test.ts`, o catálogo principal de textos
(`lib/i18n/`) e o `navMessages` (`features/dashboard/messages.ts`), a tela, os filtros, a tabela e o painel de detalhe
do scanner e o `keyboard.spec.ts`/`smoke.spec.ts` do esqueleto; no `apps/admin`, `AdminLayout.tsx` e `AdminNav.tsx`;
no backend, a rota da lista do scanner (`ScannerController`, `ScannerQueryParser`, `ScannerQuery`, `ScannerService`,
`ScannerCursor`) e a consulta da lista no `marketdata` (`MarketListingQuery`, `JdbcMarketListingQuery`,
`ListingMembership`); e o `scripts/verify.sh`.

Percorridos sem leitura a fundo (busca de textos, `data-testid`, asserções e estrutura): as demais features do web
(entrada, convite, novo aceite, conta, painel, bots e assistente, P&L, legal e REAL) e os seus catálogos, o kit
`components/ui`, `lib/theme`, o `theme.css`, o `jest.setup.ts`, o `ScannerFilters` e o `listQuery` de
`lib/api/guest-api.ts`, as telas, o catálogo, o tema e o layout do admin, os specs de `apps/web/e2e/` (por busca das
asserções de texto), a suíte `apps/web/e2e-captures/`, os testes de guarda (`prohibited-terms`, `real-lint`,
`lint-rules`, `guest-bundle-test`, `theme.test.ts`, `parity.test.ts`, `styles-guard.test.ts`), os testes Jest que leem
literais, os testes do backend do scanner, o `GuestOpenApiContractTest`, o `openapi-guest.yaml` da rota da lista, a
DDL da tabela `token` e a parte do scanner do cenário de carga `charts`. Não existe `apps/admin/e2e`.

Ficaram fora, sem abrir: `node_modules/`, `.next/`, `coverage/`, `target/`, o `schema.d.ts` gerado, as pranchetas do
canvas (`docs/design/reestilizacao-v2/canvas/`, lidas pela viabilidade do intent) e a instalação do AI-DLC
(`.claude/`, `aidlc/` e as demais pastas de ferramentas). O restante do backend, o TxSigner, a infraestrutura e os
workflows não foram relidos.

Os caminhos analisados a fundo na execução de 2026-12-11 não foram reverificados nesta e passam para a lista
superficial, ao lado da lista superficial anterior.

A cobertura detalhada está no handoff
`aidlc/spaces/default/intents/261213-canvas-fidelity/inception/reverse-engineering/developer-scan.md`. A profundidade de
cada componente está em [component-inventory.md](component-inventory.md).

## Scope of Analysis

```yaml
scope_version: 1
kind: partial
intent: canvas-fidelity
fingerprint: 3361db4862c5e4657daa1fcca916e9b5ba4334ae
analyzed:
  paths:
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
  components:
    - web-shell
    - web-scanner
    - web-text-catalogs
    - admin-shell
    - scanner
    - marketdata
shallow:
  paths:
    - apps/web/src/features/
    - apps/web/src/components/ui/
    - apps/web/src/lib/theme/
    - apps/web/src/lib/api/guest-api.ts
    - apps/web/src/app/
    - apps/web/jest.setup.ts
    - apps/web/e2e/
    - apps/web/e2e-captures/
    - apps/web/scripts/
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
```
