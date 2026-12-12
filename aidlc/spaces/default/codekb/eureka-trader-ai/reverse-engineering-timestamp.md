# Reverse Engineering Timestamp

## Run Record

- Date: 2026-12-11
- Commit: c4b3d80c30afe32e5409a54123b1965c22787aa5

Varredura focada para o intent `261211-canvas-charts`, profundidade Standard, feita só por leitura de arquivos (nenhum
teste, build ou programa do projeto executado). Ela mescla na base de conhecimento existente, que estava desatualizada:
os caminhos analisados da construção de 2026-12-10 (`apps/web/` e `apps/admin/`, commit `6dab7e7`, intent
`261210-restyle-v2`) mudaram depois, com a construção desse intent. A prosa anterior foi preservada; as seções novas
"2026-12-11" descrevem a área das séries para os gráficos do canvas.

Área analisada a fundo nesta execução: no backend, o módulo `pnl` (pico de patrimônio, marcação, P&L de período, visão
por modo, janelas e rotas), a leitura pública do `ledger` (`LedgerReadModel` e as consultas da implementação), os
módulos `marketdata` (leitura C11, armazenamento das amostras, janela, limpeza, coleta e limites da CoinGecko) e
`scanner`, as migrações e os contratos OpenAPI; no `apps/web`, as features `dashboard` e `scanner`; o cenário de carga
`pnl-by-mode` e o workflow `load-test`. Percorridos sem leitura a fundo: os demais arquivos do `ledger`, a feature `pnl`
do web, os demais cenários de carga, as regras ArchUnit (lidas como contexto), trechos do `application.yml`, do
`application-worker.yml` e do registro de rotas. Ficaram fora, sem abrir: `node_modules/`, `.next/`, `coverage/`,
`target/` e a instalação do AI-DLC (`.claude/`, `aidlc/` e as demais pastas de ferramentas).

Os caminhos analisados a fundo nas execuções anteriores não foram reverificados nesta e passam para a lista superficial,
ao lado da lista superficial anterior.

A cobertura detalhada está no handoff
`aidlc/spaces/default/intents/261211-canvas-charts/inception/reverse-engineering/developer-scan.md`. A profundidade de
cada componente está em [component-inventory.md](component-inventory.md).

## Scope of Analysis

```yaml
scope_version: 1
kind: partial
intent: 261211-canvas-charts
fingerprint: 590acacb19f1d96fb9e2aed8fa0127793fd4ef84
analyzed:
  paths:
    - apps/api/src/main/java/com/memetrade/pnl/
    - apps/api/src/main/java/com/memetrade/ledger/api/LedgerReadModel.java
    - apps/api/src/main/java/com/memetrade/ledger/infra/LedgerReadModelImpl.java
    - apps/api/src/main/java/com/memetrade/marketdata/
    - apps/api/src/main/java/com/memetrade/scanner/
    - apps/api/src/main/resources/db/changelog/
    - apps/api/openapi/
    - apps/web/src/features/dashboard/
    - apps/web/src/features/scanner/
    - scripts/load/pnl-by-mode.mjs
    - .github/workflows/load-test.yml
  components:
    - pnl
    - ledger
    - marketdata
    - scanner
    - db-migrations
    - openapi-contracts
    - web-dashboard
    - web-scanner
    - load-scenarios
shallow:
  paths:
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
    - apps/web/e2e/
    - infra/postgres/
    - README.md
    - PromptInicial.txt
    - apps/web/e2e/real-swap/
    - apps/web/src/features/pnl/
    - apps/web/src/app/real/
    - apps/web/src/lib/api/
    - apps/web/src/features/
```
