# Dependências — eureka-trader-ai

Versões em [technology-stack.md](technology-stack.md); contratos citados em
[api-documentation.md](api-documentation.md#contratos-internos-interfaces-java-públicas-entre-módulos).

## Dependências entre módulos do backend

Levantadas pelos `import com.memetrade.*` do código de produção (número de imports entre parênteses), mais as
referências por nome completo encontradas na leitura. `shared` não depende de nenhum módulo de negócio
(regra ArchUnit `sharedDoesNotDependOnAnyBusinessModule`).

| Módulo | Depende de |
|---|---|
| `shared` | — |
| `identity` | `audit.api` (25), `shared` |
| `audit` | `identity.api` (2), `shared` |
| `marketdata` | `shared` |
| `scanner` | `marketdata.api` (29), `riskassessment.api` (11), `identity.api` (4), `shared` |
| `riskassessment` | `marketdata.api` (26), `audit.api` (4), `identity.api` (3), `shared` |
| `decision` | `marketdata.api` (26), `riskassessment.api` (6) |
| `riskcontrol` | `marketdata.api` (14), `identity.api` (7), `pnl.api` (5), `audit.api` (4), `scanner.web` (1: `MarketValueDto` em `RejectionDtos`), `ledger.loadtest` (5, só no pacote `loadtest`), `shared` |
| `ledger` (2026-11-21) | `identity.api` (30), `marketdata.api` (18), `audit.api` (8), `shared` |
| `pnl` (2026-11-21) | `ledger.api` (24), `identity.api` (15), `marketdata.api` (12), `realexecution.api` (4: `RealExecutionPort`, `RealOrderView`, `RealOrderState`, `RealSide` em `RealPnlService`), `audit.api` (3), `scanner.web` (1: `MarketValueDto` em `PnlDtos`), `shared` |
| `bots` (2026-11-21) | `identity.api` (28), `decision.domain` (28), `decision.infra` (11), `ledger.api` (17, inclusive `RealLedger`), `marketdata.api` (16), `riskcontrol.api` (10, inclusive `RealRiskGate`), `audit.api` (8), `realexecution.api` (3), `botwallet.api` (2: `RealStateQuery`), `pnl.api` (1), `riskassessment.api` (1), `shared` |
| `realexecution` (2026-11-21) | `botwallet.api` (43), `identity.api` (12), `riskcontrol.api` (9), `ledger.api` (8: `RealLedger`), `audit.api` (6), `marketdata.api` (3), `bots.api` (1: `RealBotOwnership`), `riskcontrol.infra` (1: `RiskRetentionDataSource` no `RealExecutionPurgeJob`), `shared` (inclusive `shared.solana`) |
| `realexits` (2026-11-21) | `botwallet.api` (22), `identity.api` (14), `ledger.api` (8: `RealLedger`), `marketdata.api` (6), `audit.api` (6), `realexecution.api` (2: implementa `PositionExitGuard` e `RealExitChanges`), `riskcontrol.api` (1), `riskcontrol.infra` (1: `RiskRetentionDataSource` no `RealExitsPurgeJob`), `shared`; nenhum módulo o importa |
| `administration` | `identity.api` (19), `bots.api` (7), `audit.api` (3), `marketdata.api` (3), `riskcontrol.api` (`RejectionCounts`, por nome completo), `shared` |
| `feedback` | `identity.api` (15), `audit.api` (2), `shared` |
| `privacy` | `identity.api` (56), `audit.api` (12), `bots.api` (3), `feedback.api` (3), `ledger.api` (1), `shared` |
| `ops` | — (só JDK e Spring) |

```mermaid
flowchart TD
  bots --> decision
  bots --> riskcontrol
  bots --> ledger
  bots --> pnl
  bots --> marketdata
  bots --> riskassessment
  decision --> marketdata
  decision --> riskassessment
  riskcontrol --> pnl
  riskcontrol --> marketdata
  pnl --> ledger
  pnl --> marketdata
  ledger --> marketdata
  scanner --> marketdata
  scanner --> riskassessment
  riskassessment --> marketdata
  administration --> bots
  administration --> riskcontrol
  privacy --> bots
  privacy --> ledger
  privacy --> feedback
  privacy --> identity
  identity --> audit
  audit --> identity
```

Texto alternativo: `bots` é o módulo com mais dependências (decisão, barreira, ledger, P&L, mercado e risco);
`riskcontrol` depende de `pnl` e `marketdata`; `pnl` depende de `ledger` e `marketdata`; `ledger` depende só de
`marketdata` entre os módulos de negócio de trading; `administration` comanda `bots` e lê contagens de `riskcontrol`;
`privacy` usa portas de `bots`, `ledger`, `feedback` e `identity`. Quase todos usam `identity.api` (contexto e
idempotência), `audit.api` (eventos) e `shared`, omitidos no diagrama para legibilidade.

Observações:

- **Ciclo `identity` ↔ `audit`**: `identity` publica eventos por `audit.api`; `audit` usa `identity.api` para o
  administrador da consulta e o contexto. Os dois lados passam só por pacotes `api`.
- **`decision` sem `api`**: `bots` usa as classes internas de `decision`; para outro consumidor (por exemplo um executor
  REAL separado), seria preciso publicar uma interface.
- **DTO compartilhado pela web**: `riskcontrol.web` e `pnl.web` reutilizam `scanner.web.ScannerDtos.MarketValueDto`.
- **Carga**: `riskcontrol.loadtest` usa `ledger.loadtest`; ambos só existem com o perfil `loadtest`.
- **Ledger não conhece o P&L**: `LedgerArchitectureTest.theLedgerNeverDependsOnThePnl`; o P&L reage aos eventos
  `FillRecorded` e `PaperAccountFunded`.

### Dependências REAL na área analisada (2026-11-21)

O diagrama acima é de 2026-11-13. Entre os módulos relidos nesta execução, as dependências REAL são:

```mermaid
flowchart TD
  bots --> realexecution
  bots --> ledger
  bots --> botwallet
  bots --> riskcontrol
  realexecution --> bots
  realexecution --> ledger
  realexecution --> botwallet
  realexecution --> riskcontrol
  realexits --> realexecution
  realexits --> ledger
  realexits --> botwallet
  realexits --> riskcontrol
  pnl --> realexecution
  pnl --> ledger
```

Texto alternativo: `bots` usa `realexecution` (gravar a decisão), `ledger` (o `RealLedger` da carteira), `botwallet`
(estado REAL) e `riskcontrol` (barreira REAL); `realexecution` usa `bots` (só `RealBotOwnership`), `ledger`, `botwallet`
e `riskcontrol`; `realexits` usa `realexecution` (implementa as interfaces de extensão), `ledger`, `botwallet` e
`riskcontrol`; `pnl` usa `realexecution` (ordens assentadas) e `ledger` (PAPER).

- **Ciclo `bots` ↔ `realexecution`**: `bots` chama o M6 e o M6 consulta `bots.api.RealBotOwnership`; os dois lados
  passam só por pacotes `api`.
- **`realexits` por inversão**: nenhum módulo importa `realexits`; ele implementa `PositionExitGuard` e
  `RealExitChanges`, declarados em `realexecution.api`.
- **P&L REAL não lê o ledger REAL**: `pnl` depende de `realexecution.api` para o P&L REAL e não chama
  `RealLedger`; por isso as vendas lançadas só no ledger (saídas condicionais) não aparecem no P&L.
- **Expurgos REAL usam a fonte de retenção do `riskcontrol`**: `realexecution` e `realexits` importam
  `riskcontrol.infra.RiskRetentionDataSource`, a única importação de um pacote `infra` de outro módulo encontrada nos
  cinco módulos relidos.

### Dependências recontadas em 2026-12-01

Imports `com.memetrade.*` de produção, por módulo relido nesta execução (número de imports):

| Módulo | Depende de |
|---|---|
| `administration` | `identity.api` (28), `botwallet.api` (7), `bots.api` (7), `riskcontrol.api` (4), `marketdata.api` (3), `audit.api` (3), `shared` |
| `scanner` | `marketdata.api` (31), `riskassessment.api` (11), `identity.api` (4), `shared` |
| `decision` | `marketdata.api` (26), `riskassessment.api` (6) |
| `pnl` | `ledger.api` (68), `identity.api` (20), `marketdata.api` (12), `realexecution.api` (11), `audit.api` (9), `botwallet.api` (2), `scanner.web` (1), `ledger.loadtest` (1, só no `loadtest`), `shared` (inclusive `shared.jdbc`); nunca `bots.api` |
| `bots` | além do listado em 2026-11-21, `pnl.api` (16: implementa `BotDirectory`, usa `RealBotHoldings`, `PortfolioRiskView`) |

```mermaid
flowchart LR
  bots -->|"implementa BotDirectory e le RealBotHoldings"| pnl
  bots --> decision
  decision --> marketdata
  scanner --> marketdata
  administration -->|"token-blocks"| riskcontrol
  administration -->|"usuarios e kill switch REAL"| botwallet
  administration -->|"kill switch"| bots
```

Texto alternativo: `bots` depende de `pnl.api` para implementar o diretório C8 e ler a quantidade própria; o `pnl` declara
o diretório na própria `api` e nunca importa `bots.api` (inversão de dependência). `bots` usa `decision`, que lê
`marketdata`; o `scanner` também lê `marketdata`. A `administration` usa `riskcontrol` (lista de bloqueio), `botwallet`
(usuários e kill switch REAL) e `bots` (kill switch).

- **Inversão no diretório**: `pnl.api.BotDirectory` é declarado pelo consumidor e implementado por `bots`
  (`BotDirectoryImpl`), o que evita o ciclo `bots` ↔ `pnl`.
- **Exclusão e descoberta**: a exclusão mexe em `bots` e no contrato C8 (`BotPnlStatus`); a descoberta mexe em `bots`,
  `decision` e precisa de um dono para o filtro padrão (por exemplo `scanner` ou `bots`) com rota na `administration`
  ou no próprio módulo dono.

## Dependências entre aplicações

| De | Para | Como |
|---|---|---|
| `apps/web` | `apps/api` | REST e canal ao vivo em `API_ORIGIN` (navegador) e `API_INTERNAL_ORIGIN` (servidor Next, rede do Compose); tipos gerados de `openapi-guest.yaml` |
| `apps/admin` | `apps/api` | REST administrativo; tipos gerados de `openapi-admin.yaml` |
| `api` e `worker` | PostgreSQL | Mesmo banco; o `worker` depende de o `api` estar saudável porque só o `api` coleta mercado |
| `db-migrate` | PostgreSQL | Login dono; roda antes de `api` e `worker` |
| `scripts/verify.sh` | Compose + Playwright de `apps/web` | Sobe o ambiente de teste e roda os specs |
| `apps/web/e2e` (2026-12-06) | `apps/web` e `apps/admin` | Os specs abrem os dois apps (por exemplo `u8-admin-feedback`, `anonymization`, `real-ui`, `zz-admin-default-filter`) e leem a trilha de auditoria no PostgreSQL com `pg` |

Os dois frontends não importam código um do outro (2026-12-06): cada um tem a sua cópia de `TableScroll`, `SiteFooter`,
diálogo, `base58.ts`, `money.ts` do REAL, feature `legal`, tokens e CSS global.

## Dependências externas do backend (Maven)

| Grupo:artefato | Escopo | Por quê |
|---|---|---|
| `org.springframework.boot:spring-boot-starter-web`, `-validation`, `-jdbc`, `-actuator` | compile | Base da API |
| `org.liquibase:liquibase-core` | compile | Migrações |
| `org.postgresql:postgresql` | compile (sem escopo declarado) | Driver |
| `io.micrometer:micrometer-registry-prometheus` | compile | Métricas |
| `org.springdoc:springdoc-openapi-starter-webmvc-api` | compile | OpenAPI |
| `net.logstash.logback:logstash-logback-encoder` | compile | Logs JSON |
| `com.nimbusds:nimbus-jose-jwt` | compile | JOSE |
| `net.javacrumbs.shedlock:shedlock-spring`, `shedlock-provider-jdbc-template` | compile | Execução única de jobs |
| `io.github.resilience4j:resilience4j-retry`, `resilience4j-timelimiter` | compile | Fontes de mercado |
| `org.springframework.boot:spring-boot-starter-test`, `spring-boot-testcontainers` | test | Testes |
| `org.testcontainers:junit-jupiter`, `postgresql` | test | PostgreSQL real nos testes |
| `com.tngtech.archunit:archunit-junit5` | test | Regras de arquitetura |
| `com.mmorrell:solanaj` | test | Carteira e assinatura de teste |

**Dependências banidas** (`maven-enforcer-plugin`, regra `bannedDependencies`): `com.mmorrell:solanaj` nos escopos
compile, runtime, provided e system; `org.bitcoinj`, `org.sol4k` e `software.sava` em compile e runtime. O teste
`ArchitectureTest.theBuildBansTheSolanaSdkOutsideTestScope` confere essa regra no próprio `pom.xml`.

**Sobreposições de segurança** sobre o BOM do Boot 3.5.16: `tomcat.version` 10.1.61, `log4j2.version` 2.25.5,
`postgresql.version` 42.7.14, `kotlin.version` 2.4.21 (só no classpath de teste, via solanaj → okhttp 5). Exceções
EX-001 a EX-013 em `security/exceptions.yml` (Spring Framework 6.2.19 e um falso positivo do Micrometer), todas até
2027-02-09.

## Dependências externas dos frontends (npm)

| Pacote | Tipo | Apps | Por quê |
|---|---|---|---|
| `next` 15.5.28, `react` / `react-dom` 19.2.9 | produção | web, admin | Framework |
| `@wallet-standard/app`, `@wallet-standard/base`, `@wallet-standard/features`, `@solana/wallet-standard-features` | produção | web, admin | Conexão e assinatura de mensagem pela carteira |
| `openapi-typescript`, `typescript`, `eslint`, `eslint-config-next`, `prettier`, `jest`, `jest-environment-jsdom`, `@testing-library/*`, `@types/*`, `ts-node` | dev | web, admin | Build, tipos e testes |
| `@playwright/test`, `pg`, `@types/pg` | dev | web | Ponta a ponta e leitura da trilha nos specs |

Nenhum pacote de RPC Solana, `@solana/web3.js`, `@solana/kit` ou SDK da Jupiter.

Atualização de 2026-12-06: a lista acima continua valendo (relida em `package.json` dos dois apps, mais
`@eslint/eslintrc` 3.3.1 como dependência de desenvolvimento). As dependências de produção são uma **lista fechada**:
o teste "the dependencies of the app are the allowed list" de `src/features/real/real-lint.test.ts` (web, linha 118;
admin, linha 109) compara as chaves de `dependencies` com as 7 entradas exatas. Uma biblioteca de componentes ou de
ícones em `dependencies` (Radix, lucide-react, `clsx`, `tailwind-merge`, `class-variance-authority`) faz esse teste
falhar; o mesmo arquivo também proíbe `@solana/web3.js`, `@solana/kit`, `@solana/spl-token` e `@coral-xyz/anchor` pelo
ESLint (`no-restricted-imports` no bloco REAL).

### Dependências internas dos frontends (2026-12-06)

```mermaid
flowchart LR
  subgraph WEBDEP["apps/web/src"]
    APP["app/*/page.tsx"]
    SHELL["components/shell"]
    COMP["components TableScroll, SimulatedBadge, DesktopOnlyNotice"]
    FEAT["features/*"]
    DASHM["features/dashboard/messages navMessages"]
    REALC["features/real RealBadge, SigningBanner, session-real"]
    LIB["lib api, auth, format, i18n, theme"]
  end
  APP --> FEAT
  FEAT --> SHELL
  FEAT --> COMP
  FEAT --> LIB
  SHELL --> DASHM
  SHELL --> REALC
  SHELL --> LIB
  COMP --> LIB
```

Texto alternativo: no app do convidado, as páginas importam as telas das features; as telas usam a moldura
(`components/shell`), os componentes comuns e as bibliotecas de `lib`. A moldura, por sua vez, importa textos de
`features/dashboard/messages` e o selo, a faixa de assinatura e o estado da sessão REAL de `features/real`, então
`components/shell` depende de duas features. No admin, as páginas importam `features/layout/AdminShell` e a tela da
feature; `features/layout` usa `components/SiteFooter` e `lib/i18n`.

### Dependências dos frontends em 2026-12-10

Atualização da varredura focada do intent `261210-restyle-v2`. A lista fechada de `dependencies` passou a aceitar,
pelo nome exato, os pacotes de interface do redesenho (versões em [technology-stack.md](technology-stack.md)):

| Pacote | Tipo | Apps | Por quê |
|---|---|---|---|
| `@radix-ui/react-dialog`, `react-alert-dialog`, `react-label`, `react-separator`, `react-slot` | produção | web, admin | Primitivas do kit (`dialog`, `alert-dialog`, `sheet`, `label`, `separator`, `asChild` do `button`) |
| `class-variance-authority`, `clsx`, `tailwind-merge` | produção | web, admin | Variantes e `cn()` |
| `lucide-react` | produção | web, admin | Ícones |
| `get-nonce` | produção | web | Nonce do `<style>` da trava de rolagem do Radix sob a CSP estrita |
| `tailwindcss`, `@tailwindcss/postcss` | dev | web, admin | Estilo no build |

O teste "the dependencies of the app are the allowed list" (`src/features/real/real-lint.test.ts`, web linha 157,
admin linha 148) compara as chaves de `dependencies` com 17 nomes no web e 16 no admin; um pacote a mais (por exemplo
`next-themes`) ou a menos faz o teste falhar. O SDK Solana e as bibliotecas de transação continuam proibidos pelo
ESLint do bloco REAL.

```mermaid
flowchart LR
  subgraph WEB2["apps/web/src"]
    LAY["app/layout.tsx"]
    THEME["app/theme.css e globals.css"]
    NP["lib/csp/NonceProvider"]
    SHELL2["components/shell AppShell, TopBar, PrimaryNav, Logo"]
    UI["components/ui kit"]
    CLS["components/screen-classes.ts"]
    UT["lib/utils.ts cn"]
    FEAT2["features/*"]
    DASHM2["features/dashboard/messages"]
    REAL2["features/real RealBadge, SigningBanner, session-real"]
  end
  LAY --> THEME
  LAY --> NP
  FEAT2 --> SHELL2
  FEAT2 --> UI
  FEAT2 --> CLS
  SHELL2 --> UI
  SHELL2 --> DASHM2
  SHELL2 --> REAL2
  UI --> UT
  UI --> NP
  CLS --> UT
  REAL2 --> UI
```

Texto alternativo: no app do convidado, o leiaute raiz importa o CSS (entrada do Tailwind e tema) e envolve tudo no
`NonceProvider`. As telas das features usam a moldura, o kit e os módulos de classes; a moldura usa o kit, os textos da
navegação de `features/dashboard/messages` e o selo, a faixa e o estado da sessão REAL de `features/real`, que por sua
vez usa o `Badge` do kit. O kit e os módulos de classes usam `cn()`; os diálogos do kit dependem do nonce entregue pelo
`NonceProvider`. No admin, a mesma estrutura existe sem o `NonceProvider`, com a moldura em `features/layout`.

## Serviços externos

Estado de 2026-11-13: nenhum em produção. Imagens de contêiner: `postgres:17-alpine`, `eclipse-temurin:21-jdk-alpine`
e `21-jre-alpine`, `node:24-alpine`, todas fixadas por digest. Ações do GitHub fixadas por SHA.

Atualização de 2026-11-21, nas áreas analisadas: o `realexecution` chama a API de cotação e swap da Jupiter e o
`realexits` foi desenhado para a API Trigger da Jupiter (hoje com o adaptador simulado no perfil de teste). O RPC
Solana, o KMS e o TxSigner são usados pelo `botwallet` e pelo `apps/txsigner`, que esta execução não releu. As
dependências Maven e npm, as imagens e as exceções de segurança não foram relidas nesta execução.

Atualização de 2026-12-06: os frontends não chamam nenhum serviço externo além da API (`connect-src 'self'
<API_ORIGIN>`) e da carteira no navegador (Wallet Standard); a imagem `node:24-alpine` dos dois `Dockerfile` continua
fixada por digest.

## Dependências da área das séries (2026-12-11)

| De | Para | Por onde |
|---|---|---|
| `pnl.application.EquityPeakUpdater` | `ledger.api` | `LedgerReadModel` (`lockAccountForMarking`, `balance`, `positions`), eventos `PaperAccountFunded` e `FillRecorded` |
| `pnl.application.PortfolioMarks` | `marketdata.api` | `MarketDataQuery.referencePrice` e `liquidity` |
| `pnl.infra.EquityMarkingJob` | `marketdata.api` | evento `MarketCollectionCompleted` (síncrono, só no mesmo processo) |
| `pnl.application.PnlQueryService` | `ledger.api`, `marketdata.api` | `dailySummary`, `fills`, `openPositions`; `referencePrice` |
| `scanner.domain.ScannerService` | `marketdata.api`, `riskassessment.api` | `MarketListingQuery`, `RiskAssessmentQuery` |
| `bots.worker.CycleMarketReader` | `marketdata.api` | `MarketDataQuery.window` (único chamador) |
| `apps/web` `features/dashboard` | API | `getPnlByMode`, `getRealEligibility`, `listBots`, `listBotTrades`, `getReconciliation`, `listTokens` |
| `apps/web` `features/scanner` | API | `listTokens`, `getTokenAssessment` |
| `scripts/load/pnl-by-mode.mjs` | API | `/pnl/by-mode`, `/real/pnl`, `/bots/{botId}/pnl/lines`, `/pnl/compare` |

Nenhuma série nova precisa de dependência externa nova no backend: os dados vêm do ledger PAPER e das amostras de
mercado já gravadas. No web, um gráfico sem biblioteca não muda a lista de dependências.

## Dependências da área da fidelidade ao canvas (2026-12-13)

Conferido no commit `200ed21`.

### Dentro do `apps/web`

| De | Para | Por quê |
|---|---|---|
| `components/shell/{AppShell,TopBar,PrimaryNav,Logo}` | `features/dashboard/messages` (`navMessages`) | os textos da moldura moram no catálogo do painel |
| `components/shell/{AppShell,TopBar,PrimaryNav}` | `features/real` (`RealBadge`, `SigningBanner`, `useSessionReal`, `realMessages`) | selo REAL, faixa do modo Assinada e o item "Carteira do bot" |
| `components/shell/TopBar` | `features/auth/SignOutButton`, `features/feedback/FeedbackButton`, `components/shell/ThemeToggle` | ações do topo |
| `components/shell/SiteFooter` | `features/legal/messages`, `shell/session-account` | links legais e a versão aceita |
| `features/auth/LoginScreen` | `components/shell/{Logo,ThemeToggle}` | a entrada tem cabeçalho próprio, fora da moldura |
| `features/scanner/ScannerScreen` | `lib/api/guest-api` (`listTokens`, `ScannerFilters`), `features/scanner/{filters,ScannerFiltersForm,ScannerTable,AssessmentPanel,useScannerTrends}` | a lista, os filtros no endereço e o painel |
| `features/bots/BotCreate` → `features/bots/BotWizard` | query `?chain=&mint=` | token vindo de fora do assistente (`scannerToken`) |
| `lib/i18n/messages` | `features/{bots,data-requests,dashboard}/messages` | o catálogo principal importa três catálogos de feature |

### Dentro do `apps/admin`

| De | Para | Por quê |
|---|---|---|
| `features/layout/AdminLayout` | `features/layout/{AdminNav,AdminEntryHeader (BrandMark),KillSwitchBanner,KillSwitchContext,ThemeToggle}`, `components/SiteFooter`, `features/auth/AdminSessionProvider` | a moldura |
| `features/layout/AdminNav` | `lucide-react`, `lib/i18n/messages` (`messages.app`) | itens com ícone |
| `features/legal/LegalPage` | `features/layout/AdminEntryHeader`, `components/SiteFooter` | páginas legais públicas fora da moldura |

### Entre os apps

- `apps/admin/src/components/ui/**` e os arquivos do tema e do script do tema são cópias dos do web; o
  `lib/theme/parity.test.ts` do admin e o `theme.test.ts` do web comparam as cópias; o `font-guard.test.ts` do web
  compara as fontes do admin.

### Backend da lista

| De | Para | Por quê |
|---|---|---|
| `scanner/web/ScannerController` | `scanner/domain/{ScannerQueryParser,ScannerService}`, `identity/api/AuthContext`, `marketdata/api/MarketDataQuery` | validação, lista e a fonte de dados da página |
| `scanner/domain/ScannerService` | `marketdata/api/{MarketListingQuery,PriceHistoryQuery}`, `riskassessment/api/RiskAssessmentQuery` | a página, a variação de 24 h e a avaliação que ainda não existe |
| `scanner/domain/{ScannerQueryParser,ScannerQuery,ScannerCursor}` | `marketdata/api/MarketListingQuery.{Filters,SortField,SortOrder,Position}` | os filtros e a ordem são tipos do contrato do `marketdata` |
| `marketdata/infra/JdbcMarketListingQuery` | tabelas `token`, `market_observation`, `data_source`, `risk_assessment` (do `riskassessment`, leitura única fora do módulo por decisão Q3) | a consulta única da lista |
| `ledger/loadtest/LoadtestTokens` | `marketdata/api/MarketListingQuery` (`new Filters(...)`) | escolhe tokens para o perfil de carga; um campo novo em `Filters` muda este construtor |

### Teste ↔ código que o intent alcança

- `apps/web/e2e/**` lê textos e `data-testid` das telas dos dois apps; `scripts/verify.sh` escolhe as 29 pastas.
- `apps/web/e2e-captures/captures.spec.ts` abre as telas por rota e espera um `data-testid` de cada uma
  (`scanner-filters`, `dashboard-title`, `bots-counter`, `wizard-step`, `bot-state`, `pnl-modes`, `account-details`,
  `invite-code-form`, `status-guests`, …).
- `scripts/load/charts.mjs` chama a rota da lista.

## Dependências da área da fidelidade do app ao canvas (2026-12-16)

### Dentro do `apps/web` (quem herda o quê)

```
globals.css (camada base) ──► todo elemento sem classe de todas as telas (a, p, ul, ol, dl, dd, table, strong, b, th,
                              h1, h2, h3, fieldset, select/textarea sem classe)
theme.css ──► @theme inline ──► todas as classes de cor, raio, fonte e tamanho do kit e das telas
layout.tsx ──► fonts/*.woff2 (next/font/local) ──► --font-plus-jakarta-sans, --font-jetbrains-mono ──► theme.css
components/ui/input.tsx (fieldClasses) ──► native-controls.ts ──► <select>, rádio e caixa das telas
components/ui/card.tsx (cardClasses) ──► real-classes.ts (realPanelClasses e afins) ──► telas do REAL
components/ui/button.tsx (buttonVariants) ──► 45 arquivos de features (Links e botões), ThemeToggle, TopBar
components/ui/page-heading.tsx ──► TopBar ──► AppShell ──► BotsShell, RealArea e todas as telas com sessão
components/screen-classes.ts ──► avisos, títulos, campos, tabelas nativas, pílulas e segmentados de todas as features
components/shell/* ──► features/dashboard/messages (navMessages), features/auth (SignOutButton), features/feedback,
                       features/live, features/real (RealBadge, SigningBanner, useSessionReal)
```

### Entre o `apps/web` e o `apps/admin` (paridade conferida por teste)

| O que | Teste | Regra |
|---|---|---|
| `theme.css` | `apps/web/src/app/theme.test.ts` (e o espelho no admin) | Linha a linha iguais, exceto 5 linhas `admin_*` (`primary` e `ring` nos dois temas, `muted` no escuro) |
| Fontes e `OFL.txt` | `apps/web/src/app/font-guard.test.ts` | Mesmos nomes de arquivo e mesmos bytes nas duas pastas `src/app/fonts/` |
| Kit `components/ui` | `apps/admin/src/lib/theme/parity.test.ts` | Cada arquivo de fonte do kit do admin igual byte a byte ao do web; arquivo só do web é aceito |
| Runtime do tema, `utils.ts`, varredura de termos | `apps/admin/src/lib/theme/parity.test.ts` | `theme.ts`, `useTheme.ts`, `ThemeScript.tsx`, `contrast.ts`, `ThemeToggle.tsx`, `lib/utils.ts`, `prohibited-terms-scan.ts` iguais |
| `globals.css` | nenhum | Os dois arquivos são diferentes: o admin só tem `html`, `body`, `h1` e `:focus-visible` |

### Teste ↔ código que o intent alcança

| Código | Testes que o fixam |
|---|---|
| `globals.css` | `app/styles-guard.test.ts` (só `@apply`; exige os seletores `body`, `:focus-visible`, `h1`, `h2`, `h3`, `a`, `fieldset`, `fieldset label`) |
| `theme.css` | `app/theme.test.ts` (variáveis, valores do canvas, contraste, raios, texto-base, cores soltas, paridade) e os testes de contraste das features |
| `layout.tsx` e `fonts/` | `app/layout.test.tsx` (pesos 400/600/700 e 400/500/600), `app/font-guard.test.ts` (lista de seis arquivos, teto de bytes, origem do 500 do JetBrains Mono, paridade) |
| `components/ui/*` | `badge-alert.test.tsx`, `button.test.tsx`, `fields.test.tsx`, `layout-parts.test.tsx`, `nav-item.test.tsx`, `overlays.test.tsx`, `page-heading.test.tsx` |
| `components/shell/*` | `AppShell.test.tsx`, `TopBar.test.tsx`, `SiteFooter.test.tsx`, `ThemeToggle.test.tsx`, `h1-guard.test.ts`, `lib/shell.test.tsx` |
| Telas | 39 arquivos Jest com `toHaveClass`; 34 specs Playwright (texto, `data-testid`, papéis, `outlineStyle`, largura em 320 e 360 px); `e2e-captures/` |

## Dependências da área dos textos legais (2026-12-20)

### Dentro do backend

- `identity` (documentos legais) → `privacy` pela porta da tabela de retenção (`RetentionTableSource`, servida pelo
  `RetentionCatalog`); `privacy` → `identity` pelas portas `PersonDataPort` e `AccountAnonymizationPort` (J1) e pela
  idempotência comum.
- `privacy` → módulos donos de dado do inquilino pelas portas `TenantErasure` (bots, decisão) e pela porta J3 do
  `feedback`; a anonimização do REAL vem do módulo da carteira do bot.
- `TermsReacceptanceFilter` → `CurrentTerms` e `TermsAcceptanceLookup`; a exceção do REAL fica em
  `identity/domain/realterms/RealTermsRoutes`.

### Entre aplicações

- `apps/web` e `apps/admin` → `GET /api/v1/legal/*` pela origem interna `API_INTERNAL_ORIGIN`, no servidor.
- `apps/web` (convite e `/novo-aceite`) → `GET /api/v1/legal/current` e `POST /api/v1/terms/acceptances`.

### Teste ↔ dado que o intent alcança

- `LegalTextContentTest` e `TermsProhibitedTermsTest` → todas as pastas de `terms/` e
  `apps/web/src/content/prohibited-terms.json`.
- `RetentionConformanceTest` → `RetentionCatalog`, declarações dos expurgos e o `retention.tsv` de toda versão não
  legacy.
- `TermsV3*Test`, `CurrentTermsActivationTest`, `TermsCatalogActivationTest` → a v3 como versão marcada.

### Serviços externos citados pelos textos

AWS (hospedagem e KMS, `us-east-1`), CoinGecko (mercado, sem dado de pessoa), Jupiter e provedores de RPC (REAL), rede
Solana (pública), Phantom e Solflare (no navegador). Detalhe em
[business-overview.md](business-overview.md#contexto-do-intent-261221-textos-legais-2026-12-20).

## Dependências da área do site comercial (2026-12-21)

### Dentro do backend

- `identity/web` (filtros e CORS) → `shared/web` (`FilterOrder`, `ProblemWriter`, `RequestPaths`) e
  `identity/domain/ratelimit`; `CorsConfig` → `IdentityProperties.guestAppOrigin()` e `memetrade.admin.app-origin`.
- `AdminInviteController` → `IdentityAdministration` (porta pública do `identity`), `AdminAccess`, `IdempotencyGuard`,
  `TransactionTemplate`; `InviteService` → `InviteRepository` e a lista de tenants ativos.
- `privacy/domain/RetentionCatalog` → `shared/retention` (as declarações dos expurgos de todos os módulos chegam como
  lista; o `privacy` não depende de nenhum módulo).
- `identity/infra/LegalCatalogReader` → `classpath:terms/` (cada versão não legacy precisa do `retention.tsv`).

### Entre aplicações

- `apps/admin` → API: `/api/v1/admin/**` (CORS do admin) e `/api/v1/legal/**`; tipos de `openapi-admin.yaml`.
- `apps/admin` → `apps/web`: o link do convite usa `GUEST_APP_ORIGIN` (rota `/convite/<código>` do web); os testes de
  paridade e de tema leem arquivos de `apps/web/src`.
- `apps/web` → API: `connect-src` só `API_ORIGIN`; CORS do convidado só com `GUEST_APP_ORIGIN`.
- Um site no domínio raiz seria uma origem nova: nenhuma política de CORS, nenhuma CSP e nenhuma regra do ALB a
  conhece hoje.

### Teste ↔ código que o intent alcança

| Mudança | Testes de lista fechada ou de guarda que a alcançam |
|---|---|
| Rota pública nova | `RouteRegistryTest` (toda rota do OpenAPI no registro), `GuestOpenApiContractTest`/`AdminOpenApiContractTest`, `U7ContractsTest`, `GuestCorsPolicyTest`, `check:api` dos apps, testes da `AuthenticationFilter` e do `IdempotencyKeyFilter` |
| Tabela e expurgo novos | `RetentionConformanceTest`, `PrivacyRetentionConformanceTest`, `RetentionEnforcerDeclarationTest`, um `Migration0038IT` (contagem de changesets), `RuntimeSettingsGuard` (tamanho do pool de agendamento conta cada `@Scheduled`), regras ArchUnit do módulo |
| Texto da política | `LegalTextContentTest`, `TermsProhibitedTermsTest`, os testes que citam versões pelo nome |
| Tela nova no admin | `app/routes.test.tsx`, `app/route-titles.test.tsx`, `features/layout/h1-guard.test.ts`, `lib/i18n/prohibited-terms.test.ts`, piso de 80% do Jest |
| Arquivo copiado entre apps | `apps/admin/src/lib/theme/parity.test.ts`, `src/app/theme.test.ts` dos dois apps, `font-guard.test.ts` |
| Script do tema reaproveitado | `theme-script-guard.test.ts` (texto aprovado e exceção única da `react/no-danger`) |
| Workflows | `WorkflowsTest` (permissões mínimas, ações por SHA); os arquivos de `.github/workflows/` são só do responsável |

### Serviços externos

Nenhum serviço novo hoje. O site comercial pediria CloudFront, S3, ACM (certificado em `us-east-1` cobrindo o domínio
raiz e o `www`) e o DNS do domínio, que hoje o fundador gerencia fora do Terraform.

## Dependências da área do cadastro (2026-12-29)

Lido no commit `c468efa` para o intent `261229-cadastro-usuario`.

### Dentro do backend

- `waitlist` → `identity.api` (`IdentityAdministration`, para emitir o convite), `audit.api` e `shared`. O `identity`
  não depende da `waitlist`: o `EmailAddress` dela não está ao alcance dele.
- `InviteAccountCreation` → repositórios de convite, conta e aceite, `SessionService` e `AuditEventPublisher`, todos na
  transação do `LoginVerificationService`.
- `privacy` → `identity.api` (`PersonDataPort` para o resumo de acesso, `AccountAnonymizationPort` para a exclusão) e as
  portas `TenantErasure` ligadas em `PrivacyConfig` (hoje, seleção do ciclo e fatos de criação dos bots).
- `TermsReacceptanceFilter` → `TermsStatus` do `identity`; `RealTermsRoutes` é a lista fechada das rotas do REAL
  liberadas.
- `memetrade.real.required-terms-version` → versão marcada em `terms/` (`RequiredTermsVersionTest`).

### Entre aplicações

- `apps/web` e `apps/admin` → tipos gerados de `openapi-guest.yaml` e `openapi-admin.yaml`.
- `apps/admin` repete o texto fixo da resposta de exclusão do `AnonymizationService`.
- `apps/web/e2e/`, `apps/web/e2e-captures/` e `scripts/load/` → contas e convites semeados pelo perfil `test`, ou
  linhas inseridas por SQL em `app_user`, `wallet` e `terms_acceptance`.

### Teste ↔ código que o intent alcança

| Mudança | Testes de lista fechada ou de guarda que a alcançam |
|---|---|
| Rota nova (cadastro, usuários, bloqueio) | `RouteRegistryTest`, `U7ContractsTest`, `GuestOpenApiContractTest`, `AdminOpenApiContractTest`, `check:api` dos apps |
| Campo novo no `verify`, no convite ou na conta | Os mesmos de contrato, `AuthVerifyIT`, `InviteVerificationIT`, `AdminInviteRouteIT`, `AccountRouteIT` |
| Tabela ou coluna de cadastro | `Migration0040IT` novo, `AnonymizationMigrationIT`, `MigrationsBackwardCompatIT` |
| Linha nova de retenção | `RetentionCatalogTest` (hoje exatamente 23 linhas), `RetentionConformanceTest`, `PrivacyRetentionConformanceTest`, `RetentionEnforcerDeclarationTest` |
| Textos v6 | `TermsV5ContentTest`, `TermsV5ActivationTest` (a v5 é a única marcada), `RequiredTermsVersionTest`, `TermsProhibitedTermsTest` |
| Exclusão da conta | `NoWalletAddressAfterAnonymizationIT`, `AnonymizationNoWalletLeftIT` |
| Segredo novo | `infra/terraform/tests/services_secrets.tftest.hcl` (conjunto exato por contêiner) |
| Cadastro obrigatório | 106 arquivos de teste da API que usam `AuthFlow`, `TestAccounts` ou `TestInvites`; specs que entram com a conta do smoke |

### Pacotes

Nenhum pacote de CPF, de máscara ou de países está nos apps, e a lista fechada do `real-lint.test.ts` recusa um novo sem
decisão do fundador. Na API, a cifra e o HMAC do JDK bastam sem pacote novo.
