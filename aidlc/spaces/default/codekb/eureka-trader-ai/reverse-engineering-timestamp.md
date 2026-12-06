# Reverse Engineering Timestamp

## Run Record

- Date: 2026-12-06
- Commit: 182af9bfabed5024e18f43e3ea1f407ad6abc91b

Varredura focada para o intent `261206-frontend-redesign`, profundidade Standard, feita só por leitura de arquivos
(nenhum teste, build ou programa do projeto executado). Ela mescla na base de conhecimento existente, que estava
desatualizada: os caminhos analisados mudaram desde a construção de 2026-12-01 (commit `d625870`, intent
`261201-bot-delete-discovery`). A prosa anterior fora da área analisada foi preservada; a cobertura profunda anterior
(backend, contratos OpenAPI, `features/bots` e `app/bots` do web, features e rotas do admin) não foi relida e foi
rebaixada a superficial.

Área analisada a fundo nesta execução: `apps/web/` e `apps/admin/`, com foco no que uma troca de visual toca:
`package.json` e lockfiles (só os nomes e versões), `next.config.ts`, `tsconfig.json`, `jest.config.ts` e
`jest.setup.ts`, `eslint.config.mjs`, Prettier, `Dockerfile`, `src/middleware.ts` (CSP), leiautes raiz, rotas
`src/app/`, moldura (`components/shell`, `features/layout`), componentes comuns, diálogos, `globals.css`, tokens do tema
e os testes de contraste, catálogos de textos, os testes que leem o código e a forma como os specs Playwright localizam
elementos. Percorridos sem leitura a fundo: o corpo das telas em `src/features/` dos dois apps, o corpo dos specs em
`apps/web/e2e/` e os clientes `guest-api.ts`/`admin-api.ts`. Ficaram fora, sem abrir: `node_modules/`, `.next/`,
`.swc/`, `coverage/`, `test-results/`, `playwright-report/`, os tipos gerados `schema.d.ts`, os `tsconfig.tsbuildinfo`
e `next-env.d.ts`, e a instalação do AI-DLC (`apps/web/aidlc/`, `aidlc/`, `.claude/` e as demais pastas de ferramentas).

Os caminhos `apps/web/`, `apps/admin/`, `apps/web/src/` e `apps/admin/src/`, que a execução anterior registrava como
superficiais, saíram da lista superficial porque agora estão cobertos a fundo; as subpastas que esta execução só
percorreu continuam nela.

Continuam sem descrição a fundo: o módulo `botwallet`, o app `apps/txsigner`, `identity` e a infraestrutura da nuvem.

A cobertura detalhada está no handoff
`aidlc/spaces/default/intents/261206-frontend-redesign/inception/reverse-engineering/developer-scan.md`. A
profundidade de cada componente está em [component-inventory.md](component-inventory.md).

## Scope of Analysis

```yaml
scope_version: 1
kind: partial
intent: 261206-frontend-redesign
fingerprint: 1132e1b63352ddf1ef810b23d2a4e5d661048cc9
analyzed:
  paths:
    - apps/web/
    - apps/admin/
  components:
    - web-app
    - web-shell
    - web-styles
    - admin-app
    - admin-styles
    - e2e-tests
shallow:
  paths:
    - apps/api/src/main/java/com/memetrade/bots/
    - apps/api/src/main/java/com/memetrade/decision/
    - apps/api/src/main/java/com/memetrade/scanner/
    - apps/api/src/main/java/com/memetrade/marketdata/
    - apps/api/src/main/java/com/memetrade/riskcontrol/
    - apps/api/src/main/java/com/memetrade/pnl/
    - apps/api/src/main/java/com/memetrade/administration/
    - apps/api/openapi/
    - apps/web/src/features/bots/
    - apps/web/src/app/bots/
    - apps/admin/src/features/
    - apps/admin/src/app/
    - apps/api/src/main/java/com/memetrade/realexecution/
    - apps/api/src/main/java/com/memetrade/ledger/
    - apps/api/src/main/java/com/memetrade/realexits/
    - apps/web/src/features/real/
    - apps/web/src/features/dashboard/
    - apps/web/src/app/pnl/
    - apps/api/
    - infra/
    - scripts/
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
    - apps/web/e2e/
    - infra/postgres/
    - README.md
    - PromptInicial.txt
    - apps/api/src/main/resources/db/changelog/changes/
    - apps/web/e2e/real-swap/
    - apps/web/src/features/pnl/
    - apps/web/src/app/real/
    - apps/web/src/lib/api/
    - apps/web/src/features/
```
