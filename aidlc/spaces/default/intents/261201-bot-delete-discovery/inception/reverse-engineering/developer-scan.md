# Varredura de código do desenvolvedor — 261201-bot-delete-discovery

Varredura focada, profundidade Standard, feita só por leitura (nenhum teste, build ou programa do projeto executado),
no commit `d62587071f59d296bfa99ec19f8287c0ccb3200a` (2026-12-01). Ela serve ao intent que pede (1) a exclusão do bot
pela própria pessoa e (2) a descoberta automática (bot sem mint e sem regra, com um filtro padrão ajustável pelo
administrador).

## Developer Code Scan Results

### Scan Coverage
- **Analyzed deeply**:
  - apps/api/src/main/java/com/memetrade/bots/ (estados, máquina de estados, validação BR1.3, comandos, consultas, repositório, `BotDirectoryImpl`, controlador, ciclo e leitura do mercado do worker)
  - apps/api/src/main/java/com/memetrade/decision/ (`SelectionRule`, `TokenSelectionResolver`, motor e repositório por classe)
  - apps/api/src/main/java/com/memetrade/scanner/ (`ScannerService`, `ScannerQueryParser`, controlador)
  - apps/api/src/main/java/com/memetrade/marketdata/ (pacote `api` a fundo: `MarketValue`, `UnknownReason`, `MarketField`, `MarketListingQuery`, `WatchedTokens`; `infra/coingecko` pelo cabeçalho)
  - apps/api/src/main/java/com/memetrade/riskcontrol/ (`api` e a lista de bloqueio REAL em `real/`: `RealRiskGate`, `JdbcRealRiskStore`, `RealRiskPolicy`, `RealRiskAudit`)
  - apps/api/src/main/java/com/memetrade/pnl/ (`api` do diretório de bots C8, `BotEntry`, `BotPnlStatus`, `PaperModeBlockReader`, `RealBotPnl`, `RealBotHoldings`, `PnlController` e o caminho do 404)
  - apps/api/src/main/java/com/memetrade/administration/ (kill switch, estado do sistema, `RealAdminController` com `token-blocks`)
  - apps/api/openapi/ (`openapi-guest.yaml` e `openapi-admin.yaml`: contagem de operações e rotas de bots, P&L, scanner e administração REAL)
  - apps/web/src/features/bots/ (lista, criação, assistente, passo do modo, validação, estados e comandos válidos)
  - apps/web/src/app/bots/ (páginas finas)
  - apps/admin/src/features/ (estrutura por feature; `real/screens/RealTokensScreen`, `layout/AdminLayout`)
  - apps/admin/src/app/ (rotas do admin, inclusive `/real/*`)
- **Skimmed only**:
  - apps/api/src/main/java/com/memetrade/ledger/ (nomes de arquivos; o modelo append-only vem das migrações e da base anterior)
  - apps/api/src/main/java/com/memetrade/audit/ (`AuditActions` e o validador do formato da ação; o resto pelos nomes)
  - apps/api/src/main/resources/db/changelog/changes/ (`0008`, `0009`, `0010`, `0016`, `0019`: tabela `bot`, chaves estrangeiras e gatilhos)
  - infra/postgres/bootstrap/ (privilégios padrão do login de aplicação)
  - apps/api/src/test/java/com/memetrade/ (contagens de testes por módulo e nomes das regras ArchUnit)
- **Left out**:
  - node_modules/, .next/, target/, coverage/ e relatórios de teste (saídas de build e dependências)
  - os tipos gerados `schema.d.ts` dos dois apps
  - .claude/, .codex/, .agents/, aidlc/, apps/web/aidlc/ e as seções do AI-DLC em AGENTS.md e .gitignore (instalação e área de trabalho do AI-DLC)

### Packages Found
- `bots` — módulo de backend — Java — ciclo de vida do bot, assistente, comandos idempotentes, ciclo de 5 min no worker (PAPER e REAL), canal ao vivo; 101 arquivos, 9.746 linhas
- `decision` — módulo de backend — Java — motor de decisão puro, regras de seleção e resolução dos tokens do ciclo; 24 arquivos, 1.709 linhas
- `scanner` — módulo de backend — Java — lista do scanner com filtros, ordenação, cursor e `unknown`; 15 arquivos, 1.319 linhas
- `marketdata` — módulo de backend — Java — fontes simuladas e CoinGecko, valores `Known`/`Unknown`, listagem; 63 arquivos, 6.025 linhas
- `riskcontrol` — módulo de backend — Java — barreira PAPER (C14) e REAL (M5), lista de bloqueio de tokens REAL; 84 arquivos, 7.245 linhas
- `pnl` — módulo de backend — Java — P&L PAPER e REAL por bot e por modo, diretório de bots C8, reconciliação; 97 arquivos, 10.431 linhas
- `ledger` — módulo de backend — Java — ledger PAPER e REAL append-only; 70 arquivos, 7.046 linhas (só percorrido)
- `audit` — módulo de backend — Java — saída e trilha de auditoria; 58 arquivos, 3.993 linhas (só percorrido)
- `administration` — módulo de backend — Java — kill switch, estado do sistema, rotas da administração REAL; 25 arquivos, 2.909 linhas
- `apps/web` `features/bots` + `app/bots` — frontend — TypeScript/React — telas de bots do convidado; 32 arquivos
- `apps/admin` `features` + `app` — frontend — TypeScript/React — app do administrador; 93 arquivos

### Build System
- **Type**: Maven (wrapper) no backend; pnpm nos apps web (não relidos nesta execução)
- **Config Files**: `apps/api/pom.xml`, `apps/web/package.json`, `apps/admin/package.json` (não relidos)
- **Build Dependencies**: `bots` → `decision.domain`/`decision.infra`, `pnl.api` (implementa `BotDirectory`), `ledger.api`, `riskcontrol.api`, `marketdata.api`, `realexecution.api`, `botwallet.api`, `identity.api`, `audit.api`; `pnl` → `realexecution.api`, `ledger.api` (nunca `bots.api`); `administration` → `botwallet.api`, `riskcontrol.api`, `bots.api`

### APIs Discovered
- REST (OpenAPI guest) — `apps/api/openapi/openapi-guest.yaml` — 61 operações; bots: `listBots`, `createBot`, `getRealEligibility`, `getBot`, `saveBotDraft`, `runBotCommand` (`start`, `pause`, `resume`, `stop`), `changeBotLimits`, `listBotDecisions`, `listBotRejections`, `listBotTrades`, `getBotDayUsage`, `listBotPnlLines`; P&L: `/api/v1/pnl`, `/pnl/by-mode`, `/pnl/compare`; nenhuma rota DELETE de bot
- REST (OpenAPI admin) — `apps/api/openapi/openapi-admin.yaml` — 38 operações; `/api/v1/admin/real/token-blocks` (GET, POST) e `/token-blocks/{mint}` (DELETE); nenhuma rota de filtro padrão do scanner ou de configuração de descoberta
- Interface Java — `pnl.api.BotDirectory` (C8) — 3 métodos (`botsOf`, `botOf`, `ownedByAnotherTenant`)
- Interface Java — `marketdata.api.MarketListingQuery` — `list`, `sources`
- Interface Java — `riskcontrol.api.RealRiskGate` — `evaluate`, `handOver`, `blockToken`, `unblockToken`, `blockedTokens`

### Frameworks & Libraries
- Spring Boot — 3.5.16 (base anterior, não relida) — API e worker
- Next.js / React — 15.5.28 / 19.2.9 (base anterior, não relida) — apps web
- Liquibase — gerenciado pelo Boot — migrações `0001` a `0027`

### Test Coverage
- **Test Directories**: `apps/api/src/test/java/com/memetrade/<módulo>/` (bots 23 Test e 50 IT; decision 6 e 0; scanner 5 e 4; marketdata 22 e 9; riskcontrol 21 e 27; pnl 35 e 42; ledger 12 e 21; audit 17 e 17; administration 2 e 10), `architecture/` (21 classes ArchUnit e pacotes `othertenant`, `neversum`, `ownquantity`, `clientip`); Jest ao lado do código em `features/bots` (9 arquivos de teste) e no admin (16)
- **Test Frameworks**: JUnit 5, Testcontainers, ArchUnit; Jest + Testing Library
- **Coverage Config**: present (JaCoCo 80% e Jest `coverageThreshold`, base anterior)

### Code Quality Indicators
- **Linting**: Spotless (palantir) no backend; ESLint/Prettier nos apps; `real-lint.test.ts` no admin
- **CI/CD**: `.github/workflows/` não relido nesta execução (base anterior)
- **Documentation**: Javadoc de abertura em todas as classes lidas, citando BR/NFR/Unit; nenhum `TODO`/`FIXME` nos caminhos focados; 3 `@SuppressWarnings`

### Technical Debt Signals
- A regra BR1.3 (pelo menos um token ou uma regra) existe em três lugares: `BotConfigValidator.selection` (passo 1), `BotCommandService.validate` (`bot.selection().isEmpty()`, passo 3) e `apps/web/src/features/bots/validation.ts` + `BotWizard.tsx` (`selectionEmpty`).
- O 404 de bot de outra pessoa nas rotas de `bots` (`BotWebErrors.notFound`) não audita a tentativa; só o `PnlController.refuseNotFound` consulta `ownedByAnotherTenant` e grava `TENANT_MISMATCH`.
- `bot.mode` continua com `CHECK (mode = 'PAPER')` (0010) enquanto `BotSummaryView.mode` devolve `market` (marcado como obsoleto no contrato).
- Arquivos grandes: `RealPnlEngine` (1.225 linhas), `JdbcRealLedger` (1.023), `RealBotPnl` (763), `CycleRunner` (678), `JdbcBotRepository` (656), `CoinGeckoAdapter` (634), `BotCommandService` (630).
- Nenhuma configuração de negócio ajustável pelo administrador em tabela (o filtro padrão do scanner não tem lugar); `RiskWeightAdministration` continua sem rota.

## Handoff Summary
- **Intent-relevant finding**: (a) não existe exclusão de bot: nenhum `DELETE` em `bot`, nenhuma coluna `deleted_at`, nenhuma rota DELETE em `openapi-guest.yaml`; `bot` é referenciado por FK em `bot_limits_version` (imutável por gatilho), `bot_cycle`, `bot_holding` e `decision` (`0010-bots-decision.sql` linhas 101, 128, 153, 179) e por `bot_id` sem FK em `paper_account`/`paper_order`/`fill`/`ledger_entry`/`position`/`pnl_daily` (0008), `order_evaluation`/`order_rejection` (0009) e `real_decision_request`/`real_order` (0019); o ledger PAPER e o REAL recusam UPDATE/DELETE por gatilho, então apagar um bot com histórico é impossível sem violar o append-only — só um rascunho (DRAFT/VALIDATED) não tem linhas nessas tabelas, além de `bot_limits_version` de um VALIDATED PAPER (gatilho `bot_limits_version_immutable` também recusa DELETE). (b) BR1.3 bloqueia a seleção vazia em `bots/domain/BotConfigValidator.java:68-73` e de novo em `bots/application/BotCommandService.java:492-495`; o ciclo só lê o scanner quando há regras (`bots/worker/CycleMarketReader.java:57-59`) e `decision/domain/TokenSelectionResolver.java` já limita a 10 tokens, ordena por liquidez e exclui campo `UNKNOWN`. (c) O diretório de bots do P&L (`bots/infra/JdbcBotRepository.java:65-85`) inclui STOPPED como `REMOVED` e exclui DRAFT/VALIDATED: um bot "excluído" que continua STOPPED mantém o P&L.
- **Risks / follow-up**: preservar ledger append-only (gatilhos de 0008 e 0016) e o P&L por bot reconciliável (`RealBotPnl`, `PaperModeBlockReader` leem o diretório C8); a nova operação idempotente exige entrada no enum fechado `IdempotentOperation` do `identity` (não relido); o 404 de outra conta precisa seguir o padrão do `PnlController.refuseNotFound` (ArchUnit `ONLY_THE_404_PATH_ASKS_OTHER_TENANTS` restringe quem chama `ownedByAnotherTenant`, então um novo chamador exige mudar a regra e a exceção registrada no `team.md`); um bot REAL STOPPED pode ainda ter quantidade própria na carteira compartilhada (`pnl.api.RealBotHoldings`, flag `memetrade.real.own-quantity-sell` desligada por padrão); a lista de bloqueio REAL (`real_blocked_token`, global) só barra compras REAL na barreira, não a seleção do ciclo nem o scanner; o filtro padrão do administrador não tem tabela, rota, contrato nem tela hoje; o ciclo lê só uma página de 100 tokens por liquidez (`LISTING_PAGE`).
