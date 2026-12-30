# Estrutura do código — eureka-trader-ai

Responsabilidade de cada componente em [component-inventory.md](component-inventory.md); dependências em
[dependencies.md](dependencies.md); rotas e contratos em [api-documentation.md](api-documentation.md).

## Layout do repositório

```text
./
├── apps/
│   ├── api/                      Spring Boot (Maven, um artefato memetrade-api)
│   │   ├── openapi/              openapi-guest.yaml, openapi-admin.yaml (gerados do código, versionados)
│   │   ├── src/main/java/com/memetrade/<módulo>/{api,domain,infra,web,application,worker,loadtest}
│   │   ├── src/main/resources/   application*.yml, db/changelog (15 migrações), terms/v1 e v2,
│   │   │                         tenancy/route-registry.yml, logback-spring.xml
│   │   ├── src/test/java/com/memetrade/<módulo e transversais>
│   │   ├── src/test/resources/   fixtures de mercado gravadas, changelogs parciais, termos de teste
│   │   ├── pom.xml, mvnw, .mvn/, Dockerfile
│   ├── web/                      Next.js do convidado (App Router)
│   │   ├── src/app/              rotas: / (painel), entrar, convite, conta, scanner, bots, pnl, termos,
│   │   │                         privacidade, novo-aceite, api/health
│   │   ├── src/features/         auth, account, bots, dashboard, scanner, pnl, legal, reacceptance,
│   │   │                         data-requests, feedback
│   │   ├── src/components/shell, src/lib/{api,auth,format,i18n,theme}, src/content, src/middleware.ts
│   │   ├── e2e/                  specs Playwright por Unit e suporte (carteira de teste, leitura da trilha)
│   │   └── scripts/              check-api-types.mjs, guest-bundle-test.mjs
│   └── admin/                    Next.js do administrador
│       ├── src/app/              rotas: / (estado), convites, feedback, kill-switch, pedidos, privacidade, termos
│       ├── src/features/         auth, status, invites, killswitch, feedback, data-requests, accounts, legal, layout
│       └── scripts/check-api-types.mjs
├── infra/
│   ├── docker-compose.test.yml   sobreposição do perfil test (smoke, e2e, carga)
│   └── postgres/{bootstrap,init} logins e papéis de grupo
├── scripts/                      verify.sh, setup.sh, load-test.sh, perf-audit.sh, load/*.mjs
├── security/exceptions.yml       exceções versionadas das varreduras
├── docs/{adr,api,privacy,perf}   ADRs, anexos de contrato, retenção; perf são relatórios gerados
├── .github/                      workflows ci, security, load-test; dependabot
├── .githooks/pre-commit          Gitleaks
├── docker-compose.yml, .env.example, .editorconfig, .gitattributes, .nvmrc, .gitleaks.toml
└── PRD_MemeTrade_Analytics_v1.3_SaaS.md, PromptInicial.txt, README.md
```

O layout dos dois frontends acima é o de 2026-11-13; o atual está em
[Frontends em 2026-12-06](#frontends-em-2026-12-06).
O de 2026-12-10, depois do redesenho, está em [Frontends em 2026-12-10](#frontends-em-2026-12-10).

## Organização do backend

Organizado **por módulo de negócio**, não por camada técnica global. Contagem de arquivos de produção por módulo e
subpacote (commit de referência):

| Módulo | api | domain | application | infra | web | worker | loadtest | Linhas |
|---|---|---|---|---|---|---|---|---|
| `shared` | — | — | — | `clock`, `config`, `error`, `health`, `logging`, `retention`, `wallet`, `web` (33 arquivos) | | | | 1.823 |
| `identity` | 23 | 79 (em `account`, `anonymization`, `idempotency`, `invite`, `legal`, `login`, `person`, `purge`, `ratelimit`, `session`, `signature`, `terms`) | — | 50 | 29 | — | — | 11.839 |
| `audit` | 7 | 14 | — | 30 | 2 | — | — | 3.445 |
| `marketdata` | 17 | 11 | — | 16 (com `infra/simulated`) | — | — | — | 3.211 |
| `scanner` | — | 7 | — | 3 | 5 | — | — | 1.259 |
| `riskassessment` | 15 | 10 | — | 8 | — | — | — | 1.819 |
| `riskcontrol` | 9 | 16 | — | 15 | 2 | — | 4 | 3.622 |
| `bots` (2026-11-21) | 7 | 16 | 11 | 10 | 7 | 14 | 2 | 7.478 |
| `decision` | — | 21 | — | 2 | — | — | — | 1.589 |
| `ledger` (2026-11-21) | 17 | 13 | 8 | 9 | 2 | — | 5 | 5.433 |
| `pnl` (2026-11-21) | 2 | 5 | 7 | 5 | 5 (+ `real`: 1) | — | — | 2.323 |
| `realexecution` (2026-11-21) | 10 | 17 (com `domain/solana`: 10) | — | 27 (com `infra/jupiter`: 2) | 2 | — | — | 6.310 |
| `realexits` (2026-11-21) | 1 | 12 | 7 | 11 | 2 (+ `fiscal`: 9) | — | — | 4.112 |
| `administration` | 1 | 8 | — | 9 | 4 | — | — | 2.135 |
| `feedback` | 2 | 5 | — | 10 | 3 | — | — | 1.220 |
| `privacy` | — | 39 (em `anonymization`, `purge`, `request` e catálogo de retenção) | — | 26 | 5 | — | 1 | 6.298 |
| `ops` | `HealthProbe`, `MigrationRunner` | | | | | | | 83 |

`decision` não tem pacote `api`: o módulo `bots` importa diretamente `decision.domain` e `decision.infra`
(`BotsArchitectureTest` trata os dois como uma unidade).

As linhas marcadas com 2026-11-21 foram recontadas nesta varredura focada (arquivos `.java` de produção por
subpacote). As demais são do commit de 2026-11-13; os módulos `botwallet` (com `api`, `application`, `domain`, `infra`,
`web`) e `riskcontrol/real` existem hoje e não foram contados, e o app `apps/txsigner` também ficou fora desta execução.

### Arquivos-chave da área de P&L e REAL (2026-11-21)

| Módulo | Arquivo | Papel |
|---|---|---|
| `pnl` | `real/RealPnlCalculator.java` | Cálculo puro do P&L REAL por custo médio por mint, em `long` |
| `pnl` | `application/RealPnlService.java` | Monta os fills a partir de `RealExecutionPort.settledOrders` e os preços em lamports |
| `pnl` | `web/RealPnlController.java` | `GET /api/v1/real/pnl` |
| `pnl` | `application/PnlQueryService.java`, `domain/PnlCalculator.java`, `web/PnlController.java` | P&L PAPER por período, com `botId` opcional |
| `ledger` | `api/RealLedger.java`, `infra/JdbcRealLedger.java` | M2: gravação e leituras do ledger REAL por carteira do bot |
| `ledger` | `domain/RealPositions.java`, `domain/RealBalances.java`, `domain/RealEntryRules.java` | Posições por custo médio, saldo e convenção de sinal do REAL |
| `ledger` | `domain/PositionAccounting.java`, `application/FillRecorder.java` | Custo médio PAPER por bot no momento do fill |
| `realexecution` | `api/RealExecutionPort.java`, `api/RealOrderView.java`, `api/RealDecision.java` | M6 e as visões públicas das ordens |
| `realexecution` | `infra/JdbcRealExecutionStore.java` (762 linhas) | Tabelas `real_decision_request`, `real_order`, `real_liquidation` |
| `realexecution` | `infra/OrderDriver.java`, `infra/OrderSettlement.java`, `infra/RealOrderLedger.java`, `domain/RealLedgerEntries.java` | Máquina de passos da ordem e os lançamentos `order:<id>` |
| `realexecution` | `infra/LiquidationService.java`, `infra/LiquidationJob.java` | "Vender tudo e sacar" |
| `realexits` | `application/ConditionalService.java`, `application/FillPosting.java`, `infra/ConditionalReadJob.java` | Condicionais e a gravação da venda condicional no ledger REAL |
| `realexits` | `fiscal/*` | Exportação fiscal CSV pelo `RealLedger.streamEntries` |
| `bots` | `worker/RealCycle.java`, `application/RealDecisionStep.java`, `domain/RealSizing.java` | Ramo REAL do ciclo |
| `bots` | `domain/BotMarket.java`, `application/RealBotOwnershipImpl.java` | Modo do bot e posse para o M6 |

## Classificação dos arquivos

| Categoria | Onde | Exemplos |
|---|---|---|
| Modelo / entidade | `*/domain`, `*/api` (records) | `Bot`, `BotLimits`, `MarketValue`, `DecisionOutcome`, `FillQuote`, `KillSwitchSnapshot`, `DataSubjectRequest` |
| Controlador | `*/web` | `BotController`, `LedgerController`, `PnlController`, `ScannerController`, `AdminKillSwitchController`, `AuthController` |
| Serviço / caso de uso | `*/application`, `*/domain` | `BotCommandService`, `PaperExecutionImpl`, `OrderGateService`, `KillSwitchService`, `AnonymizationService` |
| Repositório | `*/infra/Jdbc*` | `JdbcLedgerRepository`, `JdbcBotRepository`, `JdbcMarketStore`, `JdbcKillSwitchStore` |
| Utilitário | `shared/*`, `*/domain` puros | `KeysetCursor`, `WalletAddress`, `Scales`, `Numbers`, `Base58`, `Digests` |
| Configuração | `*/infra/*Config`, `*Properties`, `application*.yml` | `MarketDataConfig`, `LedgerProperties`, `RuntimeSettingsGuard` |
| Middleware (filtros) | `shared/web`, `identity/web` | `CorrelationIdFilter`, `SecurityHeadersFilter`, `ModeGuardFilter`, `AuthenticationFilter`, `IdempotencyKeyFilter`, `TermsReacceptanceFilter`, `AdminRouteFilter` |
| Jobs | `*/infra/*Job`, `bots/worker` | `MarketCollectorJob`, `EquityMarkingJob`, `ReconciliationJob`, `SlotDispatcher`, `MidnightJob`, `KillSwitchReconciler` |
| Migração | `src/main/resources/db/changelog/changes/` | `0001-identity.sql` a `0015-anonymization.sql` |
| Teste | `src/test/java` | 169 `*Test`, 170 `*IT`, 54 de suporte (detalhe em [code-quality-assessment.md](code-quality-assessment.md#testes)) |
| Estático | `src/main/resources/terms/`, `apps/*/src/app/globals.css` | termos v1 e v2, aviso de risco, tabela de retenção |

## Padrões de código

- **Tipos selados para resultados e ausência**: `MarketValue` (`Known` | `Unknown`), `GateResult` (`Approved` |
  `Rejected`), `ExecutionResult` (`Filled` | `NotFilled` | `Duplicate` | `Conflict`), `FundResult`, `CloseResult`,
  `FactorValue`. Recusas de domínio são resultados, não exceções; só falhas técnicas lançam.
- **Domínio puro**: `FillCalculator`, `LimitChecks`, `SlippageEstimate`, `DecisionEngine`, `BotStateMachine`,
  `PnlCalculator`, `RiskCalculator` não leem relógio nem banco; o instante entra como argumento.
- **Aritmética decimal com escalas fixas**: USDC 6 casas, preço unitário 12, percentuais 4, `HALF_EVEN`; quantidades
  truncadas para as casas do mint; nunca ponto flutuante.
- **Transações explícitas**: `TransactionTemplate` com isolamento e propagação declarados no ciclo; `SET LOCAL
  lock_timeout` e `statement_timeout`; `Propagation.MANDATORY` nos contratos chamados de dentro do ciclo; ordem global
  de travas (`bots/infra/LockOrder`).
- **Idempotência**: chave por operação (`order:<decisionId>`, `fund:<botId>`, `close:<botId>`) e digest SHA-256 do
  conteúdo; mesma chave e conteúdo devolve o resultado gravado, conteúdo diferente devolve conflito.
- **Execução única de jobs**: ShedLock com nome por job (`market-collect-<fonte>`, `bots-slot-dispatch`,
  `pnl-equity-marking`, `pnl-reconciliation`).
- **Processo por anotação**: `@ProcessRole(API | WORKER)` em todo bean que roda sozinho.
- **Configuração validada na subida**: `*Properties` recusam valores fora de faixa citando a variável, nunca o valor.
- **Logs e métricas sem dado pessoal**: rótulos só de listas fechadas; carteira mascarada; correlação por `cycleId` ou
  `correlationId`.
- **REAL em inteiros (2026-11-21)**: lamports e unidades base em `long` com `Math.addExact`/`subtractExact`, frações
  por `BigInteger` (`ceilShare` no P&L, divisão para baixo nas posições); preços em `BigDecimal` com 18 casas para baixo;
  nunca ponto flutuante.
- **Inversão de dependência para o REAL (2026-11-21)**: o `realexecution` declara `PositionExitGuard` e
  `RealExitChanges` e o `realexits` as implementa, com implementação vazia quando o módulo está desligado; nenhum módulo
  importa `realexits`.
- **Lançamentos REAL com referência e chave estáveis (2026-11-21)**: `order:<realOrderId>` com chave
  `<realOrderId>:<KIND>`; `conditional:<id>` com chave `cond:<assinatura>:fill` e `:fee`; o mesmo fato nunca entra duas
  vezes.
- **Máquinas de estado com compare-and-set (2026-11-21)**: `RealOrderStateMachine` e `ConditionalStateMachine`, com
  transição gravada só quando o estado de origem confere.

## Organização dos frontends

- **App Router** com uma pasta por rota em português (`/entrar`, `/convite/[codigo]`, `/conta`, `/scanner`, `/bots`,
  `/bots/new`, `/bots/[botId]`, `/pnl`, `/termos`, `/privacidade`, `/novo-aceite`; no admin `/convites`, `/feedback`,
  `/kill-switch`, `/pedidos`, `/pedidos/[id]`, `/pedidos/novo`, `/privacidade`, `/termos`).
- **Por feature** em `src/features/<feature>` com tela, estado, mensagens e testes lado a lado.
- **Cliente de API tipado** em `src/lib/api` (`client.ts`, `guest-api.ts` ou `admin-api.ts`) sobre `schema.d.ts`
  gerado do OpenAPI; token em memória (`src/lib/auth/token-store.ts`).
- **Carteira** em `src/features/auth/wallets.ts`: Wallet Standard com `standard:connect` e `solana:signMessage`; o app
  só vê o endereço público e a assinatura. Não há `signTransaction` nem `signAndSendTransaction`.
- **Segurança no servidor Next**: `middleware.ts` gera CSP com nonce por requisição, `connect-src` só para o próprio
  app e a origem da API, `frame-ancestors 'none'` e `no-store` nas páginas privadas.
- **Textos de interface** em pt-BR em `src/lib/i18n/messages.ts` e `messages.ts` por feature; termos proibidos de
  promessa de lucro em `src/content/prohibited-terms.json` (com teste).

### Features analisadas em 2026-11-21

- **`src/features/bots`** (16 arquivos, 3 testes): `BotList`, `BotCreate`, `BotWizard`, `BotDetail`, `LimitFields`,
  `Dialog`, `states.ts`, `validation.ts`, `decimal.ts`, `messages.ts`. Todos os textos dizem "PAPER" ("Bots PAPER",
  "Iniciar bot PAPER"); `BotCreate` chama `api.createBot({ templateId, name })` sem `market`; `BotDetail` busca o P&L do
  bot por `api.getPnl({ from, to, botId })` e mostra as posições abertas com `BotTradesTable` (de `features/pnl`).
- **`src/features/real`** (50 arquivos, 17 testes): `api.ts` (conversão dos DTOs REAL, `realReads`, erros), `money.ts`
  (lamports e unidades base em `bigint`, a exceção nomeada à regra de decimal), `session-real.ts`, `sign-transaction.ts`,
  `conditionals.ts`, `hooks/` (`useLoad`, `useMoneyAction`, `useSigningSession`, `useTracking`), `components/`
  (`RealPnlCard`, `DashboardRealPnl`, `ConditionalDialog`, `ConditionalsTab`, `FiscalExportPanel`, `SigningBanner`,
  `SigningDialog`, `ModeSelector`, `RealBadge` e outros), `screens/` (`OverviewScreen`, `ActivationScreen`,
  `DepositWithdrawScreen`, `ModeScreen`, `OrdersScreen`), `real-lint.test.ts`.
- **`src/features/dashboard`** (28 arquivos, 7 testes): `DashboardScreen` (cartões `BotsCard`, `PnlCard` PAPER e
  `DashboardRealPnl`), `DashboardProvider`, `dashboard-reducer.ts`, `dashboard-loader.ts`, leitor SSE por `fetch`
  (`sse-reader.ts`, `stream-client.ts`), `envelopes.ts` (validação dos eventos; o resumo do bot já traz `market`),
  `lint-rules.test.ts`.
- **`src/app/bots`** (`page.tsx`, `[botId]/page.tsx`, `new/page.tsx`, `new/[botId]/page.tsx`) e **`src/app/pnl`**
  (`page.tsx` que monta `features/pnl/PnlScreen`): páginas finas, com comentários "PAPER beta".
- **Área REAL** em `src/app/real/` (`/real`, `/real/ativacao`, `/real/carteira`, `/real/deposito-saque`, `/real/modo`,
  `/real/ordens`), listada e não lida nesta execução.

## Atualização de 2026-12-01 (intent `261201-bot-delete-discovery`)

Recontagem dos arquivos `.java` de produção por subpacote nos módulos relidos (commit `d625870`):

| Módulo | api | domain | application | infra | web | worker | outros | Linhas |
|---|---|---|---|---|---|---|---|---|
| `bots` | 8 | 26 | 15 | 14 | 7 | 19 | `loadtest` 2 | 9.746 |
| `decision` | — | 21 | — | 3 | — | — | — | 1.709 |
| `scanner` | — | 7 | — | 3 | 5 | — | — | 1.319 |
| `marketdata` | 21 | 11 | — | 31 (com `coingecko` 14 e `simulated` 2) | — | — | — | 6.025 |
| `riskcontrol` | 22 | 16 | — | 15 | 4 | — | `real` 23, `loadtest` 4 | 7.245 |
| `pnl` | 26 | 5 | 23 | 9 | 10 | — | `real` 12, `modeview` 10, `loadtest` 2 | 10.431 |
| `ledger` (percorrido) | 28 | 17 | 8 | 10 | 2 | — | `loadtest` 5 | 7.046 |
| `audit` (percorrido) | 9 | 14 | — | 33 | 2 | — | — | 3.993 |
| `administration` | 1 | 8 | — | 9 | 7 | — | — | 2.909 |

Migrações hoje: `0001-identity.sql` a `0027-real-decision-request-bot-pending-sell-idx.sql`.

### Arquivos-chave da exclusão e da descoberta

| Módulo | Arquivo | Papel |
|---|---|---|
| `bots` | `api/BotState.java`, `api/PauseReason.java`, `domain/BotStatus.java` | Estados e motivos de pausa |
| `bots` | `domain/BotStateMachine.java` | Transições puras; ponto de uma transição nova de exclusão |
| `bots` | `domain/BotConfigValidator.java` (`selection`, linhas 67-86) | BR1.3 no passo 1 |
| `bots` | `domain/TokenSelection.java` | Seleção do bot (10 tokens, 5 regras, `isEmpty`) |
| `bots` | `application/BotCommandService.java` (`validate`, linhas 483-526) | BR1.3 de novo na validação; molde dos comandos idempotentes |
| `bots` | `application/BotQueries.java`, `infra/JdbcBotRepository.java` (`list`, `count`, `directory`, `ownedByAnotherTenant`) | Lista, contagens e diretório C8 |
| `bots` | `application/BotDirectoryImpl.java` | Adaptador do diretório do P&L |
| `bots` | `web/BotController.java`, `web/BotWebErrors.java` | Rotas e o 404 sem auditoria |
| `bots` | `worker/CycleMarketReader.java`, `worker/CycleRunner.java` (resolução, linhas 425-436) | Leitura da listagem só com regras e resolução dos tokens |
| `decision` | `domain/SelectionRule.java`, `domain/TokenSelectionResolver.java` | Regras e resolvedor |
| `marketdata` | `api/MarketListingQuery.java`, `infra/JdbcMarketListingQuery.java` | Listagem do scanner |
| `scanner` | `domain/ScannerService.java`, `domain/ScannerQueryParser.java` | Lista do convidado e filtros |
| `riskcontrol` | `api/RealRiskGate.java`, `real/infra/JdbcRealRiskStore.java`, `real/domain/RealRiskPolicy.java` | Lista de bloqueio REAL |
| `pnl` | `api/BotDirectory.java`, `web/PnlController.java` (`refuseNotFound`) | Diretório e o 404 auditado |
| `administration` | `web/RealAdminController.java`, `web/RealAdminDtos.java` | Molde de rota administrativa idempotente com motivo |
| migração | `0010-bots-decision.sql` | Tabela `bot`, FKs e gatilho `bot_limits_version_immutable` |

### Frontends relidos (2026-12-01)

- **`apps/web/src/features/bots`** (32 arquivos, 9 de teste): `BotList`, `BotModeFilter`, `BotCreate`, `ModeStep`,
  `RealConfirmDialog`, `BotWizard`, `RealBotLimitsStep`, `BotDetail`, `BotsShell`, `Dialog`, `LimitFields`, `states.ts`,
  `validation.ts`, `decimal.ts`, `errors.ts`, `messages.ts`, `mode-messages.ts`, `fixtures.ts`. Os textos "Bots PAPER"
  descritos acima foram trocados pela visão com os dois modos.
- **`apps/web/src/app/bots`**: quatro páginas finas (`/bots`, `/bots/new`, `/bots/new/[botId]`, `/bots/[botId]`).
- **`apps/admin/src/app`**: uma pasta por rota, páginas finas com `AdminShell`; a área REAL tem `/real`,
  `/real/usuarios/[id]`, `/real/tokens`, `/real/kill-switch`, `/real/divergencias`, `/real/restauracao`.
- **`apps/admin/src/features`**: `accounts`, `auth`, `data-requests`, `feedback`, `invites`, `killswitch`, `layout`,
  `legal`, `real` (`components/`, `hooks/`, `screens/`, `money.ts`, `messages.ts`, `real-lint.test.ts`), `status`;
  93 arquivos entre app e features, 16 de teste.

## Frontends em 2026-12-06

Varredura focada do intent `261206-frontend-redesign` (commit `182af9b`); arquivos versionados, sem `schema.d.ts`,
`node_modules/`, `.next/`, `coverage/` e relatórios de teste.

### `apps/web`

```text
apps/web/
├── package.json, pnpm-lock.yaml, next.config.ts, tsconfig.json, jest.config.ts, jest.setup.ts,
│   eslint.config.mjs, .prettierrc.json, .prettierignore, playwright.config.ts, Dockerfile, .dockerignore
├── scripts/                  check-api-types.mjs, guest-bundle-test.mjs
├── e2e/                      27 specs em 25 pastas (u1 a u9, legal, reaceite, pedidos, anonimização, runner,
│                             real-*, zz-*) e support/ (audit-trail, login-limit, test-wallet)
└── src/
    ├── middleware.ts (+ teste)
    ├── app/                  layout.tsx, globals.css (897 linhas), api/health/route.ts e 20 page.tsx;
    │                         loading.tsx em termos e privacidade
    ├── components/           DesktopOnlyNotice, SimulatedBadge, TableScroll;
    │                         shell/ AppShell, PrimaryNav, NoticesRegion, WalletBadge, SiteFooter, session-account.ts
    ├── content/              prohibited-terms.json, .ts e teste
    ├── features/             account (2), auth (16), bots (49), dashboard (32), data-requests (7), feedback (4),
    │                         legal (14), live (2), pnl (33), reacceptance (10), real (49), scanner (13)
    └── lib/                  api/ (ApiProvider, client, guest-api e 8 testes), auth/token-store, base58,
                              encoding/base64, format/format, i18n/messages, theme/tokens, time/countdown,
                              runner.test.ts, shell.test.tsx
```

294 arquivos em `src/` (96 de teste) e 27.294 linhas de produção.

### `apps/admin`

```text
apps/admin/
├── package.json, pnpm-lock.yaml, next.config.ts, tsconfig.json, jest.config.ts, jest.setup.ts,
│   eslint.config.mjs, .prettierrc.json, .prettierignore, Dockerfile, .dockerignore
├── scripts/check-api-types.mjs
└── src/
    ├── middleware.ts (+ teste), test-support.tsx
    ├── app/                  layout.tsx, globals.css (457 linhas), api/health/route.ts, routes.test.tsx e 17 page.tsx
    ├── components/           Dialog, SiteFooter (+ teste), TableScroll
    ├── features/             accounts (2), auth (7), beta-goals (2), data-requests (12), default-filter (3),
    │                         feedback (2), invites (4), killswitch (3), layout (5), legal (12), real (16), status (2)
    └── lib/                  api/ (ApiProvider, admin-api, client e teste), auth/token-store, base58, format,
                              i18n/messages, theme/tokens (+ teste de contraste)
```

108 arquivos em `src/` (22 de teste) e 8.144 linhas de produção.

### Rotas e telas

| App | Rota | Página monta |
|---|---|---|
| web | `/` | `features/dashboard/DashboardScreen` |
| web | `/entrar` | `features/auth/LoginScreen` |
| web | `/convite`, `/convite/[codigo]` | `features/auth/InviteScreen` |
| web | `/conta` | `features/account/AccountScreen` |
| web | `/scanner` | `features/scanner/ScannerScreen` (dentro de `Suspense`, filtros na URL) |
| web | `/bots`, `/bots/new`, `/bots/new/[botId]`, `/bots/[botId]` | `features/bots` (`BotList`, `BotCreate`, `BotWizard`, `BotDetail`, dentro de `BotsShell`) |
| web | `/pnl` | `features/pnl/PnlScreen` |
| web | `/termos`, `/privacidade` | `features/legal/LegalPage` (com `loading.tsx`) |
| web | `/novo-aceite` | `features/reacceptance/ReacceptanceScreen` |
| web | `/real`, `/real/ativacao`, `/real/deposito-saque`, `/real/modo`, `/real/ordens` | `features/real/screens/*` (dentro de `RealArea`) |
| web | `/real/carteira` | `redirect('/real')` |
| admin | `/` | `features/status/SystemStatusPage` |
| admin | `/convites`, `/feedback`, `/kill-switch` | `InvitesPage`, `FeedbackListPage`, `KillSwitchPage` |
| admin | `/filtro-padrao`, `/metas` | `default-filter/DefaultFilterPage`, `beta-goals/BetaGoalsPage` |
| admin | `/pedidos`, `/pedidos/[id]`, `/pedidos/novo` | `data-requests/AdminDataRequestList`, `AdminDataRequestDetail`, `RegisterEmailRequestForm` |
| admin | `/privacidade`, `/termos` | `legal/LegalPage` (públicas, sem `AdminShell`) |
| admin | `/real`, `/real/usuarios/[id]`, `/real/tokens`, `/real/kill-switch`, `/real/divergencias`, `/real/restauracao` | `features/real/screens/*` (`RealUsersScreen`, `RealUserDetailScreen`, `RealTokensScreen`, `RealKillSwitchScreen`, `RealDivergencesScreen`, `RealRestoreScreen`) |

No admin, toda página menos `/termos` e `/privacidade` envolve a tela em `AdminShell`. No web, as telas logadas se
envolvem sozinhas no `AppShell` (os bots por `BotsShell`, o REAL por `RealArea`).

### Classificação dos arquivos dos frontends

| Categoria | Onde | Exemplos |
|---|---|---|
| Página (controlador) | `src/app/**/page.tsx` | páginas finas; `novo-aceite`, `termos` e `privacidade` leem os documentos legais no servidor |
| Tela e componente | `src/features/*/*.tsx`, `src/components/**` | `ScannerScreen`, `BotDetail`, `PnlModeBlock`, `AppShell`, `AdminLayout` |
| Estado e regras de tela | `src/features/*/*.ts` | `dashboard-reducer.ts`, `deletion-state.ts`, `pnl-screen-state.ts`, `states.ts`, `validation.ts` |
| Cliente de API | `src/lib/api/` | `client.ts`, `guest-api.ts`, `admin-api.ts`, `ApiProvider.tsx` |
| Utilitário | `src/lib/*` | `format.ts`, `base58.ts`, `base64.ts`, `countdown.ts`, `features/real/money.ts` |
| Configuração e middleware | raiz do app, `src/middleware.ts` | `next.config.ts`, `jest.config.ts`, `eslint.config.mjs` |
| Estático e textos | `src/app/globals.css`, `src/lib/theme/tokens.ts`, `src/lib/i18n/messages.ts`, `src/content/` | tema, catálogo pt-BR, termos proibidos |
| Teste | `*.test.ts(x)` ao lado do código; `apps/web/e2e/` | 96 + 22 arquivos Jest; 27 specs Playwright |

### Padrões de código dos frontends

- **Página fina, tela na feature**: `page.tsx` só importa e monta a tela; dados e estado ficam na feature.
- **Textos fora do JSX**: todo texto visível vem de `messages.ts` (catálogo do app ou da feature); funções para textos com
  valor (`walletLabel(masked)`, `termsHeading(version)`).
- **`data-testid` em todo elemento que um teste usa**: convenção `<tela>-<elemento>` em kebab-case, com sufixo de id
  quando há linhas (`scanner-price-<mint>`, `default-filter-history-row-<n>`); 559 usos nos specs.
- **Estados de dado como atributos**: `data-status` (`KNOWN`, `UNKNOWN`, `AVAILABLE`, `UNAVAILABLE`), `data-band`,
  `data-deleted`, `data-state` (`known`/`unknown` no estado do admin) além do texto visível.
- **Acessibilidade escrita à mão**: `aria-current`, `aria-describedby`, `role="region"` com `aria-label`, regiões
  `aria-live`, foco no h1 da tela (entrada), trava e retorno de foco nos diálogos.
- **Dinheiro como texto**: valores PAPER como `DecimalString` até a tela; REAL em `bigint` só em `features/real/money.ts`.

## Frontends em 2026-12-10

Varredura focada do intent `261210-restyle-v2` (commit `6dab7e7`), depois da construção do intent
`261206-frontend-redesign`; arquivos versionados, sem `schema.d.ts`, `node_modules/`, `.next/`, `.swc/`, `coverage/`
e relatórios de teste. As rotas e as telas que cada página monta são as da tabela [Rotas e telas](#rotas-e-telas), sem
mudança.

### `apps/web`

```text
apps/web/
├── package.json, pnpm-lock.yaml, postcss.config.mjs (novo), next.config.ts, tsconfig.json, jest.config.ts,
│   jest.setup.ts (mock de next/font), eslint.config.mjs, .prettierrc.json, playwright.config.ts, Dockerfile
├── scripts/                  check-api-types.mjs, guest-bundle-test.mjs
├── e2e/                      31 specs em 29 pastas (novas: csp-radix, u3-real-csp, u4-admin-width, zz-u2-screen-width)
├── e2e-captures/             captures.spec.ts, playwright.config.ts (chromium, firefox, webkit), run-captures.sh,
│                             auth-cookies.ts, README.md; fora do verify.sh e do Jest
└── src/
    ├── middleware.ts (+ teste)
    ├── app/                  layout.tsx, globals.css (95 linhas), theme.css (131), icon.svg, api/health e 20 page.tsx;
    │                         theme.test.ts, styles-guard.test.ts, streaming-guard.test.ts, durations.test.ts;
    │                         sem loading.tsx
    ├── components/           ui/ (kit shadcn/ui: 13 módulos e 5 testes), shell/ (AppShell, TopBar, PrimaryNav, Logo,
    │                         NoticesRegion, WalletBadge, SiteFooter, session-account.ts), Address, DesktopOnlyNotice,
    │                         SimulatedBadge, TableScroll, screen-classes.ts
    ├── content/              prohibited-terms.json, .ts e teste
    ├── features/             account (2), auth (16), bots (53), dashboard (33), data-requests (7), feedback (4),
    │                         legal (14), live (2), pnl (35), reacceptance (10), real (51), scanner (14)
    └── lib/                  api/, auth/token-store, base58, csp/NonceProvider (+ teste), encoding/base64,
                              format/format, i18n/messages, theme/contrast.ts, time/countdown, utils.ts (cn),
                              runner.test.ts, shell.test.tsx
```

336 arquivos em `src/` (115 de teste) e 29.271 linhas de produção (sem `schema.d.ts`). Saíram desde 2026-12-06:
`lib/theme/tokens.ts`, `app/termos/loading.tsx`, `app/privacidade/loading.tsx` e `features/legal/LegalLoading.tsx`.

### `apps/admin`

```text
apps/admin/
├── package.json, pnpm-lock.yaml, postcss.config.mjs (novo), next.config.ts, tsconfig.json, jest.config.ts,
│   jest.setup.ts, eslint.config.mjs, .prettierrc.json, Dockerfile
├── scripts/check-api-types.mjs
└── src/
    ├── middleware.ts (+ teste), test-support.tsx
    ├── app/                  layout.tsx, globals.css, theme.css (igual ao do web), api/health, 17 page.tsx;
    │                         theme.test.ts, styles.test.ts, durations.test.ts, layout.test.tsx, routes.test.tsx
    ├── components/           ui/ (mesmo kit do web), Dialog, LoadingState, SiteFooter, SkipLink, TableScroll,
    │                         screen-classes.ts
    ├── features/             accounts, auth, beta-goals, data-requests, default-filter, feedback, invites,
    │                         killswitch, layout (AdminShell, AdminLayout, AdminNav, KillSwitchBanner,
    │                         KillSwitchContext), legal, real, status
    └── lib/                  api/, auth/token-store, base58, format, i18n/messages, theme/contrast.ts, utils.ts
```

140 arquivos em `src/` (34 de teste) e 9.428 linhas de produção (sem `schema.d.ts`). Saíram `lib/theme/tokens.ts` e o
seu teste.

### Arquivos que a reestilização v2 toca primeiro

| Arquivo | Papel hoje |
|---|---|
| `apps/{web,admin}/src/app/theme.css` | Único tema de cada app (escuro), igual nos dois |
| `apps/{web,admin}/src/app/layout.tsx` | Fontes por `next/font/google` (Inter, JetBrains Mono) e, no web, leitura de `x-nonce` |
| `apps/{web,admin}/src/lib/theme/contrast.ts` | Pares de contraste e leitor do `:root` usados pelos testes |
| `apps/{web,admin}/src/components/ui/badge.tsx` | Selo com 4 variantes |
| `apps/web/src/components/shell/TopBar.tsx`, `apps/admin/src/features/layout/AdminLayout.tsx` | Topo das telas logadas, lugar do botão de tema |
| `apps/web/src/components/shell/Logo.tsx`, `apps/web/src/app/icon.svg` | Marca e ícone da aba do web |
| `apps/{web,admin}/jest.setup.ts` | Mock de `next/font/google` |
| `apps/{web,admin}/src/features/real/real-lint.test.ts` | Lista fechada das dependências de produção |

### Padrões de código dos frontends (2026-12-10)

- **Classes só do tema**: toda cor vem de uma classe do tema (`bg-card`, `text-muted-foreground`, `border-l-real`...);
  nenhuma cor `#…` em classe; a única cor da paleta padrão do Tailwind é `bg-black/60` da sobreposição.
- **Kit sem texto e sem formatação**: os componentes de `src/components/ui` recebem todo texto por propriedade; o REAL
  continua formatado só por `features/real/money.ts`.
- **Classes reaproveitadas em módulos `*-classes.ts`**: `screen-classes.ts` e `real-classes.ts` guardam as combinações
  que substituíram as classes antigas; o guard de estilos lê esses módulos.
- **Controles que os testes dirigem continuam nativos**: `<select>` (12 no web, 10 no admin), rádios (8 no web) e caixas
  (5 no web, 1 no admin) com as classes de `native-controls.ts`.
- **Invólucros estáveis**: os diálogos das features mantêm propriedades, papéis e `data-testid` de antes, com o Radix
  dentro.
- **Sem `style` e sem HTML vindo de texto**: `react/forbid-dom-props`, `react/forbid-component-props` e `react/no-danger`
  em todo `src/**`.

## Atualização de 2026-12-11 (intent `261211-canvas-charts`)

Arquivos-chave da área das séries, relidos no commit `c4b3d80` (`apps/api/...` abrevia
`apps/api/src/main/java/com/memetrade`):

| Arquivo | Papel |
|---|---|
| `apps/api/.../pnl/infra/EquityMarkingJob.java` | job de marcação do patrimônio (papel API, ShedLock `pnl-equity-marking`, evento e fallback de 60 s) |
| `apps/api/.../pnl/application/EquityPeakUpdater.java` | grava patrimônio e pico no financiamento, no preenchimento e na marcação |
| `apps/api/.../pnl/infra/JdbcEquityPeakStore.java` | SQL de `equity_peak` (pico só sobe por `greatest`) |
| `apps/api/.../pnl/domain/EquityCalculator.java`, `Mark.java` | patrimônio puro: vazio quando uma posição não tem valor |
| `apps/api/.../pnl/application/PortfolioMarks.java` | avaliação de saída das posições abertas pelo C11 |
| `apps/api/.../pnl/application/PnlQueryService.java` | P&L de `[from, to)` por dia (`pnl_daily`) e bordas (preenchimentos) |
| `apps/api/.../pnl/api/PnlWindow.java`, `web/PnlWindows.java` | janela `ALL` ou `RANGE` (até 366 dias) e a leitura dos parâmetros |
| `apps/api/.../pnl/modeview/ModePnlView.java` | os dois blocos lado a lado com o mesmo prazo, sem calcular |
| `apps/api/.../ledger/api/LedgerReadModel.java` | única leitura do ledger pelo `pnl` |
| `apps/api/.../marketdata/infra/JdbcMarketStore.java` | grava `market_observation` e `observation_sample` (balde de 5 min) |
| `apps/api/.../marketdata/infra/JdbcMarketDataQuery.java` | leitura C11 e `window` (até 24 h) |
| `apps/api/.../marketdata/infra/MarketHistoryCleanup.java` | apaga amostras com mais de 24 h toda hora |
| `apps/api/.../scanner/domain/ScannerService.java`, `ScannerRow.java` | lista do scanner e a linha |
| `apps/api/src/main/resources/db/changelog/changes/0006-discovery.sql` | DDL de `observation_sample` |
| `apps/api/src/main/resources/db/changelog/changes/0008-ledger-pnl.sql` | DDL de `equity_peak`, `pnl_daily` e gatilhos |
| `apps/web/src/features/dashboard/DashboardModeCards.tsx` | cartões Simulado e Real do painel |
| `apps/web/src/features/scanner/ScannerTable.tsx`, `AssessmentPanel.tsx` | tabela do scanner e painel de detalhe |
| `scripts/load/pnl-by-mode.mjs` | cenário de carga das leituras de P&L |

Padrões que o código novo segue:

- **Job agendado**: componente com `@ProcessRole`, `@Scheduled` (cron em UTC ou `fixedDelay`), `LockingTaskExecutor`
  com `LockConfiguration(clock.instant(), nome, lockAtMostFor, Duration.ZERO)`, `CorrelationId.withNew`, contagens no
  log (nunca mint ou pessoa), métricas Micrometer com rótulos de listas fechadas.
- **Expurgo**: `delete ... where id in (select id ... where instante < :corte limit :lote)` em lotes, uma transação por
  lote, até um lote incompleto.
- **SQL**: `JdbcClient` com texto em bloco e parâmetros nomeados; `numeric` para valores; instantes em `timestamptz`.
- **Migração**: um arquivo `00NN-<nome>.sql` com `--changeset memetrade:<id>` e `--rollback` por changeset, incluído
  em `db.changelog-master.yaml`.
- **Web**: componentes de feature com textos em `messages.ts`, classes do Tailwind combinadas por `cn()`, nenhum
  `style`, estados de carregando, erro e `unknown` distintos.

## Atualização de 2026-12-13 (intent `261213-canvas-fidelity`)

Releitura no commit `200ed21` (código dos apps igual ao `b08d6de`), arquivos versionados, sem `schema.d.ts`,
`node_modules/`, `.next/` e `coverage/`. Contagens: `apps/web/src` com 386 arquivos (139 de teste) e 32.304 linhas de
produção; `apps/admin/src` com 160 arquivos (42 de teste) e 10.343 linhas de produção. Novos desde 2026-12-10:
`components/charts/` (`LineChart`, `Sparkline`, `PeriodToggle`, `chart-geometry.ts`), `app/fonts/` (5 WOFF2 e
`OFL.txt`, iguais nos dois apps), `app/font-guard.test.ts`, `lib/theme/` com o script e o botão do tema
(`ThemeScript.tsx`, `theme.ts`, `useTheme.ts`) e `components/shell/ThemeToggle.tsx`; no admin,
`features/layout/AdminEntryHeader.tsx`, `ThemeToggle.tsx` e `lib/theme/parity.test.ts`.

### Onde vivem os textos das telas

| Catálogo | O que guarda | Lido pelo `prohibited-terms.test.ts`? |
|---|---|---|
| `apps/web/src/lib/i18n/messages.ts` | `app` (marca, "Sair", "Pular para o conteúdo"), `theme`, `invite`, `account`, `login`, `scanner` (colunas, filtros, "unknown", tendência, gráfico de preço), `assessment`, `pnl`, `feedback`; importa os três abaixo | sim |
| `apps/web/src/features/dashboard/messages.ts` | `dashboardMessages` (painel, cartão "Bots PAPER", "Resultados por modo · desde o início", gráfico do P&L, avisos de fonte) e `navMessages` (marca "MemeTrade Analytics", "MODO PAPER (simulado)", itens do menu, "Menu") | sim (importado) |
| `apps/web/src/features/bots/messages.ts` | assistente (etapas 2 a 5: "Estratégia e tokens", "Limites e saldo", "Revisão", "Início"), detalhe do bot, último ciclo | sim (importado) |
| `apps/web/src/features/data-requests/messages.ts` | pedidos LGPD da Conta | sim (importado) |
| `apps/web/src/features/bots/mode-messages.ts` | etapa 1 "Modo e nome", "Criar rascunho simulado", título "Meus bots", filtro por modo | não |
| `apps/web/src/features/bots/close-messages.ts`, `deletion-messages.ts` | encerramento e exclusão do bot | não |
| `apps/web/src/features/pnl/mode-messages.ts` | tela de P&L (h1 "Resultado", "Ver por token", blocos por modo) | não |
| `apps/web/src/features/real/messages.ts` | telas do REAL do web | não |
| `apps/web/src/features/legal/messages.ts` | páginas legais e rodapé | não |
| `apps/web/src/features/reacceptance/messages.ts` | novo aceite (caixas de aceite) | não |
| `apps/admin/src/lib/i18n/messages.ts`, `features/real/messages.ts`, `features/legal/messages.ts` | todas as telas do admin | não há varredura de termos proibidos no admin |

### Arquivos que o intent toca primeiro

| Arquivo | Papel hoje |
|---|---|
| `apps/web/src/components/shell/AppShell.tsx`, `TopBar.tsx`, `PrimaryNav.tsx`, `Logo.tsx`, `SiteFooter.tsx` | Moldura do web: barra lateral, topo, menu sem ícone, marca, rodapé legal |
| `apps/admin/src/features/layout/AdminLayout.tsx`, `AdminNav.tsx`, `AdminEntryHeader.tsx` | Moldura do admin: barra lateral, topo com "Administração" e a nota fixa, menu com ícones |
| `apps/{web,admin}/src/app/layout.tsx` | Fontes por `next/font/local` (pesos 400/600/700 e Mono 400/600) e o script do tema |
| `apps/{web,admin}/src/components/screen-classes.ts` | Classes comuns, entre elas `pageTitleClasses` (h1 de 24 px, peso 600) |
| `apps/web/src/features/auth/LoginScreen.tsx`, `InviteScreen.tsx`; `features/reacceptance/*` | Entrada, convite e novo aceite |
| `apps/web/src/features/scanner/ScannerScreen.tsx`, `ScannerFiltersForm.tsx`, `filters.ts`, `ScannerTable.tsx`, `AssessmentPanel.tsx` | Scanner: filtros no endereço, 10 colunas, painel de detalhe que abre pela linha |
| `apps/web/src/features/dashboard/DashboardScreen.tsx`, `BotsCard.tsx`, `DashboardModeCards.tsx`, `PnlChartCard.tsx` | Painel (o gráfico abre em `'1D'`, `PnlChartCard.tsx:51`) |
| `apps/web/src/features/bots/BotList.tsx`, `BotCreate.tsx`, `BotWizard.tsx`, `BotDetail.tsx`, `LastCycleTokens.tsx` | Bots, assistente e detalhe |
| `apps/web/src/features/account/AccountScreen.tsx`, `features/pnl/PnlScreen.tsx` | Conta e P&L |
| `apps/web/src/lib/api/guest-api.ts` | `ScannerFilters` (escrito à mão) e `listQuery` da lista do scanner |
| `apps/api/src/main/java/com/memetrade/scanner/domain/ScannerQueryParser.java`, `ScannerQuery.java`, `ScannerCursor.java` | Parâmetros aceitos da lista, digest dos filtros e cursor |
| `apps/api/src/main/java/com/memetrade/scanner/web/ScannerController.java` | Rota e anotações que geram o `openapi-guest.yaml` |
| `apps/api/src/main/java/com/memetrade/marketdata/api/MarketListingQuery.java`, `infra/JdbcMarketListingQuery.java` | Contrato e SQL da lista |
| `scripts/verify.sh` (linhas 161-162) | A lista das 29 pastas de specs |

### Padrões que o código novo segue (2026-12-13)

- **Texto só por catálogo**: um texto novo entra no catálogo da feature ou no principal e chega ao componente por
  propriedade ou por import do catálogo; o kit `src/components/ui` não tem texto próprio.
- **Ícone de menu**: o padrão do admin (`LucideIcon` por item em `ADMIN_NAV_ITEMS`, `aria-hidden`, ao lado do texto)
  é o que o menu do web pode copiar.
- **Filtro do scanner no endereço**: um campo novo entra em `ScannerFilters` (`guest-api.ts`), em `FILTER_NAMES` e na
  validação de `filters.ts`, no formulário com `scanner-filter-<nome>` e no parser do servidor.
- **Parâmetro de rota do backend**: `@RequestParam(required = false) String` com `@Parameter(schema = …)` no
  controlador (vira o contrato gerado), validação no parser com mensagem por campo e `400` com todos os campos.

## Atualização de 2026-12-16 (intent `261216-web-canvas-fidelity`)

Releitura do `apps/web` no commit `6d0ecfc`, com foco no que desenha o visual. Números de hoje: 244 arquivos de
produção `.ts`/`.tsx` em `src/` (34.046 linhas, sem o `schema.d.ts` gerado), 150 arquivos de teste Jest (30.315
linhas), 34 specs Playwright em 32 pastas de `e2e/` e a suíte `e2e-captures/`.

### Rotas e telas do `apps/web`

| Rota | Arquivo da página | Tela (componente) | Moldura |
|---|---|---|---|
| `/entrar` | `app/entrar/page.tsx` | `features/auth/LoginScreen` | própria (painel "Sobre o MemeTrade" e cartão) |
| `/convite`, `/convite/[codigo]` | `app/convite/…` | `features/auth/InviteScreen` | própria (cabeçalho com "Tema escuro") |
| `/novo-aceite` | `app/novo-aceite/page.tsx` | `features/reacceptance/ReacceptanceScreen` | própria |
| `/termos`, `/privacidade` | `app/termos`, `app/privacidade` | `features/legal/LegalPage` e `LegalDocument` | própria (`header` com "Tema escuro") |
| `/` | `app/page.tsx` | `features/dashboard/DashboardScreen` | `AppShell` |
| `/scanner` | `app/scanner/page.tsx` | `features/scanner/ScannerScreen` | `AppShell` |
| `/bots`, `/bots/new`, `/bots/new/[botId]`, `/bots/[botId]` | `app/bots/…` | `BotList`, `BotCreate`, `BotWizard`, `BotDetail` | `BotsShell` → `AppShell` |
| `/pnl` | `app/pnl/page.tsx` | `features/pnl/PnlScreen` | `AppShell` |
| `/conta` | `app/conta/page.tsx` | `features/account/AccountScreen` | `AppShell` |
| `/real`, `/real/ativacao`, `/real/deposito-saque`, `/real/modo`, `/real/ordens` | `app/real/…` | `features/real/screens/*` | `RealArea` → `AppShell` |
| `/real/carteira` | `app/real/carteira/page.tsx` | redireciona para `/real` | — |

Não existe `not-found.tsx` nem `loading.tsx` próprio (o `streaming-guard.test.ts` guarda a ausência de streaming).

### Onde o visual é decidido (classificação)

| Camada | Arquivos | O que decide |
|---|---|---|
| Regras de base | `src/app/globals.css` | Visual de elementos sem classe: `a`, `p`, `dl`, `ul`, `ol`, `dd`, `table`, `strong`, `b`, `th`, `h1`, `h2`, `h3`, `fieldset`, `select`/`textarea` sem classe, foco visível |
| Tema | `src/app/theme.css` | Duas paletas (`:root` e `:root.dark`), `@theme inline` das cores, raios (6, 12, 20 e 24 px), fontes, texto-base de 15 px, `tracking-title`, animações e movimento reduzido |
| Fontes | `src/app/fonts/` e `src/app/layout.tsx` | Plus Jakarta Sans 400, 600, 700 e JetBrains Mono 400, 500, 600 por `next/font/local` |
| Kit | `src/components/ui/` | `button`, `card`, `badge`, `input`, `label`, `table`, `alert`, `dialog`, `alert-dialog`, `sheet`, `separator`, `skeleton`, `native-controls`, `nav-item`, `page-heading` |
| Classes compartilhadas | `src/components/screen-classes.ts`, `features/real/components/real-classes.ts`, `features/dashboard/layout.ts`, `features/pnl/line-classes.ts` | Avisos, títulos (h1 fora da moldura, h2, h3), campos e grupos, tabelas nativas, opções em cartão, pílulas e segmentados, listas, larguras do REAL e grades do painel |
| Moldura | `src/components/shell/` | Barra lateral de 232 px, topo com o h1 da tela, `main#conteudo`, rodapé legal |
| Telas | `src/features/*/` | Composição de cartões, larguras e textos de cada tela |

### Padrões de código do visual (2026-12-16)

- Toda classe é uma string literal (Tailwind v4) combinada por `cn()`; as variantes do kit usam `cva`. Nenhum `style`
  (ESLint) e nenhuma cor solta (`theme.test.ts`).
- Um link com aparência de botão é um `<Link className={buttonVariants(...)}>` (114 chamadas de `buttonVariants(` em 45
  arquivos de features); o `Button asChild` quase não é usado nas telas.
- Os títulos das telas com sessão saem do `PageHeading` do kit, desenhado só pela moldura (o `h1-guard.test.ts` recusa
  `<h1` numa tela que monta a moldura); as telas sem sessão escrevem o próprio `<h1>` com `pageTitleClasses`.
- Os avisos de tela são elementos com o papel de hoje (`role="status"`, `alert`, `note`) e a classe de
  `noticeClasses(tone)` (94 usos), que imita o `Alert` do kit.
- O REAL tem as suas próprias classes de cartão, largura, caixa interna, opção e segmentado em `real-classes.ts`,
  montadas sobre o `cardClasses` do kit.

### Arquivos que este intent toca primeiro

`src/app/globals.css`, `src/app/theme.css`, `src/app/layout.tsx`, `src/app/fonts/`, `src/components/ui/button.tsx`,
`card.tsx`, `input.tsx`, `label.tsx`, `table.tsx`, `alert.tsx`, `dialog.tsx`, `src/components/screen-classes.ts`,
`src/components/shell/*`, `features/real/components/real-classes.ts` e os testes de guarda
`app/styles-guard.test.ts`, `app/theme.test.ts`, `app/font-guard.test.ts`, `app/layout.test.tsx` e os testes do kit.

## Atualização de 2026-12-20 (intent `261221-textos-legais`)

### Onde vivem os textos legais

| Caminho | Conteúdo | Classificação |
|---|---|---|
| `apps/api/src/main/resources/terms/v1/` | Termos e aviso de risco legacy, só PAPER, provisórios | Static/Asset |
| `apps/api/src/main/resources/terms/v2/` | Rascunho nunca publicado (sem revisão registrada) | Static/Asset |
| `apps/api/src/main/resources/terms/v3/` | Versão vigente: `terms.txt`, `privacy.txt`, `risk-notice.txt`, `terms-summary.txt`, `privacy-summary.txt`, `retention.tsv`, `version.properties` | Static/Asset |
| `apps/api/src/main/java/com/memetrade/identity/domain/legal/` | Ativação, versões, parser, campos de implantação | Service/Model |
| `apps/api/src/main/java/com/memetrade/identity/domain/terms/` | Aceite, origem, situação | Service/Model |
| `apps/api/src/main/java/com/memetrade/identity/infra/LegalCatalogReader.java` | Leitura das pastas do catálogo | Repository |
| `apps/api/src/main/java/com/memetrade/identity/web/` (`LegalDocumentsController`, `TermsAcceptanceController`, `TermsReacceptanceFilter`) | Rotas e trava | Controller/Middleware |
| `apps/api/src/main/java/com/memetrade/privacy/domain/RetentionCatalog.java` | As 22 linhas de retenção, fonte da tabela | Model |
| `apps/web/src/features/legal/` | Páginas legais (rótulos em `messages.ts`) | Controller/Static |
| `apps/web/src/features/reacceptance/` | Novo aceite e caixas de aceite | Controller/Static |
| `apps/admin/src/features/legal/` | Cópia das páginas legais no admin | Controller/Static |
| `docs/api/u1-legal-documents.md` | Checklist de abertura do beta dos textos | Documentação |

### Formato de uma pasta de versão

- `version.properties`: `version`, `current`, `legacy`, `effectiveAt` (instante UTC), `legalReviewedAt`,
  `legalReviewedBy`; os comentários explicam a versão e nunca aparecem na tela.
- Textos: UTF-8, `## ` abre uma seção (a âncora sai do título sem acentos), linha em branco separa parágrafos, linhas
  seguidas se juntam com espaço.
- Resumos: um tópico por linha, de 5 a 7.
- `retention.tsv`: `dataItem`, `purpose`, `period`, `endAction` separados por tabulação; linhas com `#` são
  comentários.

### Padrão do código

Uma versão nova é dado, não código: os testes do catálogo leem as pastas reais (`classpath:terms/`) e valem para
qualquer pasta nova. Testes que citam a v3 pelo nome (`TermsV3ContentTest`, `TermsV3ReacceptanceTest`,
`TermsV3RealRoutesTest`, `CurrentTermsActivationTest`, `TermsCatalogActivationTest`) usam relógio fixo e podem depender
de a v3 ser a marcada.

## Atualização de 2026-12-21 (intent `261221-site-comercial`)

### Onde vivem as peças que o site comercial toca

| Peça | Caminho | Classificação |
|---|---|---|
| CSP e cabeçalhos do app do convidado | `apps/web/src/middleware.ts` (+ `middleware.test.ts`) | Middleware |
| Saída do build do app | `apps/web/next.config.ts` (`output: 'standalone'`, sem cabeçalhos próprios) | Configuração |
| Tema (duas paletas, escala tipográfica, raios, larguras) | `apps/web/src/app/theme.css`, cópia em `apps/admin/src/app/theme.css` | Static/Asset |
| Base mínima do CSS | `apps/web/src/app/globals.css` (`html`, `body`, `:focus-visible`, `h1`) | Static/Asset |
| Fontes WOFF2 e licença | `apps/web/src/app/fonts/` (Plus Jakarta Sans 400/500/600/700, JetBrains Mono 400/500/600, `OFL.txt`) | Static/Asset |
| Script e runtime do tema | `apps/web/src/lib/theme/ThemeScript.tsx`, `theme.ts`, `useTheme.ts` (chave `memetrade.theme`) | Utility |
| CSP e cabeçalhos do admin | `apps/admin/src/middleware.ts` | Middleware |
| Menu do admin | `apps/admin/src/features/layout/AdminNav.tsx` (`ADMIN_NAV_ITEMS`, 8 itens com ícone do `lucide-react`) | Controller (UI) |
| Convites no admin | `apps/admin/src/features/invites/` (`InvitesPage`, `IssueInviteDialog`, `RevokeInviteDialog`) e `apps/admin/src/app/convites/page.tsx` | Controller (UI) |
| Cliente da API do admin | `apps/admin/src/lib/api/client.ts`, `admin-api.ts`, `schema.d.ts` (gerado de `openapi-admin.yaml`) | Utility / Model |
| CORS da API | `apps/api/.../identity/web/{CorsConfig,GuestCorsPolicy,AdminCorsPolicy}.java` | Configuration |
| Filtros públicos | `identity/web/{AuthenticationFilter,AdminRouteFilter,TermsReacceptanceFilter,IdempotencyKeyFilter,LegalDocumentsRateLimitFilter,ClientIpResolver}.java`; ordem em `shared/web/FilterOrder.java` | Middleware |
| Limitadores por IP | `identity/domain/ratelimit/{LegalDocumentsRateLimiter,InviteLookupRateLimiter,LoginRateLimiter,AdminLoginLimiter,InternalNetworks}.java`; montados em `identity/infra/RateLimitConfig.java` | Service |
| Convites | `identity/domain/invite/` (`Invite`, `InviteCodes`, `InviteService`, `InviteRepository`); `identity/infra/JdbcInviteRepository.java`; `identity/web/AdminInviteController.java`, `AdminInviteDtos.java`, `InviteLookupController.java` | Model / Service / Repository / Controller |
| Catálogo de retenção | `privacy/domain/{RetentionCatalog,RetentionRule,RetentionPeriod,Enforcer,PendingRetention,RetentionConformance}.java`; declarações em `shared/retention/` | Model / Service |
| Registro de rotas | `apps/api/src/main/resources/tenancy/route-registry.yml` | Configuration |
| Configuração | `apps/api/src/main/resources/application.yml` (+ `-worker`, `-test`, `-loadtest`, `-migrate`) | Configuration |
| Migrações | `apps/api/src/main/resources/db/changelog/db.changelog-master.yaml` e `changes/0001-…sql` a `0037-u2-last-order-index.sql` | Migration |
| Textos legais vigentes | `apps/api/src/main/resources/terms/v4/` (`privacy.txt` com 13 seções `##`, `retention.tsv` com 22 linhas) | Static/Asset |
| ALB e serviços web/admin | `infra/terraform/modules/services/{alb,web-admin}.tf` | Configuration (IaC) |
| ECR, OIDC e papel de implantação | `infra/terraform/modules/delivery/main.tf` | Configuration (IaC) |
| Canvas do site | `docs/design/site-comercial/` (`README.md`, `canvas/canvas.json`, `canvas/Main.dc.html`, `canvas/SiteEscuro.dc.html`) | Static/Asset (referência) |

### Layout das migrações

- Um arquivo SQL formatado do Liquibase por mudança, `NNNN-<assunto>.sql`, incluído em ordem no
  `db.changelog-master.yaml`; em 2026-12-29 o último é `0039-site-visits.sql`, então a próxima é `0040`.
- Cada changeset é `--changeset memetrade:<NNNN>-<nome>` com `--rollback`; as mudanças são só de expansão
  (expand-contract). As permissões vêm dos privilégios padrão do dono do esquema (`infra/postgres/bootstrap/`).
- Uma migração nova costuma ganhar um `MigrationNNNNIT` que conta os changesets do arquivo
  (`AnonymizationMigrationIT.changesetsFrom(...)`) e exercita o rollback.

### Padrões que o código novo segue (2026-12-21)

- Rota pública: constante de padrão no próprio filtro, comparação sempre sobre `RequestPaths.normalized(request)`
  (exceto o `IdempotencyKeyFilter`, que usa a URI crua), resposta de erro pelo `ProblemWriter` no formato RFC 7807.
- Log sem IP, sem e-mail e sem corpo: só o modelo da rota (por exemplo, `route=/api/v1/legal/**`).
- Tela nova do admin: página em `apps/admin/src/app/<rota>/page.tsx` dentro de `AdminShell` com `title` e `titleId`,
  feature em `src/features/<nome>/`, textos em `src/lib/i18n/messages.ts`, item em `ADMIN_NAV_ITEMS` com `testId`
  `admin-nav-<nome>` e ícone do `lucide-react`.
- Nenhum app web tem um terceiro irmão: o site comercial seria a primeira saída estática (hoje os dois apps são
  servidores Next.js `standalone` renderizados por requisição). Em 2026-12-29 ele existe, em `apps/site/`.

## Atualização de 2026-12-29 (intent `261229-cadastro-usuario`)

A tabela de 2026-12-21 acima mudou em três pontos: as migrações vão até `0039-site-visits.sql`; os textos vigentes são os
de `terms/v5/` (tabela de retenção com 23 linhas); e o menu do admin tem 9 itens, com `/lista-de-espera`.

### Onde vivem as peças que o cadastro toca

`J/` é `apps/api/src/main/java/com/memetrade/`.

| Peça | Caminho | Classificação |
|---|---|---|
| Criação da conta e login | `J/identity/domain/login/{InviteAccountCreation,LoginVerificationService,ChallengeService,RejectionReason}.java` | Service |
| Corpo do login | `J/identity/web/{AuthController,AuthDtos,LoginGate}.java` | Controller / Model |
| Convite | `J/identity/domain/invite/`, `J/identity/infra/JdbcInviteRepository.java`, `J/identity/web/{InviteLookupController,AdminInviteController,AdminInviteDtos}.java` | Service / Repository / Controller |
| Conta e dados da pessoa | `J/identity/domain/account/`, `J/identity/domain/person/`, `J/identity/web/AccountController.java`, `J/identity/infra/{JdbcAccountDetailsRepository,JdbcPersonDataRepository}.java` | Service / Repository / Controller |
| Trava do novo aceite | `J/identity/web/TermsReacceptanceFilter.java`, `J/identity/domain/realterms/RealTermsRoutes.java`, `J/shared/web/FilterOrder.java` | Middleware |
| Lista de espera | `J/waitlist/` (`api`, `domain`, `infra`, `web`) | Service / Repository / Controller |
| Catálogo de retenção e anonimização | `J/privacy/domain/{RetentionCatalog,Enforcer}.java`, `J/privacy/domain/anonymization/`, `J/privacy/infra/{AccessSummaryAssembler,AccessSummaryJson}.java` | Service |
| HMAC com chave e auditoria | `J/audit/infra/WalletHasher.java`, `J/audit/domain/AuditEventValidator.java`, `J/audit/api/AuditActions.java` | Utility / Service |
| Contas semeadas nos testes | `J/identity/infra/{SmokeAccountSeeder,SmokeInviteSeeder}.java` (perfil `test`); `apps/api/src/test/java/com/memetrade/testsupport/{AuthFlow,TestAccounts,TestInvites}.java` | Test |
| Tela do convite | `apps/web/src/features/auth/{InviteScreen.tsx,login-flow.ts,acceptance-store.ts}` | Controller (UI) |
| Novo aceite no app | `apps/web/src/features/reacceptance/` | Controller (UI) |
| Conta no app | `apps/web/src/features/account/AccountScreen.tsx` | Controller (UI) |
| Campos de formulário | `apps/web/src/components/ui/canvas/{field,step-pills}.tsx`, `apps/web/src/components/ui/native-controls.ts` | Utility (UI) |
| Convites, lista de espera e pedidos no admin | `apps/admin/src/features/{invites,waitlist,data-requests,accounts}/` | Controller (UI) |
| Segredos da API | `infra/terraform/modules/services/{secrets,iam,api-worker}.tf` | Configuration (IaC) |

### Padrões que o código novo segue (2026-12-29)

- Módulo novo ou porta nova: a interface pública fica em `api/`, e o ArchUnit confere quem pode usá-la. O `privacy`
  fala com o `identity` só por `PersonDataPort` e `AccountAnonymizationPort`.
- Dado apagado por prazo: linha no `RetentionCatalog`, declaração do expurgo, `retention.tsv` das versões não legacy e
  a propriedade do prazo mudam juntos.
- Chave nova: propriedade no `application.yml`, conferida na subida (como em `WalletHasher`), sem `toString` nem
  leitura do valor, e mascarada no actuator.
- Página privada nova do app: entra em `isPrivatePage` do `middleware.ts`, para sair com `no-store`.
- Textos do app: só nos 11 catálogos que `prohibited-terms.test.ts` lista; um `messages.ts` novo exige mudar o teste.
