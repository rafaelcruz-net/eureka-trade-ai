# Reverse Engineering Timestamp

## Run Record

- Date: 2026-12-10
- Commit: 6dab7e7fc8ec68e8845215ce1d5f43dffa9ba0f4

Varredura focada para o intent `261210-restyle-v2`, profundidade Standard, feita só por leitura de arquivos (nenhum
teste, build ou programa do projeto executado). Ela mescla na base de conhecimento existente, que estava desatualizada:
os caminhos analisados mudaram desde a construção de 2026-12-06 (commit `182af9b`, intent `261206-frontend-redesign`),
porque esse intent foi construído depois (272 arquivos dos dois apps mudaram). A prosa anterior foi preservada; as
seções de 2026-12-06 sobre os frontends ficam como registro do estado anterior ao redesenho, e as seções novas
"2026-12-10" descrevem o estado atual.

Área analisada a fundo nesta execução: `apps/web/` e `apps/admin/`, com foco no que a reestilização v2 toca:
`package.json` (dependências e lista fechada), `postcss.config.mjs`, `theme.css` e `globals.css`, fontes por
`next/font` nos `layout.tsx`, `middleware.ts` (CSP e nonce), `NonceProvider`, o kit `src/components/ui`, a moldura
(`components/shell` no web, `features/layout` no admin), os selos, `eslint.config.mjs`, `jest.config.ts` e
`jest.setup.ts`, os testes que leem o código ou o tema (contraste, paridade, guard de estilos, durações, streaming,
dependências, termos proibidos), a configuração do Playwright e das capturas e a forma como os 31 specs localizam
elementos. Percorridos sem leitura a fundo: o corpo das telas em `src/features/` dos dois apps, o corpo dos specs e os
clientes de API. Ficaram fora, sem abrir: `node_modules/`, `.next/`, `.swc/`, `coverage/`, `test-results/`,
`playwright-report/`, os tipos gerados `schema.d.ts`, `tsconfig.tsbuildinfo`, `next-env.d.ts` e a instalação do AI-DLC
(`apps/web/aidlc/`, `aidlc/`, `.claude/` e as demais pastas de ferramentas).

Os caminhos analisados a fundo são os mesmos da execução anterior e foram reverificados nesta; a lista superficial é a
da execução anterior. Continuam sem releitura nesta execução: o backend, o app `apps/txsigner`, a infraestrutura e a
nuvem.

A cobertura detalhada está no handoff
`aidlc/spaces/default/intents/261210-restyle-v2/inception/reverse-engineering/developer-scan.md`. A profundidade de
cada componente está em [component-inventory.md](component-inventory.md).

## Scope of Analysis

```yaml
scope_version: 1
kind: partial
intent: 261210-restyle-v2
fingerprint: d5d494be98fbb07a7585128d1304c9d2c8dd0b63
analyzed:
  paths:
    - apps/web/
    - apps/admin/
  components:
    - web-app
    - web-shell
    - web-styles
    - web-ui-kit
    - admin-app
    - admin-styles
    - admin-ui-kit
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
