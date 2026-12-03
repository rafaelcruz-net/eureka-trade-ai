# Reverse Engineering Timestamp

## Run Record

- Date: 2026-12-01
- Commit: d62587071f59d296bfa99ec19f8287c0ccb3200a

Varredura focada para o intent `261201-bot-delete-discovery`, profundidade Standard, feita só por leitura de arquivos
(nenhum teste, build ou programa do projeto executado). Ela mescla na base de conhecimento existente, que estava
desatualizada: os caminhos analisados mudaram desde a construção de 2026-11-21 (commit `3497b2b`, intent
`261121-paper-real-unico`). A prosa anterior fora da área analisada foi preservada; a cobertura profunda anterior que
esta execução não releu foi rebaixada a superficial.

Área analisada a fundo nesta execução: os módulos de backend `bots`, `decision`, `scanner`, `marketdata`, `riskcontrol`,
`pnl` e `administration`, os contratos `apps/api/openapi/`, a feature `bots` e as rotas `app/bots` do app web, e as
features e rotas do app do administrador. Percorridos sem leitura a fundo: os módulos `ledger` e `audit`, as migrações do
Liquibase (`0008`, `0009`, `0010`, `0016`, `0019`), o bootstrap do PostgreSQL e os testes do backend (contagens e nomes).
Ficaram fora, sem abrir: saídas de build e dependências (`node_modules/`, `.next/`, `target/`, `coverage/`, relatórios de
teste), os tipos gerados `schema.d.ts` e a instalação do AI-DLC (`.claude/`, `.codex/`, `.agents/`, `aidlc/`,
`apps/web/aidlc/` e as seções do AI-DLC em `AGENTS.md` e `.gitignore`).

Continuam sem descrição a fundo: o módulo `botwallet`, o app `apps/txsigner`, `identity` e a infraestrutura da nuvem.

A cobertura detalhada está no handoff
`aidlc/spaces/default/intents/261201-bot-delete-discovery/inception/reverse-engineering/developer-scan.md`. A
profundidade de cada componente está em [component-inventory.md](component-inventory.md).

## Scope of Analysis

```yaml
scope_version: 1
kind: partial
intent: 261201-bot-delete-discovery
fingerprint: c0912575a36c7f8d0278f519939daac44f56c16a
analyzed:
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
  components:
    - bots
    - decision
    - scanner
    - marketdata
    - riskcontrol
    - pnl
    - administration
    - openapi-contracts
    - web-bots
    - admin-app
shallow:
  paths:
    - apps/api/src/main/java/com/memetrade/realexecution/
    - apps/api/src/main/java/com/memetrade/ledger/
    - apps/api/src/main/java/com/memetrade/realexits/
    - apps/web/src/features/real/
    - apps/web/src/features/dashboard/
    - apps/web/src/app/pnl/
    - apps/api/
    - apps/web/
    - apps/admin/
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
    - apps/web/src/
    - apps/web/e2e/
    - apps/admin/src/
    - infra/postgres/
    - README.md
    - PromptInicial.txt
    - apps/api/src/main/resources/db/changelog/changes/
    - apps/web/e2e/real-swap/
    - apps/web/src/features/pnl/
    - apps/web/src/app/real/
    - apps/web/src/lib/api/
```
