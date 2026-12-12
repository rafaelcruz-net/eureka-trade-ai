# Varredura de código do desenvolvedor — 261211-canvas-charts

Repositório `eureka-trader-ai`, commit `c4b3d80c30afe32e5409a54123b1965c22787aa5`, 2026-12-11. Varredura focada,
profundidade Standard, feita só por leitura de arquivos: nenhum teste, build ou programa do projeto foi executado.

## Developer Code Scan Results

### Scan Coverage
- **Analyzed deeply**:
  - `apps/api/src/main/java/com/memetrade/pnl/` (pico de patrimônio, marcação, P&L de período, visão por modo, janelas,
    rotas `PnlController` e `RealPnlController`)
  - `apps/api/src/main/java/com/memetrade/ledger/api/LedgerReadModel.java`
  - `apps/api/src/main/java/com/memetrade/ledger/infra/LedgerReadModelImpl.java` (consultas)
  - `apps/api/src/main/java/com/memetrade/marketdata/` (C11 `MarketDataQuery`, `PriceVolumeWindow`, `JdbcMarketStore`,
    `JdbcMarketDataQuery.window`, `MarketHistoryCleanup`, `MarketCollectorJob`, `CoinGeckoProperties`,
    `CoinGeckoAdapter`, `CoinGeckoCollectorJob`, `MarketTokenResolvedRefresher`, papéis de processo)
  - `apps/api/src/main/java/com/memetrade/scanner/` (todos os 15 arquivos)
  - `apps/api/src/main/resources/db/changelog/` (lista dos 34 changesets; DDL de `observation_sample`, `equity_peak`,
    `shedlock`, `market_token_resolved`; padrões de papéis de retenção)
  - `apps/api/openapi/` (contagem de operações e busca por esquemas de série)
  - `apps/web/src/features/dashboard/` (tela, `DashboardModeCards`, carregador, ações do redutor, layout)
  - `apps/web/src/features/scanner/` (tela, tabela, painel de avaliação)
  - `scripts/load/pnl-by-mode.mjs` (portões, leituras, usuários)
  - `.github/workflows/load-test.yml`
- **Skimmed only**:
  - `apps/api/src/main/java/com/memetrade/ledger/` (demais arquivos: só nomes e tamanhos)
  - `apps/web/src/features/pnl/` (nomes, tamanhos e cabeçalho de `PnlScreen.tsx`)
  - `scripts/load/` (demais cenários: nomes; `load-test.mjs` por busca de texto)
  - `apps/api/src/test/java/com/memetrade/architecture/` (contexto: `ArchitectureTest`,
    `NeverSumModesArchitectureTest`, `PnlViewsArchitectureTest`, `ModeBoundaryArchitectureTest`)
  - `apps/api/src/main/resources/application.yml`, `application-worker.yml`, `tenancy/route-registry.yml` (trechos
    de agendamento, mercado, ledger e rotas)
  - `apps/web/package.json` (lista de dependências)
- **Left out**:
  - `node_modules/`, `.next/`, `coverage/`, `target/` (não abertos)
  - a instalação do AI-DLC (`.claude/`, `aidlc/` e demais pastas de ferramentas)

### Packages Found
- `com.memetrade.pnl` — módulo Spring — Java 21 — P&L PAPER e REAL, pico de patrimônio, marcação, reconciliação, visão
  por modo
- `com.memetrade.ledger` — módulo Spring — Java 21 — execução e ledger PAPER, ledger REAL, leitura pública
  `LedgerReadModel`
- `com.memetrade.marketdata` — módulo Spring — Java 21 — coleta das fontes (simuladas e CoinGecko), histórico de 5 min,
  leitura C11, limpeza horária
- `com.memetrade.scanner` — módulo Spring — Java 21 — lista do scanner e detalhe da avaliação
- `apps/web/src/features/dashboard`, `scanner`, `pnl` — features Next.js — TypeScript — painel, scanner e P&L

### Build System
- **Type**: Maven (wrapper) no `apps/api`; pnpm no `apps/web`
- **Config Files**: `apps/api/pom.xml`, `apps/web/package.json`, `db.changelog-master.yaml` (Liquibase, 34 changesets
  SQL)
- **Build Dependencies**: `pnl` → `ledger.api` (`LedgerReadModel`), `marketdata.api` (`MarketDataQuery`); `scanner` →
  `marketdata.api` (`MarketListingQuery`), `riskassessment.api`; web → tipos gerados do `openapi-guest.yaml`

### APIs Discovered
- REST convidado — `apps/api/openapi/openapi-guest.yaml` — 69 operações; nenhuma devolve série temporal (busca por
  `series`, `history`, `chart`, `change24` sem resultado)
- REST administração — `apps/api/openapi/openapi-admin.yaml` — 42 operações
- Rotas da área: `GET /api/v1/pnl`, `/pnl/by-mode`, `/pnl/compare`, `/bots/{botId}/pnl/lines`, `/real/pnl`,
  `/reconciliation`, `POST /reconciliation/run`, `GET /api/v1/scanner/tokens`, `/tokens/{chain}/{mint}/assessment`
- Interface interna C11 `MarketDataQuery.window(token, length)`: preço e volume por balde de 5 min, até 24 h; único
  chamador é `bots.worker.CycleMarketReader`

### Frameworks & Libraries
- Spring Boot (JDBC `JdbcClient`, `@Scheduled`, eventos síncronos) — versão do `pom.xml` (não relida)
- ShedLock (`LockingTaskExecutor`, tabela `shedlock`) — trava única entre instâncias
- Resilience4j — circuito e tentativa da CoinGecko
- Micrometer — métricas dos jobs
- Next.js 15.5.28, React 19.2.9, Tailwind 4.3.5, Radix, `lucide-react` 1.84.0 — sem nenhuma biblioteca de gráfico

### Test Coverage
- **Test Directories**: `apps/api/src/test/java/com/memetrade/{pnl,marketdata,scanner,architecture,...}`; testes Jest
  ao lado dos componentes em `apps/web/src/features/*`; `scripts/load/*.test.mjs`
- **Test Frameworks**: JUnit 5, Testcontainers, ArchUnit; Jest e Testing Library; `node:test`
- **Coverage Config**: presente (JaCoCo 80% e `coverageThreshold.global.lines = 80`)

### Code Quality Indicators
- **Linting**: Spotless (palantir) no backend; ESLint com `react/forbid-dom-props` e `react/forbid-component-props`
  (proíbem `style`) e `react/no-danger` no web
- **CI/CD**: `ci`, `security`, `captures` e `load-test` (manual, 13 cenários, `pnl-by-mode` com limite de 90 min)
- **Documentation**: Javadoc denso que cita BR/NFR/ADR em cada classe da área; comentários de cabeçalho nos
  componentes web

### Technical Debt Signals
- `EquityMarkingJob` (papel API) é disparado pelo evento `MarketCollectionCompleted`, mas a coleta da CoinGecko roda no
  worker: com a fonte real, o evento não chega ao processo da API e a marcação acontece só pelo fallback de 60 s
  (`EquityMarkingJob.java`, `CoinGeckoCollectorJob.java:21`).
- `equity_peak` guarda só o último patrimônio e o pico por bot, sem histórico (`0008-ledger-pnl.sql:206`).
- `MarketDataQuery.window` corta em 24 h (`JdbcMarketDataQuery.java:262`) porque `MarketHistoryCleanup` apaga as
  amostras com mais de 24 h toda hora (`MarketHistoryCleanup.java`, `RETENTION = 24 h`).
- O pool de agendamento é contado à mão, um thread por método `@Scheduled` (`application.yml` linha 29, 23 na API, guarda
  mínima 22; `application-worker.yml`, 31, guarda 31 a 33).
- `PnlModeBlock.tsx` (951 linhas) e `RealPnlEngine.java` (1225) seguem como os maiores arquivos da área.

## Handoff Summary
- **Intent-relevant finding**: nada no código guarda série: `equity_peak` tem uma linha por bot com `last_equity` e
  `peak_equity` (`0008-ledger-pnl.sql:206-216`), e `observation_sample` guarda preço por fonte em baldes de 5 min só por
  24 h (`0006-discovery.sql:43-69`, `MarketHistoryCleanup.RETENTION`). A conta PAPER é por bot (`paper_account.bot_id`),
  então "série por conta" é série por bot; o painel mostra o P&L PAPER somado dos bots PAPER da pessoa, nunca com o REAL.
  O patrimônio vem de `EquityPeakUpdater.equityNow` (saldo mais valor líquido de saída) e fica vazio quando qualquer
  posição não tem preço confiável; isso precisa virar lacuna na série, nunca zero. Os modelos a seguir já existem:
  ShedLock por job, transação por conta com `lock_timeout` de 1 s, limpeza em lotes de 10 000 com uma transação por lote.
- **Risks / follow-up**: (1) job novo na API ou no worker exige subir o pool de agendamento e a `RuntimeSettingsGuard`,
  e registrar o job e as rotas novas em `tenancy/route-registry.yml` (rota de cliente com `negativeTest`); (2) as regras
  ArchUnit do `pnl` (`NeverSumModesArchitectureTest`: listas fechadas de tipos PAPER, REAL e neutros em `pnl.api` e
  `ModePnlDtos`; só `pnl.modeview` vê os dois modos; `pnl` lê o ledger só por `LedgerReadModel`) e o relógio injetável
  valem para o código novo; (3) o web não tem biblioteca de gráfico, a lista de dependências é fechada
  (`real-lint.test.ts`) e a CSP estrita com o ESLint proíbe `style`: o gráfico precisa ser SVG com classes do tema ou
  exige decisão registrada do fundador; (4) as rotas novas são leitura do servidor no P&L: pelo `team.md` uma
  implantação com elas pede um run verde do `load-test`, e o cenário `pnl-by-mode` (20 pessoas, 9 leituras, p95 ≤ 1 s)
  é o lugar natural para elas, mas mudar `load-test.yml` é com o fundador; (5) a tabela horária de preço não precisa de
  chamada nova à CoinGecko (250 chamadas por minuto, 450 000 por mês) porque pode ser derivada das amostras de 5 min
  antes da limpeza de 24 h; (6) o scanner atualiza a cada 15 s e não tem campo de variação em 24 h (`ScannerRow`).
