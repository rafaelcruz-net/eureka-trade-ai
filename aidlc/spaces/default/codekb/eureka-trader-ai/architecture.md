# Arquitetura — eureka-trader-ai

## Architecture Analysis

### System Overview

Monorepo com três aplicações e um banco, tudo local:

- `apps/api` — API Spring Boot 3.5 (Java 21), monólito modular por pacote. A mesma imagem roda em três papéis,
  escolhidos por `MEMETRADE_PROCESS` e perfil Spring:
  - `api` (padrão): rotas REST, canal ao vivo, coleta de mercado, recálculo de risco, marcação de patrimônio,
    reconciliação, kill switch, expurgos e jobs de privacidade (21 jobs agendados, `RuntimeSettingsGuard`);
  - `worker` (perfil `worker`): ciclo dos bots a cada slot de 5 min, meia-noite UTC, verificação de fechamento e
    expurgo de decisões (4 jobs); não tem controlador nem porta publicada;
  - `db-migrate` (perfil `migrate`, `ops/MigrationRunner`): aplica o Liquibase com o login dono e termina.
- `apps/web` — app do convidado, Next.js 15 / React 19 (porta 3000).
- `apps/admin` — app do administrador, Next.js 15 / React 19 (porta 3001).
- PostgreSQL 17 com três logins (dono, aplicação, retenção) e papéis de grupo fixos de retenção.

`docker-compose.yml` sobe `postgres`, `db-bootstrap`, `db-migrate`, `api`, `worker`, `web` e `admin`, todos ligados só
em `127.0.0.1`. Não há nuvem, fila, cache, gerenciador de segredos, KMS, RPC Solana nem fornecedor externo: as fontes de
mercado são adaptadores simulados dentro do processo.

**Atualização de 2026-11-21 (varredura focada)**: a descrição acima é a de 2026-11-13. O intent
`261113-trading-real-bot` acrescentou depois os módulos `botwallet`, `riskcontrol/real`, `realexecution` e `realexits`,
o app `apps/txsigner` (assinatura isolada) e o cliente da Jupiter. Esta execução releu a fundo só `bots`, `pnl`,
`ledger`, `realexecution` e `realexits` no backend e as features `bots`, `real` e `dashboard` do app web; `botwallet`,
`riskcontrol/real`, `apps/txsigner`, a infraestrutura e a nuvem não foram relidos e continuam descritos pelo estado
anterior ou não descritos.

**Atualização de 2026-12-01 (varredura focada do intent `261201-bot-delete-discovery`)**: relidos `bots`, `decision`,
`scanner`, `marketdata` (pacote `api`), `riskcontrol` (`api` e a lista de bloqueio REAL), `pnl` (diretório C8 e o caminho
do 404), `administration`, os contratos OpenAPI, `features/bots` e `app/bots` do app web e o app do administrador.
`marketdata` tem hoje a fonte real CoinGecko além das simuladas. O ciclo de vida do bot, o que condiciona uma exclusão e
a seleção de tokens estão em [Bots: exclusão e descoberta](#bots-exclusão-e-descoberta-2026-12-01).

**Atualização de 2026-12-06 (varredura focada do intent `261206-frontend-redesign`)**: relidos a fundo só `apps/web/` e
`apps/admin/` (configuração, rotas, moldura, estilos, tema, middleware, testes que leem o código e a forma como os specs
Playwright localizam elementos). O backend, a infraestrutura e a nuvem não foram relidos; tudo o que este arquivo diz
sobre eles é das execuções anteriores. A moldura visual dos frontends e as travas técnicas de uma troca de visual estão
em [Frontends: moldura visual e travas do redesenho](#frontends-moldura-visual-e-travas-do-redesenho-2026-12-06).

**Atualização de 2026-12-10 (varredura focada do intent `261210-restyle-v2`)**: relidos a fundo só `apps/web/` e
`apps/admin/`. O intent `261206-frontend-redesign` foi construído depois da varredura anterior: os dois apps usam hoje
Tailwind CSS v4, o kit shadcn/ui copiado em `src/components/ui` e um tema escuro único em `src/app/theme.css`. O que
este arquivo diz de 2026-12-06 sobre o CSS global, os tokens, os diálogos e as dependências fica como registro do estado
anterior; o estado atual e as travas da reestilização v2 estão em
[Frontends: tema e travas da reestilização v2](#frontends-tema-e-travas-da-reestilização-v2-2026-12-10). O backend, a
infraestrutura e a nuvem não foram relidos.

**Atualização de 2026-12-29 (varredura focada do intent `261229-cadastro-usuario`)**: relidos a fundo a entrada por
convite, o login, a sessão, o aceite dos termos, a conta e os dados da pessoa no `identity`; o módulo novo `waitlist`; o
catálogo de retenção, a anonimização e o resumo de acesso do `privacy`; as telas correspondentes dos dois apps; e os
segredos e o banco no Terraform. O intent `261221-site-comercial` foi construído depois da varredura anterior: existem o
app `apps/site` e os módulos `waitlist` e `sitevisits`. O estado atual e o que falta para o cadastro estão em
[Entrada por convite, conta e cadastro](#entrada-por-convite-conta-e-cadastro-2026-12-29).

### Architectural Style

**Monólito modular** com fronteiras verificadas por ArchUnit (`apps/api/src/test/java/com/memetrade/architecture/`,
9 classes de teste). Cada módulo tem:

- `api`: interfaces e tipos públicos (os únicos que outros módulos podem importar);
- `domain`: regras puras, sem Spring, JDBC nem web (regra testada em `ledger`, `riskcontrol`, `bots` e `decision`);
- `infra`: JDBC (`JdbcClient`, sem ORM), jobs, configuração;
- `web`: controladores e DTOs;
- às vezes `application`, `worker` ou `loadtest` (este só existe com o perfil `loadtest`).

A integridade crítica fica também no banco: `CHECK (mode = 'PAPER')`, gatilhos append-only sem `SECURITY DEFINER`,
matriz de privilégios por coluna e papéis de grupo para os expurgos. Os eventos entre módulos são síncronos, publicados
pelo `ApplicationEventPublisher` do Spring dentro da transação de quem publica.

Os dois frontends (2026-12-06) são apps Next.js independentes, cada um com o próprio `package.json`, lockfile,
`Dockerfile` e configuração; não há workspace pnpm nem pacote de componentes compartilhado. Dentro de cada app o código
é organizado por feature (`src/features/<feature>`), com páginas finas em `src/app/` e peças comuns em
`src/components/` e `src/lib/`.

### Component Relationships

```mermaid
flowchart LR
  subgraph Navegador
    WEB["apps/web convidado"]
    ADM["apps/admin administrador"]
  end
  subgraph API["processo api"]
    IDN[identity]
    PRV[privacy]
    AUD[audit]
    SCN[scanner]
    MKT[marketdata]
    RSA[riskassessment]
    BOTW["bots web e comandos"]
    LED[ledger]
    PNL[pnl]
    RSC[riskcontrol]
    ADMN[administration]
    FBK[feedback]
  end
  subgraph WRK["processo worker"]
    CYC["bots worker"]
    DEC[decision]
  end
  DB[("PostgreSQL 17")]
  WEB -->|"REST e canal ao vivo"| API
  ADM -->|"REST admin"| API
  SCN --> MKT
  SCN --> RSA
  RSA --> MKT
  BOTW --> LED
  BOTW --> PNL
  CYC --> DEC
  CYC --> RSC
  CYC --> LED
  CYC --> MKT
  CYC --> RSA
  RSC --> MKT
  RSC --> PNL
  PNL --> LED
  PNL --> MKT
  LED --> MKT
  ADMN --> BOTW
  PRV --> IDN
  PRV --> BOTW
  PRV --> LED
  PRV --> FBK
  IDN --> AUD
  LED --> AUD
  RSC --> AUD
  BOTW --> AUD
  API --> DB
  WRK --> DB
```

Texto alternativo: o navegador usa `apps/web` (convidado) e `apps/admin` (administrador), que chamam a API por REST
(e o canal ao vivo no painel). No processo `api`, `scanner` lê `marketdata` e `riskassessment`; os comandos de `bots`
usam `ledger` (financiamento e fechamento) e `pnl` (visão de risco); `administration` comanda `bots` pelo kill switch;
`privacy` lê e aciona `identity`, `bots`, `ledger` e `feedback` por portas públicas; `identity`, `ledger`,
`riskcontrol` e `bots` publicam eventos em `audit`. No processo `worker`, o ciclo dos bots lê mercado e risco, decide
com `decision`, passa pela barreira `riskcontrol` (que lê `marketdata` e `pnl`) e executa em `ledger`. Os dois
processos usam o mesmo PostgreSQL. A lista completa de dependências está em [dependencies.md](dependencies.md).

#### Módulos REAL na área analisada (2026-11-21)

```mermaid
flowchart LR
  subgraph NAV["apps/web"]
    WBOT["features/bots"]
    WREAL["features/real"]
    WDASH["features/dashboard"]
  end
  BOTS["bots: ciclo e comandos"]
  RE["realexecution M6"]
  RX["realexits"]
  LEDR["ledger: RealLedger M2"]
  LEDP["ledger: PaperExecution C15"]
  PNL["pnl"]
  BW["botwallet"]
  RG["riskcontrol: RealRiskGate"]
  JUP["Jupiter API"]
  WBOT -->|"REST /bots e /pnl"| BOTS
  WREAL -->|"REST /real/*"| RE
  WREAL -->|"REST /real/conditional-orders"| RX
  WREAL -->|"GET /real/pnl"| PNL
  WDASH -->|"canal ao vivo e /pnl"| BOTS
  BOTS -->|"bot PAPER"| LEDP
  BOTS -->|"bot REAL: recordDecision"| RE
  BOTS --> RG
  BOTS -->|"saldo e posicoes da carteira"| LEDR
  BOTS --> BW
  RE --> RG
  RE --> BW
  RE -->|"lancamentos order:id"| LEDR
  RE --> JUP
  RE -->|"RealBotOwnership"| BOTS
  RX -->|"implementa PositionExitGuard e RealExitChanges"| RE
  RX -->|"lancamentos conditional:id"| LEDR
  RX --> BW
  PNL -->|"PAPER: LedgerReadModel"| LEDP
  PNL -->|"REAL: settledOrders"| RE
```

Texto alternativo: a feature `bots` do app web fala com o módulo `bots` (rotas de bots) e com o `pnl` (P&L PAPER); a
feature `real` fala com `realexecution`, `realexits` e com o `pnl` (P&L REAL); o painel usa o canal ao vivo do módulo
`bots`. No backend, o ciclo de um bot PAPER executa pelo `PaperExecution` do ledger; o de um bot REAL lê saldo e
posições da carteira do bot pelo `RealLedger`, passa pela barreira REAL e grava a decisão no `realexecution`, que cota e
envia pela Jupiter e lança no ledger REAL com a referência `order:<id>`. O `realexits` implementa as interfaces de
extensão do `realexecution` e lança as vendas condicionais no ledger REAL com a referência `conditional:<id>`. O `pnl`
calcula o P&L PAPER pelo `LedgerReadModel` e o P&L REAL pelas ordens assentadas do `realexecution` (não pelo ledger
REAL).

#### Composição dos frontends (2026-12-06)

```mermaid
flowchart TD
  subgraph WEBAPP["apps/web"]
    MW["middleware.ts CSP com nonce"]
    RL["app/layout.tsx"]
    PROV["ApiProvider, SessionProvider, LiveChannelProvider"]
    DON["DesktopOnlyNotice"]
    PG["app/rota/page.tsx fina"]
    SCR["features/feature/Tela"]
    SH["components/shell/AppShell"]
    NAVW["PrimaryNav, WalletBadge, NoticesRegion, SiteFooter"]
    CSSW["app/globals.css e lib/theme/tokens.ts"]
  end
  subgraph ADMAPP["apps/admin"]
    MWA["middleware.ts CSP com nonce"]
    RLA["app/layout.tsx"]
    PROVA["ApiProvider, AdminSessionProvider"]
    PGA["app/rota/page.tsx fina"]
    ASH["features/layout/AdminShell"]
    ALY["AdminLayout, KillSwitchBanner, SiteFooter"]
    SCRA["features/feature/Tela"]
    CSSA["app/globals.css e lib/theme/tokens.ts"]
  end
  MW --> RL
  RL --> PROV
  PROV --> DON
  PROV --> PG
  PG --> SCR
  SCR --> SH
  SH --> NAVW
  RL --> CSSW
  MWA --> RLA
  RLA --> PROVA
  PROVA --> PGA
  PGA --> ASH
  ASH --> ALY
  ASH --> SCRA
  RLA --> CSSA
```

Texto alternativo: no app do convidado, o middleware gera a CSP com nonce de cada requisição; o leiaute raiz importa o
CSS global, põe o link "Pular para o conteúdo" e envolve tudo nos provedores da API, da sessão e do canal ao vivo, mais o
aviso "só computador". Cada página é fina e monta a tela da feature; as telas logadas se colocam dentro do `AppShell`,
que desenha o cabeçalho, a navegação, a região de avisos e o rodapé legal. No app do administrador, a página fina
envolve a tela no `AdminShell`, que mostra a entrada, o acesso restrito ou o `AdminLayout` (cabeçalho, navegação, faixa
do kill switch e rodapé). Cada app tem o seu CSS global e o seu arquivo de tokens.

### Data Flow

1. **Entrada**: o app pede um desafio (`POST /api/v1/auth/challenge`), a carteira assina a mensagem (Wallet Standard,
   `solana:signMessage`), o app envia a assinatura (`POST /api/v1/auth/verify`). A API confere Ed25519 com o JDK (sem
   SDK Solana), consome o nonce, cria a conta quando há convite e abre a sessão: token de acesso HMAC de 15 min (só na
   memória do navegador) e cookie de renovação HttpOnly, SameSite=Strict.
2. **Mercado**: `MarketCollectorJob` despacha a cada 1 s; cada fonte coleta no seu intervalo (padrão 30 s) com limite
   de 5 s e até 3 tentativas (Resilience4j), fora da transação; a validação e a gravação acontecem numa transação; ao
   final publica `MarketCollectionCompleted`, que dispara o recálculo do risco, a marcação de patrimônio e os
   fechamentos pendentes.
3. **Bots**: no worker, `SlotDispatcher` abre o slot 60 s depois de cada múltiplo de 5 min (ShedLock
   `bots-slot-dispatch`) e roda os ciclos em 4 threads; cada ciclo é **uma transação** (veja o diagrama abaixo).
4. **Contabilidade**: o preenchimento grava ordem, fill, lançamentos, posição, resumo diário e evento de auditoria na
   mesma transação e publica `FillRecorded`, que atualiza o pico de patrimônio no `pnl`. A reconciliação roda a cada
   5 min por pessoa e sob demanda.
5. **Auditoria**: toda ação auditada grava em `audit_outbox` na transação da ação; `AuditRelayJob` (1 s) copia para
   `audit_event` (append-only), com a carteira trocada por HMAC (`wallet_hmac`).
6. **Retenção e privacidade**: jobs diários com ShedLock apagam o que tem prazo, cada um com seu pool e papel de
   retenção; pedidos de titular têm prazos e expurgo próprios; a anonimização é uma ação do administrador.
7. **Página do frontend (2026-12-06)**: toda requisição a uma página passa pelo `middleware.ts`, que gera o nonce e a
   CSP; o leiaute raiz é renderizado por requisição (`dynamic = 'force-dynamic'`) para o nonce valer nos scripts do
   Next.js; a origem da API (`API_ORIGIN`) é lida no servidor e passada ao `ApiProvider` como propriedade, nunca por
   `NEXT_PUBLIC_*`; os dados vêm do navegador pela API tipada, com o token só em memória.

### Estado atual do modo REAL

Nas áreas analisadas em 2026-11-21 (`bots`, `pnl`, `ledger`, `realexecution`, `realexits` e o app web), o REAL existe
e funciona atrás de flags e da liberação da pessoa:

| Camada | Onde | Comportamento hoje |
|---|---|---|
| Bot | `bot.market` (0019, `CHECK (market IN ('PAPER','REAL'))`), `bots/domain/BotMarket` | Escolhido na criação, nunca alterado; `bot.mode` continua `CHECK (mode = 'PAPER')` (0010) e o `BotSummary` devolve sempre `mode = "PAPER"` |
| Criação | `bots/application/BotCommandService.create` | `market = REAL` exige carteira do bot ATIVA (`RealStateQuery`), senão `422 VALIDATION_FAILED` em `market`; a chave de idempotência ganha o sufixo `:REAL` |
| Início e parada | `BotCommandService.start` e `stop` | Bot REAL não financia conta PAPER e não fecha posições ao parar: as posições ficam na carteira do bot e saem por "vender tudo e sacar" |
| Ciclo | `bots/worker/CycleRunner`, `RealCycle`, `application/RealDecisionStep` | Bot REAL decide sobre o saldo operável e as posições da carteira do bot inteira; a decisão é gravada com `decision.mode = 'REAL'`; aprovada pela barreira REAL vira `RealDecisionRequest` PENDING na mesma transação; sem preço do SOL o slot é `REAL_UNAVAILABLE` |
| Ledger | `real_ledger_entry` (0016), `ledger/api/RealLedger` | Tabela própria, append-only, `CHECK (mode = 'REAL')`, por `bot_wallet_id` (sem `bot_id`); `ledger_entry` continua só PAPER |
| Ordens | `real_order`, `real_decision_request`, `real_liquidation` (0019) | `origin IN ('BOT','USER_LIQUIDATION')`; `BOT` exige `bot_id`, `USER_LIQUIDATION` exige `liquidation_id`, sem `bot_id`, só `SELL`; uma ordem em andamento por bot |
| Saídas | `real_conditional_order` (0022), `realexits` | Uma condicional não final por posição (mint) da carteira do bot; sem `bot_id` |
| P&L | `pnl/application/RealPnlService`, `GET /api/v1/real/pnl` | Por pessoa e por mint, sem período e sem bot; não lê PAPER |
| Interface | `features/real/*`, `DashboardRealPnl` | Área `/real` (ativação, depósito e saque, modo, ordens) e cartão REAL no painel, só para quem tem carteira ativa; a criação de bot (`features/bots/BotCreate`) não oferece REAL |

As linhas abaixo são o estado de 2026-11-13. As camadas HTTP (`ModeGuardFilter`), conta, termos, build e arquitetura
não foram relidas nesta execução e podem ter mudado com o intent `261113-trading-real-bot` (por exemplo, os termos v3
com o modo REAL e o `ModeGuardFilter`).

| Camada | Onde | Comportamento em 2026-11-13 |
|---|---|---|
| Banco | `0008-ledger-pnl.sql`, `0009-risk-control.sql`, `0010-bots-decision.sql` | `mode varchar(8) NOT NULL DEFAULT 'PAPER'` com `CHECK (mode = 'PAPER')` em 13 tabelas: `paper_account`, `paper_order`, `fill`, `ledger_entry`, `position`, `pnl_daily`, `equity_peak`, `reconciliation_check`, `order_evaluation`, `order_rejection`, `rejection_reason_detail`, `bot`, `decision` |
| HTTP | `shared/web/ModeGuardFilter` | Qualquer `mode` diferente de `PAPER` na query ou no corpo JSON de `/api/**` → `403 REAL_MODE_UNAVAILABLE`, auditado como `REQUEST_FORBIDDEN` |
| Domínio | `ledger/api/PaperEnums.MODE = "PAPER"`, `PaperExecution` | "PAPER never builds, signs nor sends a transaction" |
| Conta | `identity/domain/account/AccountQueryService` | REAL sempre `UNAVAILABLE` na resposta de `GET /api/v1/account` |
| Interface | `apps/web/src/lib/i18n/messages.ts` (`realMode`) e `AccountScreen` | Linha de texto "Modo REAL: indisponível no beta", nunca um controle |
| Build | `apps/api/pom.xml` (`maven-enforcer-plugin`) | `solanaj`, `bitcoinj`, `sol4k` e `sava` banidos nos escopos de produção; `solanaj` só em `test` |
| Arquitetura | `ArchitectureTest`, `BotsArchitectureTest`, `LedgerArchitectureTest`, `RiskControlArchitectureTest` | Proíbem em produção `KeyPairGenerator`, `PrivateKey`, `PKCS8EncodedKeySpec`, `*Mnemonic*` e os pacotes dos SDKs; proíbem rede e tipos `Signature`/`Keypair`/`Signer` em `bots`, `ledger` e `riskcontrol`; proíbem `java.net` em `marketdata` |
| Termos | `apps/api/src/main/resources/terms/v1` e `v2` | Textos dizem que o modo REAL está indisponível no beta |

### Inventário de dados

Inventário dono deste tema (outros artefatos apontam para cá). Tabelas por migração, com o que as protege.

| Tabela (migração) | Dono | Conteúdo | Proteção e retenção |
|---|---|---|---|
| `tenant`, `app_user`, `wallet` (0001, 0007, 0015) | `identity` | Conta, papel, status (`ACTIVE`, `DISABLED`, `ANONYMIZED`), carteira com endereço único | `uq_wallet_address`; endereço e provedor ficam nulos juntos só com `anonymized_at` |
| `login_challenge`, `user_session`, `session_used_refresh_digest` (0001, 0012) | `identity` | Desafios de login, sessões, digests de renovação usados | Expurgos diários `LoginChallengePurgeJob` e `SessionPurgeJob`, estado em `identity_job_run` |
| `invite`, `terms_acceptance` (0007, 0013) | `identity` | Convites (digest do código) e aceites dos termos (convite ou reaceite) | Aceites sem UPDATE/DELETE/TRUNCATE para a aplicação |
| `idempotency_record` (0002) | `identity` | Chave, escopo, digest e resposta guardada | Limpeza de hora em hora (24 h padrão) |
| `data_source`, `token`, `market_observation`, `observation_sample`, `source_status_mark` (0003, 0006) | `marketdata` | Dados de mercado globais (sem cliente) | Limpeza de histórico de hora em hora |
| `risk_weight_set`, `risk_assessment` (0006) | `riskassessment` | Pesos versionados (um ACTIVE) e última avaliação por token | Globais |
| `audit_outbox`, `audit_event`, `audit_job_run`, `shedlock` (0004, 0005, 0012) | `audit` | Saída e trilha de eventos; `wallet_hmac` | Trilha append-only para todos; DELETE só pelo papel `audit_retention` após 12 meses; saída limpa 7 dias após a entrega |
| `simulation_policy`, `paper_account`, `paper_order`, `fill`, `ledger_entry`, `position` (0008) | `ledger` | Política v1, conta PAPER por bot, ordens, preenchimentos, lançamentos, posições | `mode = 'PAPER'`; `fill` e `ledger_entry` append-only; `paper_order`/`paper_account` sem DELETE; `uq_paper_order_key (tenant_id, mode, idempotency_key)`; um `FUNDING` por bot |
| `pnl_daily`, `equity_peak`, `reconciliation_check` (0008) | `pnl` (`pnl_daily` gravado pelo `ledger`) | Resumo diário, pico de patrimônio, resultados da reconciliação | `mode = 'PAPER'`; pico só sobe; mantém as últimas 100 reconciliações por pessoa |
| `order_evaluation`, `order_rejection`, `rejection_reason_detail`, `risk_purge_run` (0009) | `riskcontrol` | Avaliações (uma por decisão), recusas e motivos | `mode = 'PAPER'`; recusas append-only; avaliações aprovadas com mais de 30 dias apagadas pelo papel `risk_retention` |
| `strategy_template`, `bot_owner`, `bot`, `bot_limits_version`, `bot_cycle`, `bot_holding`, `system_pause_state` (0010) | `bots` | Modelos, bots, limites imutáveis por versão, ciclos por slot, posse dos tokens, pausa do sistema | `bot.mode = 'PAPER'`; `bot_limits_version` imutável; um ciclo por bot e slot |
| `decision` (0010) | `decision` | Decisão explicada com entradas e contexto (JSONB) | `mode = 'PAPER'`; sem UPDATE; HOLD/NO_TRADE apagadas após 30 dias |
| `kill_switch_state`, `kill_switch_change` (0011) | `administration` | Estado único ON/OFF com versão e histórico | Linha única; histórico append-only |
| `feedback_entry` (0011, 0015) | `feedback` | Comentário, tela, pessoa | Apagado após 180 dias pelo papel `feedback_retention`; função `erase_feedback_of_user` para a anonimização |
| `data_subject_request`, `data_subject_verification`, `privacy_job_run` (0014) | `privacy` | Pedidos de titular e verificação por assinatura | Um pedido aberto por tipo e pessoa; expurgo 12 meses após o fechamento |
| `bot.market` (0019) | `bots` | Coluna nova do bot: `PAPER` (padrão) ou `REAL` | Fixa desde a criação |
| `real_ledger_entry` (0016) | `ledger` (M2) | Lançamentos REAL por carteira do bot: `DEPOSIT`, `WITHDRAWAL`, `NETWORK_FEE`, `RENT`, `SWAP_FILL_IN`, `SWAP_FILL_OUT`, `COMPENSATION`, `RESERVE`, `RESERVE_RELEASE`; lamports `bigint`, quantidade `numeric(30,0)`, `reference` (`order:<id>`, `conditional:<id>`, `wd:<id>`, `dep:<assinatura>`) | `mode = 'REAL'`; append-only pela mesma função do ledger PAPER; chave de idempotência única; sinal conferido por `CHECK` e por `RealEntryRules` |
| `real_decision_request`, `real_order`, `real_liquidation` (0019) | `realexecution` (M6) | Fila de decisões dos bots, ordens com estado, cotação, assinatura, saída lida da rede, taxa, quem pagou e aluguel; liquidações da pessoa | Origem `BOT` com `bot_id` ou `USER_LIQUIDATION` sem `bot_id`; índice único de ordem em andamento por bot |
| `real_conditional_order` (0022) | `realexits` | Condicionais por posição (mint) da carteira do bot, com estado, lado executado e assinaturas | Uma não final por posição; sem `bot_id` |
| `decision.mode` (0021) | `decision` | Passa a aceitar `REAL` | As linhas PAPER não mudam |
| `waitlist_request`, `waitlist_daily_total` (0038) | `waitlist` | Pedido de convite do site (e-mail normalizado e instante) e o total de pedidos por dia, sem e-mail | E-mail único; expurgo em 90 dias; apagado quando vira convite ou pelo administrador |
| `site_visit_day` (0039) | `sitevisits` | Total de visitas do site por dia UTC | Nenhuma coluna sobre o visitante; a aplicação não apaga |

Em 2026-12-29 nenhuma tabela guarda cadastro da pessoa: `app_user` tem só tenant, papel, estado e datas, e `invite` não
tem e-mail.

Logs: JSON no stdout, com qualquer palavra Base58 de 32 a 44 caracteres mascarada (`Base58AddressValueMasker`) e
`WalletAddress.toString()` sempre mascarado. Navegador: token de acesso só em memória.

### Como o P&L é calculado hoje

Seção dona deste tema (2026-11-21). Os diagramas estão em [Interaction Diagrams](#interaction-diagrams).

| Aspecto | P&L PAPER | P&L REAL |
|---|---|---|
| Rota | `GET /api/v1/pnl?from&to&botId` (`pnl/web/PnlController`) | `GET /api/v1/real/pnl` (`pnl/web/RealPnlController`), sem parâmetros |
| Serviço | `PnlQueryService.report` em `REPEATABLE READ`, só leitura | `RealPnlService.pnl(tenant, user)` |
| Fonte | Ledger PAPER pelo `LedgerReadModel`: `pnl_daily` para os dias UTC inteiros, `fill` para os dias parciais, `position` para o não realizado | Ordens assentadas do M6 (`RealExecutionPort.settledOrders`: `real_order` com assinatura e estado `CONFIRMED` ou `FAILED`, ordenadas por `updated_at, real_order_id`) e preços de `MarketDataQuery` |
| Granularidade | Por pessoa, com filtro opcional por bot (cada bot tem a sua conta PAPER); linhas por token | Por pessoa; posições por mint da carteira do bot; nenhum filtro por bot |
| Período | `[from, to)`, até 366 dias | Todo o histórico |
| Custo médio | No momento do fill (`ledger/domain/PositionAccounting`): custo total por bot e token, taxa fora do custo, parte vendida `HALF_EVEN` em 6 casas; o realizado fica gravado em cada `fill` | Na leitura (`pnl/real/RealPnlCalculator`): por mint, custo = lamports gastos + taxa (inclusive a paga pela carteira principal no modo Assinada) + aluguel; parte vendida arredondada para CIMA |
| Não realizado | Valor de saída agora (`ExitValuation`, preço de referência) menos o custo; `UNKNOWN` com motivo, nunca zero | Preço em lamports por unidade base = `tokenUsd × 10^9 / (solUsd × 10^decimais)`, 18 casas, para baixo; qualquer peça ausente deixa a posição e o total `UNKNOWN` |
| Unidade | USDC, texto decimal com 6 casas | Lamports, texto inteiro com sinal |
| Ordem FAILED na rede | Não existe (simulado) | Conta só a taxa |
| Venda da liquidação | Não existe | Entra (é um `real_order` com `origin = 'USER_LIQUIDATION'`, sem bot) |
| Venda de saída condicional | Não existe | **Não entra**: `FillPosting` grava `SWAP_FILL_OUT` no ledger REAL sem criar `real_order`, e o P&L não lê o ledger |
| Reconciliação | `ReconciliationService` compara ordens, lançamentos, posições e resumo PAPER | Reconciliação da carteira com a rede no `botwallet`/U5 (fora desta execução); o P&L REAL não é conferido com o ledger REAL por nenhum teste encontrado |

Consequências para o P&L REAL por bot:

- a origem por bot existe em `real_order.bot_id` para as ordens `BOT`; a liquidação e a condicional não têm bot;
- o ledger REAL e as posições (`RealLedger.positions`, `RealPositions`) são da carteira do bot, compartilhada por todos
  os bots REAL da pessoa;
- o ciclo de um bot REAL vende a posição inteira do mint na carteira (`RealCycle.order`, ramo SELL), inclusive o que
  outro bot comprou, e o `PositionExitGuard` cancela a condicional da posição antes de qualquer venda a mercado;
- dois custos médios REAL convivem: `RealPositions` (só a perna em SOL, parte vendida para baixo, usado pela barreira e
  pelo ciclo) e `RealPnlCalculator` (SOL + taxa + aluguel, parte vendida para cima, usado pelo P&L).

### Key Design Decisions

- **Migrações fora da API** (ADR-0002): o login de aplicação não tem DDL; só `db-migrate`, com o dono, aplica o
  Liquibase. Migrações seguem expand-contract, com rollback declarado e `MigrationsBackwardCompatIT`.
- **Proteção no banco além do código**: gatilhos append-only, `CHECK` de modo, matriz de colunas atualizáveis por
  login, papéis de grupo para os expurgos e um pool de 1 conexão por expurgo, entregue por ArchUnit só à classe dele.
- **Ciclo do bot numa transação**: decisão, barreira e execução PAPER são atômicas (`Propagation.MANDATORY` em
  `OrderGate` e `PaperExecution`); uma falha técnica desfaz tudo e o slot é gravado como `FAILED` em outra transação,
  sem repetição.
- **Barreira que falha fechada** (ADR de U6 no código): toda exceção de mercado, risco ou banco é relançada, nunca vira
  aprovação.
- **Duas fontes simuladas e o valor conhecido mais recente** (ADR-0004); **indicador de risco em validação** com pesos
  versionados (ADR-0005).
- **Sem agregação de recusas** (ADR-0003): todo 403 grava um `REQUEST_FORBIDDEN`.
- **Registro de rotas por escopo de dados** (`tenancy/route-registry.yml`, 72 entradas): rotas `CLIENT` e `ADMIN`
  exigem teste negativo nomeado.
- **Contrato gerado**: OpenAPI gerado do código e versionado; tipos dos frontends gerados do OpenAPI; a CI compara.
- **Processos separados por anotação** (`@ProcessRole`): um job só existe no seu processo, verificado por
  `ProcessRoleContextIT`.
- **Frontends sem biblioteca de UI (2026-12-06)**: os dois apps usam só HTML semântico, CSS global com variáveis e
  componentes próprios; as dependências de produção são uma lista fechada de 7 pacotes, conferida por teste
  (`features/real/real-lint.test.ts`), para nenhuma biblioteca de transação chegar ao navegador.
- **CSP estrita por nonce (2026-12-06)**: o app do convidado só aceita estilos de arquivo próprio ou com o nonce; o do
  administrador aceita estilo inline (limitação R-07 registrada no código).
- **Frontends com Tailwind CSS v4 e shadcn/ui (2026-12-10)**: o item "Frontends sem biblioteca de UI" acima deixou de
  valer com o intent `261206-frontend-redesign`. Hoje o tema mora num arquivo só por app (`src/app/theme.css`, igual nos
  dois), o kit é copiado em `src/components/ui` (igual nos dois), as classes passam por `cn()` e as variantes por `cva`;
  a lista fechada de dependências de produção foi ampliada por nome exato (17 pacotes no web, 16 no admin) e continua
  conferida por teste. A CSP de cada app não mudou; o app do convidado entrega o nonce da requisição ao Radix
  (`NonceProvider`, `get-nonce`).

### Improvement Opportunities

- A política de simulação v1 existe duas vezes (`ledger` no banco e `riskcontrol/domain/SlippageEstimate.V1` no código),
  mantidas iguais por teste.
- O frescor do preço tem dois limites: 60 s na barreira e 5 min no preenchimento.
- As fronteiras de módulo são verificadas por ArchUnit módulo a módulo, sem uma regra única que cubra os módulos novos
  automaticamente.
- Não há fila nem worker de execução assíncrona: tudo o que o PRD §12 prevê para execução e reconciliação on-chain
  ainda não tem lugar na arquitetura. (Estado de 2026-11-13; o `realexecution` passou a ter fila de decisões e jobs de
  execução no worker.)
- (2026-11-21) O P&L REAL não lê o ledger REAL: as vendas condicionais ficam de fora e nenhum teste confere o P&L REAL
  contra o ledger REAL.
- (2026-11-21) O custo médio REAL existe em duas versões com regras de custo e de arredondamento diferentes
  (`RealPositions` e `RealPnlCalculator`).
- (2026-11-21) O ledger, as posições e as condicionais REAL são por carteira do bot, sem `bot_id`; atribuir resultado a
  um bot exige partir de `real_order.bot_id` e ratear o que não tem bot.
- (2026-11-21) O bot guarda o modo em `market` e mantém `mode` fixo em `PAPER`; o contrato `BotSummary` expõe os dois.
- (2026-12-06) Os tokens do tema existem duas vezes em cada app (`tokens.ts` e o `:root` do CSS) e duas vezes entre os
  apps; o CSS global é plano (cerca de 90 classes no web) e cada feature reaproveita classes de outras.
- (2026-12-06) Três implementações de diálogo no web e duas no admin, com comportamentos de foco parecidos e marcação
  diferente (`div role="dialog"` ou `<dialog>` nativo).
- (2026-12-10) Os dois itens acima foram tratados pelo redesenho: o tema saiu do `tokens.ts` para o `theme.css` e os
  diálogos passaram ao Radix. Ficaram os invólucros das features (`features/bots/Dialog.tsx`,
  `features/real/components/ModalDialog.tsx`, `apps/admin/src/components/Dialog.tsx`, `AdminActionDialog.tsx`), que
  mantêm as propriedades antigas por cima do kit.
- (2026-12-10) O leitor de cores dos testes (`lib/theme/contrast.ts`, `themeColors`) lê só o primeiro bloco `:root` do
  tema; uma segunda paleta ficaria fora dos testes de contraste sem mudar esse helper.
- (2026-12-10) Restam cores fora do tema: `src/app/icon.svg` do web (azul e fundo do tema escuro escritos à mão) e a
  sobreposição `bg-black/60` dos diálogos e do painel lateral.

### Pontos de extensão e bloqueios para o Trading REAL

Registro histórico de 2026-11-13, antes da construção do intent `261113-trading-real-bot`; o estado atual das áreas
analisadas está em [Estado atual do modo REAL](#estado-atual-do-modo-real).

| Peça existente | Reaproveitável | Limite atual |
|---|---|---|
| `MarketSourceAdapter` (C19) | Porta pronta para um adaptador real (preço, liquidez, decimais) | Só `sim-a`/`sim-b` aceitos (`MarketDataProperties.KNOWN_SOURCES`); `java.net` proibido em `marketdata` |
| `OrderGate` (C14) e `LimitChecks` | Limite por ordem, exposição, slippage, liquidez, frescor, intervalo, duplicidade, perda diária, drawdown | Saldo e exposição lidos do ledger PAPER; slippage estimado pela política simulada; motivo `INSUFFICIENT_PAPER_BALANCE` |
| `PaperExecution` (C15) | Forma do contrato (resultado selado, idempotência por chave, recusa como resultado) | Exige a transação do ciclo; nunca envia nada |
| Ledger append-only, compensação, reconciliação | Modelo de lançamentos, chave única com `mode`, gatilhos | `CHECK (mode = 'PAPER')`; reconciliação só com fatos internos |
| Kill switch | Estado único, histórico, aplicação com trava e reconciliação a cada 30 s | Só pausa bots; não cancela transações enviadas nem ordens fora da plataforma |
| Idempotência comum | `IdempotencyGuard` com operações fechadas no enum `IdempotentOperation` | Operações REAL não existem |
| Auditoria | Outbox na transação, trilha de 12 meses | `AuditEventValidator` recusa a chave `signature` e sequências Base58 de 80 a 90 caracteres (assinatura de transação) e trata palavras Base58 de 32 bytes como carteira |
| Processo `worker` | Lugar natural para jobs de execução e reconciliação | Pool de 14 conexões e 4 threads de agendamento dimensionados para o ciclo PAPER |
| Login por assinatura | Ed25519 nativo, nonce de uso único | `chain: solana:mainnet` fixo na configuração |

### Bots: exclusão e descoberta (2026-12-01)

Seção dona deste tema, escrita na varredura focada do intent `261201-bot-delete-discovery` (commit `d625870`). Ela
substitui, nas áreas relidas, o que as seções anteriores dizem sobre `bot.mode`, o P&L REAL por bot e a origem de mercado
(hoje existem `GET /api/v1/pnl/by-mode`, `/pnl/compare`, `/bots/{botId}/pnl/lines`, o diretório C8 e a fonte real
CoinGecko ao lado das simuladas).

#### Ciclo de vida do bot hoje

| Peça | Onde | Comportamento |
|---|---|---|
| Estados | `bots/api/BotState` | `DRAFT`, `VALIDATED`, `ACTIVE`, `PAUSED`, `CLOSING_PENDING`, `STOPPED` (terminal); mesmo nome no Java, JSON e banco (`bot_state_ck`) |
| Status | `bots/domain/BotStatus` | Estado + conjunto de `PauseReason`; `PAUSED` se e só se houver motivo (`bot_paused_ck`) |
| Motivos de pausa | `bots/api/PauseReason` | `PERSON`, `DAILY_LOSS`, `DRAWDOWN`, `SYSTEM`, `ADMIN_RELEASED`, `WAITING_ACTIVE_SLOT` |
| Transições | `bots/domain/BotStateMachine` (função pura) | `validate` DRAFT→VALIDATED; `edit` VALIDATED→DRAFT; `start` VALIDATED→ACTIVE (kill switch e limite de 3 ativos); `pause`/`pauseBy`; `resume`; `liftSystem`; `midnight`; `stop` ACTIVE/PAUSED→STOPPED ou CLOSING_PENDING; `closingCompleted`; `anonymizeStop`; qualquer outra é `INVALID_TRANSITION` (409) |
| Comandos | `bots/application/BotCommandService` | `create`, `saveDraft` (passos 1 a 4), `start`, `pause`, `resume`, `stop`, `changeLimits`; cada um é UMA transação READ COMMITTED com `lock_timeout` 2 s, travas na ordem global (`LockOrder`) antes da reivindicação da chave de idempotência (`IdempotencyGuard`) |
| Rota | `POST /api/v1/bots/{botId}/commands/{command}` | Só `start`, `pause`, `resume`, `stop` (`COMMANDS`); não há `delete` nem rota `DELETE` |
| Tela | `apps/web/src/features/bots/states.ts` | `validCommands`: VALIDATED→`start`; ACTIVE→`pause`,`stop`; PAUSED→`resume`,`stop`; DRAFT, CLOSING_PENDING e STOPPED sem ação |
| Auditoria | `bots/infra/BotAudit` e `audit/api/AuditActions` | `BOT_CREATED`, `BOT_REAL_CREATION_REFUSED`, `BOT_STARTED`, `BOT_PAUSED`, `BOT_RESUMED`, `BOT_DAILY_LOSS_CLEARED`, `BOT_LIMITS_CHANGED`, `BOT_STOPPED`, `BOT_CLOSING_PENDING`, `BOT_SYSTEM_PAUSE_LIFTED`; na transação da mudança (outbox); repetição idempotente não publica; não há ação de exclusão |

#### O que impede ou condiciona uma exclusão

| Fato | Onde | Consequência para o intent |
|---|---|---|
| Nenhum `DELETE` de `bot` no código; nenhuma coluna `deleted_at` | `bots/infra/JdbcBotRepository`, `0010-bots-decision.sql` | A exclusão lógica precisa de coluna (expand-contract) ou de um estado novo; o `CHECK bot_state_ck` lista os seis estados |
| FK para `bot (bot_id)` | `bot_limits_version`, `bot_cycle`, `bot_holding`, `decision` (0010) | Apagar de verdade exige que essas linhas não existam ou sejam apagadas antes |
| `bot_limits_version` imutável | gatilho `bot_limits_version_immutable` (UPDATE ou DELETE) em 0010 | Um VALIDATED PAPER já tem a versão 1 de limites; só um DRAFT (ou um REAL validado, que não grava limites) fica sem ela |
| `bot_id` sem FK | `paper_account` e filhas (0008), `order_evaluation`/`order_rejection` (0009), `real_decision_request`/`real_order` (0019) | O histórico PAPER e REAL guarda o id; ledger, `fill` e `real_ledger_entry` são append-only por gatilho; apagar o bot deixaria órfãos ou é bloqueado |
| Privilégios | `infra/postgres/bootstrap/10-roles.sql` | O login de aplicação recebe `DELETE` por padrão em `public`; as proteções são os gatilhos e as revogações por tabela (0008, 0016) |
| Lista e contagens | `JdbcBotRepository.list`, `count`, `countActive` | Filtram só tenant, pessoa, estado e `market`; um bot excluído aparece até que a consulta mude |
| Diretório do P&L (C8) | `JdbcBotRepository.directory`, `BotDirectoryImpl` | Inclui ACTIVE, CLOSING_PENDING, PAUSED e STOPPED (este como `REMOVED`), nunca DRAFT/VALIDATED; é a fonte do P&L por bot e por modo (`PaperModeBlockReader`, `RealBotPnl`) |
| Ciclo e jobs | `activeDispatch`, `botsWith`, `activeOrPaused` | O worker só roda ACTIVE; jobs da meia-noite e do kill switch leem PAUSED/ACTIVE; STOPPED já fica fora |
| Bot REAL parado | `BotCommandService.stop`, `pnl/api/RealBotHoldings` | Parar não vende: a quantidade própria do bot fica na carteira do bot compartilhada; "sem posição aberta" precisa vir de `RealBotHoldings` (lido fora de transação) |
| 404 de outra conta | `BotQueries`/`LockOrder.lockBot` filtram tenant e pessoa → `BotNotFoundException` → `404 NOT_FOUND` (`BotWebErrors`) | Sem auditoria; só `PnlController.refuseNotFound` chama `BotDirectory.ownedByAnotherTenant` e audita `TENANT_MISMATCH`, e a regra ArchUnit `ONLY_THE_404_PATH_ASKS_OTHER_TENANTS` restringe esse chamador |

#### Seleção de tokens e descoberta hoje

| Peça | Onde | Comportamento |
|---|---|---|
| Seleção do bot | `bots/domain/TokenSelection` | Até 10 tokens explícitos e até 5 regras; `isEmpty()` quando os dois estão vazios; guardada em `bot.token_selection` (JSONB) |
| Regra | `decision/domain/SelectionRule` | Campo `LIQUIDITY`, `VOLUME_24H`, `HOLDERS`, `AGE_MINUTES` ou `RISK_SCORE`; operador `GTE`/`LTE` (inclusivo); valor decimal não negativo |
| BR1.3 no passo 1 | `BotConfigValidator.selection` | Seleção vazia → `422` com `tokenSelection` "Escolha pelo menos um token ou uma regra de seleção."; mint Base58 e rede `solana` obrigatórios |
| BR1.3 na validação | `BotCommandService.validate` | Repete a recusa da seleção vazia antes de DRAFT→VALIDATED (PAPER e REAL) |
| BR1.3 na tela | `apps/web/src/features/bots/validation.ts`, `BotWizard.tsx` (`selectionEmpty`) | Mesma recusa no navegador |
| Resolução no ciclo | `decision/domain/TokenSelectionResolver.resolve` | Explícitos primeiro; depois os tokens do scanner que passam em TODAS as regras (campo `Unknown` deixa o token de fora), por liquidez decrescente e mint, até 10 no total; por fim os tokens com posição aberta, sem repetir |
| Leitura do scanner no ciclo | `bots/worker/CycleMarketReader.listed` | Só quando há regras; uma página de 100 (`LISTING_PAGE`) por liquidez decrescente, sem filtros no banco (`Filters.none()`), na hora do ciclo |
| Listagem | `marketdata/api/MarketListingQuery` | Foto por `snapshotAt`, filtros inclusivos (`minLiquidity`, `maxAgeMinutes`, `minVolume24h`, `minHolders`, `maxRiskScore`, `sourceId`), ordem por campo com `unknown` por último, `excludedByUnknown` |
| Scanner do convidado | `scanner/domain/ScannerService`, `GET /api/v1/scanner/tokens` | Mesmos filtros pela query; 503 `SOURCE_UNAVAILABLE` com todas as fontes FAILED; idade e cobertura calculadas, `unknown` nunca zero |
| Fontes | `marketdata/infra/simulated`, `marketdata/infra/coingecko` | Simuladas e a fonte real CoinGecko (descoberta de pools novos e em alta a cada 5 min, até 50) |
| Lista de bloqueio REAL | `real_blocked_token`, `riskcontrol/real`, `RealAdminController` `/api/v1/admin/real/token-blocks` | Global (sem tenant); a barreira REAL recusa a COMPRA de token bloqueado (`TOKEN_NOT_ELIGIBLE`/`BLOCKED`); não filtra a seleção do ciclo nem o scanner |
| Configuração ajustável pelo administrador | — | Não existe tabela, rota, contrato nem tela de filtro padrão; as configurações do administrador são o kill switch (banco) e as do REAL (liberação, teto, bloqueio de token) |

Com a seleção vazia, o resolvedor hoje devolve só os tokens com posição aberta; com regras, o filtro já funciona de ponta
a ponta. A descoberta automática pode, portanto, reaproveitar o resolvedor (regras padrão no lugar das regras do bot),
mas o ciclo precisa ler a listagem também quando a seleção é vazia.

### Frontends: moldura visual e travas do redesenho (2026-12-06)

Seção dona deste tema, escrita na varredura focada do intent `261206-frontend-redesign` (commit `182af9b`). Ela vale
para `apps/web/` e `apps/admin/`; as seções acima sobre os frontends descrevem estados anteriores das features.

#### Como o visual é montado hoje

| Peça | App do convidado (`apps/web`) | App do administrador (`apps/admin`) |
|---|---|---|
| Leiaute raiz | `src/app/layout.tsx`: `lang="pt-BR"`, link "Pular para o conteúdo" (`skip-to-content-link`), provedores da API, sessão e canal ao vivo, `DesktopOnlyNotice`, `dynamic = 'force-dynamic'` | `src/app/layout.tsx`: `lang="pt-BR"`, `robots` sem indexação, link de pular (`admin-skip-to-content`), provedores da API e da sessão, `force-dynamic` |
| Moldura das telas (fora dela: entrada, convite, novo aceite, termos e privacidade no web; termos e privacidade no admin) | `components/shell/AppShell.tsx` (cabeçalho com nome do app, etiqueta "MODO PAPER (simulado)" ou PAPER + `RealBadge`, `PrimaryNav`, `FeedbackButton`, `WalletBadge`, `SignOutButton`; `SigningBanner` no modo Assinada; `NoticesRegion`; `LiveChannelAnnouncer`; `main#conteudo` rotulado pelo h1; `SessionSiteFooter`); usado por painel, scanner, bots (`BotsShell`), P&L, conta e REAL (`RealArea`, `ActivationScreen`) | `features/layout/AdminShell.tsx` decide entre entrada (`AdminSignIn`), "Acesso restrito" e `AdminLayout` (cabeçalho com nome, navegação de 8 links, carteira, "Sair"; `KillSwitchBanner`; `main#conteudo`; nota fixa "sem acesso a dados dos convidados"; `SiteFooter`) |
| Navegação | `PrimaryNav`: "Painel", "Scanner", "Bots PAPER", "P&L PAPER", ("Carteira do bot" com selo REAL, só com o REAL ligado), "Conta"; `aria-current="page"` no item da tela; `data-testid` `app-nav-<seção>-link` | Links Estado, Convites, Kill switch, REAL, Feedback, Pedidos, Filtro padrão, Metas; `data-testid` `admin-nav-*`; sem `aria-current` |
| CSS | `src/app/globals.css` (897 linhas): variáveis `:root`, reset, elementos (`button`, `button.secondary`, `table.scanner`, `main` até 1440 px), cerca de 90 classes por tela, 5 blocos `@media (max-width: 767px)` | `src/app/globals.css` (457 linhas): mesmas variáveis mais `--banner-background`, cerca de 40 classes, 2 blocos `@media` |
| Tokens | `src/lib/theme/tokens.ts`: 12 cores (`background`, `surface`, `surfaceRaised`, `text`, `textMuted`, `accent`, `focus`, `danger`, `warning`, `unknown`, `border`, `real`), `textPairs` (15 pares) e `contrastRatio` | `src/lib/theme/tokens.ts`: as mesmas cores mais `bannerBackground`, 15 pares |
| Fontes e ícones | Pilha do sistema (`system-ui`, `Segoe UI`, `Roboto`); ícones são caracteres (◇, ◆, ⚠, ≠, ?) com `aria-hidden` | Igual |
| Diálogos | `features/bots/Dialog.tsx` (`div role="dialog"`, trava de foco manual, Esc), `features/real/components/ModalDialog.tsx` (`<dialog>` nativo com `showModal`, `dialog` ou `alertdialog`), `features/feedback/FeedbackDialog.tsx` | `components/Dialog.tsx` (igual ao dos bots do web), `features/real/components/AdminActionDialog.tsx` (`<dialog>` nativo) |
| Tabelas largas | `components/TableScroll.tsx` (`role="region"`, `aria-label`, `tabIndex=0`), 27 usos | `components/TableScroll.tsx`, 8 usos |
| Dicas de termo e valor | `Term` (CSS `:hover`/`:focus`), `MarketValueCell` (estado React, `role="tooltip"` filho da célula com `hidden`) | — |
| Textos | `src/lib/i18n/messages.ts` (catálogo único) + `messages.ts` em `bots`, `dashboard`, `data-requests`, `legal`, `pnl`, `reacceptance`, `real` | `src/lib/i18n/messages.ts` + `legal/messages.ts`, `real/messages.ts` |

Nenhum componente dos dois apps usa `style={…}`; todo o visual vem de `className` (474 usos no web, 115 no admin) e do
CSS global.

#### Travas técnicas que não são CSS

| Trava | Onde | Efeito numa troca para Tailwind v4 e shadcn/ui |
|---|---|---|
| CSP do web sem estilo inline | `apps/web/src/middleware.ts`, `buildCsp`: `style-src 'self' 'nonce-…'`; `font-src 'self'`; `img-src 'self' data:`; `connect-src 'self' <API_ORIGIN>` | A folha do Tailwind servida pelo próprio app passa; um atributo `style="…"` no HTML do servidor é bloqueado; fontes e ícones só de arquivos do próprio app; o middleware repassa o nonce ao Next.js nos cabeçalhos `x-nonce` e `Content-Security-Policy` da requisição |
| CSP do admin | `apps/admin/src/middleware.ts`: `style-src 'self' 'unsafe-inline'` (R-07), `Permissions-Policy`, `Cache-Control: no-store` em toda página | Estilo inline aceito |
| Lista fechada de dependências | `features/real/real-lint.test.ts` dos dois apps (teste "the dependencies of the app are the allowed list") | `dependencies` precisa ser exatamente `@solana/wallet-standard-features`, `@wallet-standard/app`, `base`, `features`, `next`, `react`, `react-dom` |
| Regras de ESLint por pasta | `eslint.config.mjs` dos dois apps | Proibições de número, `bigint`, armazenamento e envio em P&L, bots, painel e REAL; `react/no-danger`; `src/components/ui` só pega as regras globais |
| Sem configuração do PostCSS | nenhum `postcss.config.*`; `pnpm.overrides` fixa `postcss` 8.5.28 | Tailwind v4 precisa do plugin `@tailwindcss/postcss` num arquivo novo |
| Cobertura | `jest.config.ts`: `collectCoverageFrom` `src/**/*.{ts,tsx}`, piso de 80% de linhas | Componentes copiados para `src/components/ui` entram no cálculo |
| Specs Playwright | `apps/web/e2e/` | Dependem de `data-testid`, textos, papéis, `<select>` nativo, estrutura de tabela e da dica dentro da célula (ver [code-quality-assessment.md](code-quality-assessment.md#riscos-para-o-intent-261206-frontend-redesign)) |

### Frontends: tema e travas da reestilização v2 (2026-12-10)

Seção dona deste tema, escrita na varredura focada do intent `261210-restyle-v2` (commit `6dab7e7`). Para o estado
atual, ela substitui a seção de 2026-12-06 acima, que descreve os apps antes do redesenho.

#### Como o visual é montado hoje

| Peça | App do convidado (`apps/web`) | App do administrador (`apps/admin`) |
|---|---|---|
| Entrada do CSS | `src/app/globals.css` (95 linhas): ordem das camadas `theme, base, components, utilities`, `@import 'tailwindcss'`, `@import './theme.css'` e regras por elemento só com `@apply` na camada `base` (títulos, listas, `strong`, links, `select` e `textarea` sem classe, `fieldset`) | `src/app/globals.css`: as mesmas importações, com a camada `base` só para `html`, `body` e `:focus-visible` |
| Tema | `src/app/theme.css` (131 linhas): `:root` com `color-scheme: dark`, 20 cores (`background` `#0b0f17`, `foreground` `#e6e9ef`, `card` `#111827`, `popover` `#1a2231`, `sidebar` `#111827`, `muted` `#1a2231`, `muted-foreground` `#a3acba`, `border` `#2a3444`, `input` `#66728a`, `primary` `#6ea8fe`, `ring` `#ffd166`, `destructive` e `loss` `#f87171`, `gain` `#4ade80`, `real` `#f59e0b`, `unknown` `#c4b5fd`, `warning` `#ffcc66` e os `*-foreground`) e `--radius` 0,5 rem; `@theme inline` liga cada variável a uma cor do Tailwind (`secondary` e `accent` reaproveitam `muted`); `@theme` define `--font-sans`, `--font-mono` e 6 animações de 150 a 200 ms; bloco `prefers-reduced-motion` que zera tudo | o mesmo arquivo, byte a byte |
| Fontes | `next/font/google` no `app/layout.tsx`: Inter (400, 500 e 600, variável `--font-inter`) e JetBrains Mono (400, `--font-jetbrains-mono`), `display: swap`, baixadas no build e servidas pelo app | igual |
| Kit | `src/components/ui`: `alert`, `alert-dialog`, `badge`, `button` (variantes `default`, `secondary`, `outline`, `ghost`, `destructive`, `link`), `card`, `dialog`, `input`, `label`, `native-controls` (classes para `<select>`, rádio e caixa nativos), `separator`, `sheet`, `skeleton`, `table`; 5 arquivos de teste | cópia igual |
| Classes compartilhadas | `components/screen-classes.ts` (aviso com lateral colorida por tom, títulos, lista de definição, tabela simples, ações, valor `unknown`, cor do sinal) e `features/real/components/real-classes.ts` | `components/screen-classes.ts` |
| Moldura | `AppShell`: barra lateral fixa de 240 px a partir de 1280 px (`Logo` e `PrimaryNav`); `TopBar` fixo no topo com o botão "Menu" e o `Sheet` abaixo de 1280 px, `Logo`, selo do modo, `FeedbackButton`, `WalletBadge` e `SignOutButton`; `SigningBanner`, `NoticesRegion`, `LiveChannelAnnouncer`, `main#conteudo` até 1200 px e `SessionSiteFooter` | `AdminLayout`: barra lateral com o nome em texto e `AdminNav` (com `aria-current`; uma linha rolável abaixo de 1280 px), topo com "Menu" e `Sheet`, "Administração", carteira e "Sair", nota "sem dados dos convidados", `KillSwitchBanner`, `main#conteudo` e `SiteFooter` |
| Selos | `components/ui/badge.tsx` com 4 variantes: `simulated` (contorno), `real` (âmbar cheio), `unknown` (contorno violeta, itálico) e `state` (fundo `muted`, padrão); o símbolo vem da tela (`SimulatedBadge`, `RealBadge`, `OrderStateBadge`, `MarketValueCell`, `AssessmentPanel`) | o mesmo componente |
| Diálogos | Radix por trás de invólucros que mantêm as propriedades antigas (`features/bots/Dialog.tsx`, `features/real/components/ModalDialog.tsx`); a trava de rolagem leva o nonce | `components/Dialog.tsx` e `features/real/components/AdminActionDialog.tsx` sobre o kit; sem nonce (CSP com `'unsafe-inline'`) |
| Ícones | `lucide-react` (14 nomes em uso, com `aria-hidden`) e símbolos Unicode nos selos | `lucide-react` |
| Ícone da aba | `src/app/icon.svg` ("M" azul sobre o fundo escuro, cores escritas à mão) | nenhum |

#### O que a reestilização v2 encontra

| Pedido do intent | Estado no código | Trava |
|---|---|---|
| Tema claro padrão e escuro opcional, com os mesmos papéis de cor | Uma única paleta, escura, no `:root`, com `color-scheme: dark` | `themeColors` (`lib/theme/contrast.ts`, igual nos dois apps) lê só o primeiro `:root`; os testes de contraste e de paridade dependem dele |
| Botão "Tema escuro" com a escolha no navegador | Não existe; nenhum código grava em `localStorage` (o `token-store` só documenta a proibição para o token) | O bloco REAL do ESLint proíbe `localStorage` em `src/features/real/**` e `src/app/real/**`; o botão cabe na moldura (`components/shell/TopBar.tsx`, `features/layout/AdminLayout.tsx`) |
| Tema aplicado antes da primeira pintura, com o nonce | Não existe script de tema | `react/no-danger` em todo `src/**` nos dois apps barra `dangerouslySetInnerHTML`; nenhum app tem pasta `public/`; a CSP do web aceita script só com o nonce e `'strict-dynamic'`; o `layout.tsx` do web já lê `x-nonce`, o do admin não (o middleware do admin também o repassa); `layout.tsx` fica fora da cobertura do Jest |
| Sem pacote novo de produção | Lista fechada em `features/real/real-lint.test.ts` (17 pacotes no web, 16 no admin, que não tem `get-nonce`) | `next-themes` ou outro pacote faz o teste falhar |
| Plus Jakarta Sans nos textos | Inter | Trocar o import nos dois `layout.tsx`, a variável lida por `--font-sans` e o mock de `next/font/google` dos dois `jest.setup.ts`, que só conhece `Inter` e `JetBrains_Mono`; `theme.test.ts` confere `--font-sans: var(--font-inter)` |
| Selo com seis variantes, sem ícone | 4 variantes; símbolos `◇`, `◆`, `○` a `⊘` e `•` postos pelas telas, todos `aria-hidden` | Os specs leem o texto (`SIMULADO`, `REAL`, `MODO PAPER (simulado)`) com `toContainText`, que inclui o texto escondido do leitor de tela; nenhum spec procura os símbolos; os testes Jest dos selos precisam ser conferidos |
| Nenhum CSS escrito à mão | Só `globals.css` e `theme.css` | `app/styles-guard.test.ts` (web) e `app/styles.test.ts` (admin) recusam declaração fora de `@apply` no `globals.css` e as classes antigas; `app/durations.test.ts` limita as durações a 200 ms |
| Marca grafite do admin | Nome em texto, sem marca nem ícone de aba | Nenhuma trava de teste; o `admin-app-name` é lido pelos testes |

### Séries para os gráficos do canvas (2026-12-11)

Releitura focada do intent `261211-canvas-charts` em `pnl`, `ledger` (leitura pública), `marketdata`, `scanner`, nas
migrações, nos contratos OpenAPI, nas features `dashboard` e `scanner` do `apps/web` e no cenário de carga
`pnl-by-mode`, no commit `c4b3d80`. Nada nesta seção substitui as seções anteriores; ela descreve o que existe hoje para
alimentar séries temporais.

#### O que o código guarda hoje

| Dado | Onde | Granularidade | Retenção | Observação |
|---|---|---|---|---|
| Patrimônio PAPER | `equity_peak` (dono: `pnl`) | uma linha por bot: `peak_equity`, `peak_at`, `last_equity`, `last_equity_at` | sem histórico | `last_equity` NULL quando um preço não é confiável; o pico só sobe (gatilho `equity_peak_guard`) |
| Resultado PAPER por dia | `pnl_daily` (dono: `ledger`, lido por `LedgerReadModel.dailySummary`) | bot, token e dia UTC: realizado, taxas, `fill_count` | sem expurgo | só realizado; o não realizado é calculado na hora com o preço atual |
| Preço por fonte | `observation_sample` (dono: `marketdata`) | token, fonte, campo e balde de 5 min (`PRICE`, `LIQUIDITY`, `VOLUME_24H`, `HOLDERS`) | 24 h, apagado toda hora às :07 UTC | um balde sem amostra é `UNKNOWN`; o valor exibido é resolvido entre fontes por `FieldResolver` |
| Valor atual por campo | `market_observation` | token, fonte e campo | substituído a cada coleta | base do scanner e do C11 |
| Modelo resolvido | `market_token_resolved` | token | atualizado a cada 60 s pelo worker | não tem preço (liquidez, volume, holders e criação) |

Nenhuma rota devolve série: o `openapi-guest.yaml` (69 operações) não tem esquema de série, histórico ou variação em
24 h. É o que a Unit `u5-canvas-charts` do intent `261210-restyle-v2` registrou ao terminar sem mudança de aplicação.

#### Como o patrimônio PAPER é marcado

- A conta PAPER é **por bot** (`paper_account.bot_id` é a chave). "Série por conta" no código é série por bot; a visão
  da pessoa soma os bots PAPER dela, sem nunca tocar no REAL (`ALWAYS` separar os modos; `NEVER_SUM_MODES`).
- `EquityPeakUpdater` (`pnl.application`, `@Transactional(MANDATORY)`) grava o patrimônio em três momentos: no
  financiamento (`PaperAccountFunded`, pico inicial igual ao valor financiado), em cada preenchimento (`FillRecorded`,
  na mesma transação, conta já travada) e na marcação.
- `EquityMarkingJob` (`pnl.infra`, papel API, ShedLock `pnl-equity-marking`, `lockAtMostFor` 5 min) visita as contas
  `OPEN` e `CLOSING` (`LedgerReadModel.accountsToMark`), uma transação por conta, travando a conta com
  `lock_timeout` de 1 s (`memetrade.ledger.job-lock-timeout`); conta travada é pulada na rodada. Roda depois de cada
  `MarketCollectionCompleted` e a cada 60 s (`memetrade.ledger.marking-fallback-interval`).
- Patrimônio = saldo USDC + valor líquido de saída de cada posição aberta (`EquityCalculator`, `PortfolioMarks`,
  política de spread e taxa vigente). Qualquer posição sem preço, com preço velho ou sem liquidez deixa o patrimônio
  vazio (`Optional.empty()`), nunca zero.
- Com a fonte real, a coleta roda no **worker** (`CoinGeckoCollectorJob`, papel WORKER) e publica o evento lá; o
  `EquityMarkingJob` vive na API e só escuta eventos do próprio processo. Na mainnet a marcação acontece então pelo
  fallback de 60 s. Com as fontes simuladas (`MarketCollectorJob`, papel API, a cada 30 s) o evento chega à API.

#### Onde uma série horária pode nascer

- **Patrimônio PAPER por hora**: a leitura já existe (`EquityPeakUpdater.equityNow` ou `last_equity`/`last_equity_at`
  de `equity_peak`); falta a tabela da série e um job horário com ShedLock. O `last_equity` pode ter até 60 s de idade
  e pode estar vazio; a série precisa guardar a lacuna como desconhecida. A soma por pessoa só é conhecida quando todos
  os bots PAPER da pessoa têm valor naquela hora. A diferença entre patrimônio e resultado (P&L) é o valor financiado
  (`PaperAccountFunded.amount`); a tela de P&L mostra resultado, não patrimônio.
- **Preço por token por hora (7 dias)**: as amostras de 5 min ficam 24 h em `observation_sample`; um job horário pode
  resolver o preço exibido da última hora (mesma regra do `FieldResolver`) antes da limpeza, sem chamada nova à
  CoinGecko. Os tokens do scanner são os que têm observação nas últimas 24 h de uma fonte ativa: com a CoinGecko, até
  50 descobertos mais os observados por outros módulos (`WatchedTokens`); com as simuladas, 200 por fonte.
- **Variação em 24 h**: não existe campo; sai da série horária de 7 dias (ou das amostras de 24 h).

#### Travas que o código novo encontra

- **Fronteiras**: `pnl` lê o ledger só por `LedgerReadModel`; `scanner` lê o mercado só por `marketdata.api`. As
  regras ArchUnit de fronteira cobrem `identity`, `marketdata`, `scanner`, `audit` e `riskassessment`; o `pnl` tem as
  suas (`PnlViewsArchitectureTest`, `ModeBoundaryArchitectureTest`, `NeverSumModesArchitectureTest`).
- **Modos**: só `pnl.modeview` vê os dois modos e nunca calcula com eles; os tipos de `pnl.api` que começam com `Real`
  e todos os tipos de `ModePnlDtos` precisam estar numa lista fechada (PAPER, REAL ou neutro) do teste
  `theListsAreClosedAndDisjoint`. Uma série só PAPER fica fora do `modeview`.
- **Agendamento**: um thread por método `@Scheduled`, contado à mão no `application.yml` (API: 23, guarda mínima 22) e
  no `application-worker.yml` (31, guarda de 31 a 33); um job novo sobe o número e a `RuntimeSettingsGuard`. Jobs e
  rotas novas entram em `tenancy/route-registry.yml` (rota de cliente com `negativeTest`, rota global sem tenant).
- **Expurgo**: o modelo é o de `MarketHistoryCleanup` (ShedLock, lotes de 10 000, uma transação por lote, métricas
  `*_deleted_total`, `*_duration_seconds` e contagem em gauge); os expurgos de dados de cliente sensíveis usam papéis de
  retenção com gatilho (`risk_retention`, `audit_retention`).
- **Determinismo**: `Clock` injetado (ArchUnit proíbe `now()`), sem ponto flutuante em `marketdata` e `scanner`,
  decimal exato no P&L.
- **Web**: nenhuma biblioteca de gráfico; a lista de dependências de produção é fechada (`real-lint.test.ts`); a CSP
  estrita e o ESLint proíbem `style`. Um gráfico cabe como SVG próprio, com cores do tema por classe.

### Frontends e a lista do scanner: fidelidade ao canvas (2026-12-13)

Varredura do intent `261213-canvas-fidelity` no commit `200ed21` (código dos apps igual ao `b08d6de`).

#### Como a moldura e os textos são montados hoje

- **Web**: `components/shell/AppShell.tsx` monta a barra lateral fixa de 232 px a partir de 1280 px (`xl:pl-58`), com
  `Logo` e `PrimaryNav`, e a coluna com `TopBar`, a faixa de assinatura do REAL, `NoticesRegion`, o anúncio do canal ao
  vivo, `main#conteudo` (até 1200 px) e `SessionSiteFooter`. O `TopBar` tem o botão "Menu" (abre o `Sheet` abaixo de
  1280 px), o `Logo` repetido abaixo de 1280 px, o selo do modo ("MODO PAPER (simulado)" ou "PAPER" ao lado do selo
  REAL), "Tema escuro", "Enviar feedback", a carteira abreviada e "Sair". **O h1 de cada tela fica dentro da tela**
  (por exemplo `scanner-title` em `ScannerScreen`, `dashboard-title` em `DashboardHeader`), e o `main` é rotulado por
  ele (`aria-labelledby={titleId}`). Subir o h1 para o topo, como no canvas, muda o lugar do elemento que o `main`
  referencia e que os specs procuram por `data-testid`.
- **Menu do web sem ícone**: `PrimaryNav` escreve só o texto de `navMessages.items`. O admin já tem o padrão com ícone:
  `features/layout/AdminNav.tsx` declara `ADMIN_NAV_ITEMS` com um `LucideIcon` por item.
- **Admin**: `features/layout/AdminLayout.tsx` monta a barra lateral (marca `BrandMark`, "MemeTrade Admin",
  "Administração" e `AdminNav`), o topo com "Menu", o rótulo "Administração", "Tema escuro", "Administrador <carteira>",
  "Sair" e a nota fixa `admin-no-personal-data` numa linha inteira, a faixa do kill switch, o `main` e o `SiteFooter`.
  A entrada (`features/auth/AdminSignIn.tsx`) e as páginas legais (`features/legal/LegalPage.tsx`, públicas, com
  `AdminEntryHeader` e `SiteFooter`) ficam fora dessa moldura.
- **Tipografia**: as fontes são arquivos WOFF2 servidos pelo próprio app por `next/font/local` (`app/layout.tsx`): Plus
  Jakarta Sans 400, 600 e 700 e JetBrains Mono 400 e 600, iguais byte a byte nos dois apps. O h1 fora do assistente usa
  `pageTitleClasses` (24 px, peso 600) de `components/screen-classes.ts`; o h1 do scanner usa peso 700 direto na tela.
  O corpo usa o tamanho padrão do Tailwind (16 px), e o menu usa 15 px (`text-[0.9375rem]`).
- **Textos**: todo texto vem de catálogo (ver [business-overview.md](business-overview.md)); os componentes de
  `src/components/ui` não têm texto próprio.

#### Como a lista do scanner é lida hoje

`ScannerController` (`GET /api/v1/scanner/tokens`, papel API) passa os parâmetros a `ScannerQueryParser.parse`, que
aceita uma lista fechada (`ACCEPTED`: `cursor`, `limit`, `sort`, `order`, `minLiquidity`, `maxAgeMinutes`,
`minVolume24h`, `minHolders`, `maxRiskScore`, `sourceId` e `tenantId`, este ignorado) e recusa qualquer outro
parâmetro com `400 VALIDATION_FAILED`. O resultado é um `ScannerQuery` (filtros `MarketListingQuery.Filters`, ordem,
cursor e tamanho). `ScannerService.list` fixa o instante da foto (ou o reaproveita do cursor), chama
`MarketListingQuery.list(ListingRequest)` e lê a variação de 24 h da página inteira numa só chamada a
`PriceHistoryQuery.change24h`. `JdbcMarketListingQuery.build` monta UMA consulta com CTEs: `live` (fontes ligadas e não
FAILED, de `ListingMembership`), `cand` (tokens da tabela `token` observados nas últimas 24 h), `pivot` (valor mais
recente de cada campo por subconsulta indexada), `scored` (avaliação guardada), `classified` (falha e `unknown` de cada
filtro), `counted` (total, excluídos por `unknown` e novos) e a página por comparação de tupla depois do cursor, nunca
`OFFSET`. Os filtros são parâmetros ligados; a coluna da ordem vem de um enum fechado.

#### Onde uma busca de token entraria

- **Parâmetro**: um nome novo em `ScannerQueryParser.ACCEPTED`, lido e validado pelo `Reader` (um texto com padrão
  fechado, como o `sourceId` usa `SOURCE`), e uma anotação `@RequestParam` com `@Parameter` em
  `ScannerController.list`, porque o `openapi-guest.yaml` é gerado das anotações e comparado com o arquivo versionado
  (`GuestOpenApiContractTest`).
- **Transporte até a consulta**: dois caminhos. (a) Um campo novo no record `MarketListingQuery.Filters`: entra no
  `filtersDigest` do cursor (`ScannerQuery.filtersDigest`), no `anyActive()` (que liga a métrica
  `scanner_excluded_by_unknown` e, no web, a mensagem de lista vazia com filtros), mas muda o construtor usado por
  `ScannerQueryParser`, `ledger/loadtest/LoadtestTokens` e pelos testes (`ScannerServiceTest`, `ScannerIT`,
  `ScannerListQueryIT`, `ScannerCursorTest` usam `Filters.none()`). (b) Um campo no `ListingRequest`, fora dos filtros:
  não mexe nos construtores dos filtros, mas o digest do cursor precisa recebê-lo à parte, senão um cursor de outra
  busca seria aceito.
- **SQL**: o lugar natural é a CTE `cand` (`where %s` sobre a tabela `token`, colunas `symbol varchar(32)` e
  `mint varchar(44)`), antes do pivô, o que reduz as subconsultas por token. A tabela `token` não tem índice em
  `symbol` (só `token_pk (chain, mint)`, `token_listing_order_idx` e `token_first_seen_idx`); um mint exato usa a chave.
  A busca não muda a regra de pertencer à lista (`ListingMembership`), que a série de preço horário também usa.
- **Limite por pessoa**: a lista, a tendência e o histórico de preço dividem o grupo `scanner` do
  `ScannerRateLimitFilter` (`SCANNER_RATE_LIMIT_PER_MINUTE`, 60 por minuto). Uma busca disparada a cada tecla
  consumiria esse limite; uma busca por envio do formulário cabe nele.
- **Contrato do web**: `ScannerFilters` e `listQuery` em `apps/web/src/lib/api/guest-api.ts` (o `listQuery` repassa
  toda entrada de `filters` com valor), e o estado dos filtros no endereço em `features/scanner/filters.ts`
  (`FILTER_NAMES`, `fromSearchParams`, `toSearchParams`). Os tipos de `schema.d.ts` são gerados do contrato
  (`check:api`).
- **Portão de carga**: a lista do scanner já é uma das leituras pesadas do cenário `charts`
  (`scripts/load/charts.mjs`, `SCANNER_LIST_ROUTE = '/api/v1/scanner/tokens?limit=100'`, uma leitura a cada 15 s por
  pessoa, p95 de no máximo 1 s). Mudar o código da rota aciona o portão do `load-test` para publicar.

#### Travas que o trabalho encontra

- O `team.md` congelava os textos e a estrutura que os specs leem numa troca de visual; este intent muda essa regra
  para si (a decisão do fundador vira prática no estágio de descoberta de práticas).
- O `keyboard.spec.ts` chega do h1 "Entrar" (focado ao abrir) ao botão `login-connect-phantom` em até 10 Tabs, e na
  lista do scanner ao primeiro valor `[data-testid^="scanner-price-"][data-status]` em até 30 Tabs; ícones, campos ou
  links novos antes desses pontos mudam essas contagens.
- O `LoginScreen.test.tsx` confere que do h1 um Tab vai ao botão de conectar; um painel de apresentação à esquerda não
  pode pôr um elemento focável antes do botão sem mudar esse teste.
- A dica própria de `MarketValueCell` (`role="tooltip"` filho da célula) é lida pelo `keyboard.spec.ts`.
- A suíte `e2e-captures` só fotografa o admin no tema claro (`themesOf` devolve `['light']` para `u4-admin`), embora
  o admin já tenha o script do tema; e não fotografa o detalhe do token nem a entrada do admin.

### O app do convidado e a fidelidade ao canvas (2026-12-16)

Releitura do `apps/web` no commit `6d0ecfc` para o intent `261216-web-canvas-fidelity`. O visual de uma tela é a soma de
cinco camadas, todas no próprio app; nada vem da API.

#### Como o visual de uma tela é montado hoje

```mermaid
flowchart TD
    Base["globals.css: camada base (a, p, ul, ol, dl, dd, table, strong, th, h1 a h3, fieldset)"]
    Theme["theme.css: paletas, raios, fontes, texto-base"]
    Fonts["layout.tsx + fonts/*.woff2 (next/font/local)"]
    Kit["components/ui: button, card, input, label, table, alert, badge, dialog, sheet"]
    Shared["screen-classes.ts, real-classes.ts, dashboard/layout.ts"]
    Shell["components/shell: AppShell, TopBar, PrimaryNav, SiteFooter"]
    Screens["features/*: telas"]
    Admin["apps/admin: theme.css, fonts, components/ui"]
    Fonts --> Theme
    Theme --> Base
    Theme --> Kit
    Kit --> Shared
    Kit --> Shell
    Shared --> Screens
    Shell --> Screens
    Base --> Screens
    Theme -.-|paridade linha a linha| Admin
    Fonts -.-|mesmos arquivos| Admin
    Kit -.-|mesmos bytes| Admin
```

Texto alternativo: as fontes alimentam o tema; o tema alimenta a camada `base` e o kit; o kit alimenta as classes
compartilhadas e a moldura; as telas usam as classes compartilhadas, a moldura e, para todo elemento sem classe, a
camada `base`. O tema, as fontes e o kit têm cópias no `apps/admin` conferidas por teste; a camada `base` não.

- **Camada `base`**: no Tailwind v4, a camada `base` perde para `components` e `utilities`, então uma classe da tela
  ganha da regra por elemento. Mas uma regra só é desfeita se a classe mexer na mesma propriedade: nenhuma classe do kit
  desliga o sublinhado, então `<Link className={buttonVariants()}>` herda `underline` da regra `a`; um `<p>` com
  `text-sm` continua com `my-4`. É assim que o app ficou diferente do admin (que não tem essas regras) sem que os testes
  percebessem.
- **Tema**: as cores já são as do canvas nas duas paletas; faltam as sombras (o tema não declara nenhuma), e a cor de
  link (`--link`) existe, mas quase nenhum link a usa.
- **Kit**: o mesmo código no web e no admin. Os tamanhos de hoje (campo de 14 px, rótulo 14/500, título de cartão
  18/600, botão 600, cartão com 20 px de respiro, aviso com raio 20 e faixa lateral) diferem da escala do canvas; o
  admin foi aprovado com esse kit.
- **Classes compartilhadas e telas**: cada feature combina o kit com `screen-classes.ts` (avisos, títulos, grupos,
  tabelas nativas, pílulas e segmentados) e o REAL com `real-classes.ts` (largura, cartões, caixas e opções próprios).
- **Moldura**: barra lateral de 232 px, topo com o h1 da tela e o selo do modo, conteúdo até 1200 px, rodapé legal.

#### Decisões que o desenho de hoje impõe ao intent

- **Tirar a camada `base`** desfaz de uma vez margens, recuos, marcadores, negrito, sublinhado e moldura de `fieldset`
  em todas as telas; cada tela passa a depender só das classes da prancheta. O `styles-guard.test.ts` exige hoje esses
  seletores.
- **Mudar o kit ou criar variante do app**: mudar um arquivo do kit exige a mesma mudança no admin (paridade byte a
  byte). Duas saídas que o teste aceita: uma variante nova no arquivo comum, que o admin não usa (o admin recebe o
  arquivo e não muda de visual), ou um arquivo novo só do web em `components/ui`.
- **Sombras e cor de link no tema**: uma variável nova no `theme.css` do web exige a mesma linha no `theme.css` do admin
  (paridade linha a linha), ou a mudança na lista `ADMIN_ROWS` do teste.
- **Fonte 500**: o arquivo entra nos dois apps (a pasta de fontes é comparada) e passa do teto de bytes do
  `font-guard.test.ts`.
- **CSP**: tudo por classe do Tailwind e variável do `@theme`; nada de `style`.

#### Travas que o trabalho encontra

| Trava | Onde | Efeito |
|---|---|---|
| Seletores exigidos na camada `base` | `app/styles-guard.test.ts` | Tirar `h2`, `h3`, `a`, `fieldset`, `fieldset label` muda o teste |
| Paridade do tema | `app/theme.test.ts` (web e admin) | Variável nova também no admin |
| Paridade do kit | `apps/admin/src/lib/theme/parity.test.ts` | Arquivo comum igual nos dois; arquivo só do web aceito |
| Fontes | `app/font-guard.test.ts`, `app/layout.test.tsx` | Lista de seis arquivos, teto de 107.520 bytes, pasta do admin igual, pesos fixos |
| Classes nos testes | 39 arquivos Jest com `toHaveClass` | Mudam com o kit, sem apagar caso |
| h1 só na moldura | `components/shell/h1-guard.test.ts` | Tela com moldura não escreve `<h1` |
| Sem estilo inline | ESLint e CSP do middleware | Sombra e medida do canvas viram classe ou variável |
| Capturas | `e2e-captures/captures.spec.ts` | Sem filtro por tela |

### Textos legais, aceite e dados pessoais (2026-12-20)

Seção da varredura do intent `261221-textos-legais`. Os fatos de dado pessoal estão em
[business-overview.md](business-overview.md#contexto-do-intent-261221-textos-legais-2026-12-20).

#### Como um texto legal chega à tela

```mermaid
flowchart LR
  CAT["terms/vN/ (classpath)"] --> READER["LegalCatalogReader"]
  READER --> ACT["LegalActivation (na subida)"]
  ENV["memetrade.legal.* (campos de implantação)"] --> ACT
  RET["RetentionCatalog (privacy)"] -. conferido por teste .-> CAT
  ACT --> DOCS["ActiveLegalDocuments"]
  DOCS --> CTRL["LegalDocumentsController /api/v1/legal/*"]
  DOCS --> TERMS["CurrentTerms"]
  TERMS --> FILTER["TermsReacceptanceFilter"]
  TERMS --> ACCEPT["TermsAcceptanceService"]
  CTRL --> WEB["apps/web /termos e /privacidade (servidor)"]
  CTRL --> ADMIN["apps/admin /termos e /privacidade"]
  CTRL --> REAC["apps/web /novo-aceite e convite"]
```

Texto do diagrama: cada pasta `terms/vN/` é lida pelo `LegalCatalogReader` na subida da API. A `LegalActivation`
escolhe a versão vigente efetiva com o relógio e os campos de implantação. O resultado (`ActiveLegalDocuments`) alimenta
as rotas públicas `/api/v1/legal/*`, a porta `CurrentTerms`, a trava de novo aceite e o serviço de aceite. Os dois apps
montam `/termos` e `/privacidade` no servidor a partir dessas rotas; o convite e `/novo-aceite` também as leem. O
`retention.tsv` de cada versão é conferido contra o `RetentionCatalog` por teste.

#### Regras da ativação (`LegalActivation`)

- Uma pasta só entra se tiver `version.properties` válido e os arquivos exigidos: termos e aviso de risco sempre; numa
  versão não legacy também `privacy.txt`, os dois resumos (5 a 7 tópicos) e `retention.tsv` (4 colunas separadas por
  tabulação). Cada texto não legacy começa com `## Título`; parágrafos são separados por linha em branco; nada é
  interpretado como marcação. Até 200 KB por arquivo e 100 seções por versão.
- Exatamente uma pasta tem `current=true`. Ela vale se estiver revisada (`legalReviewedAt` e `legalReviewedBy`, ou
  `legacy=true`), se o `effectiveAt` já passou e, quando `memetrade.legal.require-publishable` está ligado (produção,
  `infra/terraform/main.tf`), se os três campos de implantação estão preenchidos. Senão, vale a versão ativável mais
  recente anterior a ela; sem nenhuma, a API não sobe.
- Hoje, com `require-publishable` ligado e um campo vazio, a v3 é ignorada e a v1 legacy (só PAPER, provisória) volta a
  ser a vigente.
- Um texto novo é sempre uma pasta nova (`terms/v4/`), nunca uma edição.

#### Aceite e novo aceite

- Na entrada por convite, a conta nasce com um aceite `INVITE` da versão vigente; o app manda a versão que a pessoa
  leu e a API recusa uma versão desatualizada.
- Quando a vigente muda, todo convidado sem aceite dela recebe `403 TERMS_REACCEPTANCE_REQUIRED`, menos nos prefixos
  permitidos (`/api/v1/legal/`, `/api/v1/terms/acceptances`, `/api/v1/account`, `/api/v1/auth/logout`,
  `/api/v1/auth/refresh`, `/api/v1/privacy/`) e na exceção do REAL (`GET /api/v1/real/bot-wallet` e as rotas de
  saque). Os bots PAPER ativos continuam rodando no worker.
- `POST /api/v1/terms/acceptances` grava um aceite `REACCEPTANCE` (idempotente, uma linha por pessoa e versão, sem
  `UPDATE` nem `DELETE`) e publica `TERMS_ACCEPTED` sem a carteira.

#### Decisões que o desenho de hoje impõe ao intent

- O texto novo entra como dados, sem mudança de código, desde que siga as regras acima e passe nos testes do catálogo
  (`LegalTextContentTest`, `TermsProhibitedTermsTest`, `RetentionConformanceTest`).
- Mudar um prazo de retenção no texto é mudar o `RetentionCatalog`, a propriedade do expurgo e o `retention.tsv`
  juntos.
- Os campos de local de armazenamento, transferência internacional e e-mail do encarregado não ficam no texto: vêm de
  variáveis de ambiente e aparecem numa caixa própria da página.
- A faixa "Ambiente de testes PAPER: todas as operações do beta são simuladas" é fixa nos dois apps e não vem do
  catálogo.

### Superfície pública, convites e borda na nuvem (2026-12-21)

Fatos lidos no commit `cbb6f99` para o intent `261221-site-comercial` (site estático no domínio raiz, pedido de convite
e contagem de visitas pela API, tela "Lista de espera" no admin).

#### Como uma rota pública da API é montada hoje

Não há Spring Security: a cadeia é de filtros `OncePerRequestFilter` numa ordem fixa
(`apps/api/src/main/java/com/memetrade/shared/web/FilterOrder.java`):

| Ordem | Filtro | O que faz numa rota pública |
|---|---|---|
| `CORRELATION` | `CorrelationIdFilter` | `X-Correlation-Id` em toda resposta |
| `SECURITY_HEADERS` | `SecurityHeadersFilter` | `nosniff`, `X-Frame-Options: DENY`, `Referrer-Policy: no-referrer`, `Cache-Control: no-store` em toda resposta |
| `CORS` | `CorsFilter` com `AdminCorsPolicy.combined` | uma única fonte: documentos legais (origens do web e do admin, só `GET`/`HEAD`, sem credenciais) → rotas do admin → rotas do convidado → `/api/v1/**` só com a origem do web; o primeiro padrão que casa vence |
| `LEGAL_RATE_LIMIT` | `LegalDocumentsRateLimitFilter` | 60 pedidos por minuto e IP em `/api/v1/legal/**`, contador próprio, `429 RATE_LIMITED` com `Retry-After` |
| `AUTHENTICATION` | `AuthenticationFilter` | pula `PUBLIC_ROUTES` (desafio, verificação e renovação), `OPTIONS`, `GET /api/v1/invites/{código}` e `GET`/`HEAD` em `/api/v1/legal/`; o resto sem token é `401` |
| `ADMIN_ROUTE` | `AdminRouteFilter` | sem sessão passa; token de convidado em `/api/v1/admin/**` é `403`; token de admin em rota de convidado é `403` |
| `TERMS_REACCEPTANCE` | `TermsReacceptanceFilter` | sem principal passa |
| `RATE_LIMIT` | `ScannerRateLimitFilter` | limite por pessoa, só com sessão |
| `IDEMPOTENCY_KEY` | `IdempotencyKeyFilter` | todo `POST`, `PUT`, `PATCH` e `DELETE` sob `/api/v1/` exige `Idempotency-Key` UUID, exceto as duas renovações |

O IP do cliente vem só do `ClientIpResolver` (`X-Forwarded-For` lido da direita para a esquerda, só quando o par
direto está em `TRUSTED_PROXIES`); a isenção das redes internas dos limitadores compara só o par direto. Os contadores
ficam na memória de cada instância da API.

#### Convites hoje

- Domínio em `identity/domain/invite/`: código de 256 bits em base64url (43 caracteres); só o SHA-256 e os 4 últimos
  caracteres são gravados; estados `PENDING`, `USED`, `EXPIRED` (derivado no instante), `REVOKED`; validade de 1 hora a
  30 dias; o convite pertence a um tenant `ACTIVE` escolhido pelo administrador (a única rota que recebe tenant do
  cliente, `tenantFromClient: true` no `route-registry.yml`).
- `AdminInviteController`: emissão e revogação numa transação com o mecanismo comum de idempotência; a resposta
  guardada não tem o código, então uma repetição nunca o mostra.
- Admin: `features/invites/` (lista, `IssueInviteDialog` que monta o link com `GUEST_APP_ORIGIN`, `RevokeInviteDialog`).
  Não há e-mail no convite nem envio de e-mail no projeto.

#### Os frontends e a CSP

- `apps/web/src/middleware.ts`: nonce novo por requisição; `script-src 'nonce-…' 'strict-dynamic'`,
  `style-src 'self' 'nonce-…'`, `connect-src 'self' <API_ORIGIN>`, `font-src 'self'`, `img-src 'self' data:`,
  `frame-ancestors 'none'`, `form-action 'self'`; `Cache-Control: no-store` só em `/convite`, `/conta` e
  `/novo-aceite`. O layout é `force-dynamic` para o nonce valer; `next.config.ts` usa `output: 'standalone'`.
- `apps/admin/src/middleware.ts`: nonce também, mas `style-src 'self' 'unsafe-inline'` (limitação R-07 aceita),
  `Permissions-Policy` e `no-store` em toda página.
- O script do tema (`src/lib/theme/ThemeScript.tsx`) é de texto fixo, menor que 1 KB, sem `src`; hoje entra com nonce.
  Num site estático com CSP por hash, o mesmo texto pode ser liberado pelo SHA-256 dele, porque não muda nunca
  (`theme-script-guard.test.ts` trava o texto).

#### Borda na nuvem hoje

- `infra/terraform/modules/services/alb.tf`: um ALB público, HTTP só redireciona para HTTPS, HTTPS com
  `ELBSecurityPolicy-TLS13-1-2-2021-06` e o certificado da variável `certificate_arn`; regras por host `api` (10),
  `web` (20) e `admin` (30); host desconhecido responde `404 Not found`. Sem WAF.
- `modules/delivery/main.tf`: ECR das imagens, provedor OIDC do GitHub e papel de implantação; não tem CloudFront nem
  bucket de site.
- Nenhum `aws_cloudfront_*`, bucket de site estático, `aws_acm_certificate` ou `aws_route53_*` existe no Terraform; o
  certificado e o DNS são feitos à mão pelo fundador. O exemplo da `mainnet` usa `api.<domínio>`, `app.<domínio>` e
  `admin.<domínio>`.

#### Decisões que o desenho de hoje impõe ao intent

- Uma rota pública nova pede: o padrão de CORS registrado antes de `/api/v1/**` (com a origem do domínio raiz, sem
  credenciais), a isenção na `AuthenticationFilter`, um limitador por IP com contador próprio numa posição nova do
  `FilterOrder`, a entrada no `route-registry.yml` e no OpenAPI do convidado, e uma decisão sobre o `Idempotency-Key`
  (um `POST` público hoje exige o cabeçalho, o que força preflight e impede `navigator.sendBeacon`).
- O e-mail do pedido de convite é dado pessoal novo: entra no `RetentionCatalog` com um expurgo declarado
  (`RetentionEnforcerDeclaration`), no `retention.tsv` de toda versão não legacy e no texto da política.
- A tela "Lista de espera" do admin passa pelo `AdminRouteFilter`, pelo `AdminAuthorization.requireAdministrator`, pela
  entrada `ADMIN` com `negativeTest` no `route-registry.yml` e pelo `openapi-admin.yaml` com os tipos gerados.

### Entrada por convite, conta e cadastro (2026-12-29)

Estado lido no commit `c468efa`. `J/` é `apps/api/src/main/java/com/memetrade/`.

**Criação da conta**

- `J/identity/domain/login/InviteAccountCreation.java` faz tudo numa transação, depois da assinatura conferida: trava o
  convite pelo digest, recusa convite inválido, carteira de administrador ou já ligada, tenant inativo e versão de
  termos errada; cria `app_user` e `wallet`; marca o convite como `USED`; grava o aceite; audita `ACCOUNT_CREATED`; abre
  a sessão. Um cadastro gravado "só depois da assinatura" entra nessa transação.
- `LoginVerificationService` trata a corrida de duas entradas com a mesma carteira: a violação do índice único vira a
  recusa `WALLET_ALREADY_LINKED` depois do rollback. O mesmo desenho serve para um CPF repetido.
- O corpo do `POST /api/v1/auth/verify` é uma lista fechada de campos: um campo novo exige mudar o DTO, o contrato e os
  tipos do app.

**Travas de uma conta que já existe**

- `TermsReacceptanceFilter` responde `403 TERMS_REACCEPTANCE_REQUIRED` em toda rota de cliente, menos os prefixos
  liberados (documentos legais, aceite, conta, sair, renovar e pedidos de titular) e as rotas de `RealTermsRoutes`
  (leitura da carteira do bot e saques). Quando não consegue ler o estado do aceite, falha fechado com 503.
- Não existe trava de "cadastro pendente". O `FilterOrder` tem posição livre entre o limite por pessoa (+17) e o limite
  do corpo da seleção (+19).
- O prefixo `/api/v1/account` já passa pela trava do aceite; uma rota de cadastro sob ele passaria também.

**Estado da conta e bloqueio**

- `app_user.status` aceita `ACTIVE`, `DISABLED` e `ANONYMIZED`. O login recusa quem não está ativo, e cada requisição
  relê o estado. Nenhum código de produção grava `DISABLED`.
- Bloquear por esse estado encerra a sessão, e com ela a leitura da carteira do bot e o saque. Isso contraria a regra do
  projeto de saque sempre disponível.

**Convite e e-mail**

- `invite` guarda o digest do código, os 4 últimos caracteres, o tenant, quem emitiu, as datas e quem usou. Não guarda
  e-mail.
- `J/waitlist/domain/WaitlistAdministration.java` apaga o pedido e emite o convite pela porta `IdentityAdministration`,
  que recebe só tenant, validade e administrador. O e-mail se perde ali.
- O normalizador de e-mail (`EmailAddress`) é do domínio da `waitlist`; o `identity` não pode usá-lo sem criar uma
  porta ou mover a peça para o `shared`.

**Dados pessoais**

- Não há cifra de campo na API. As únicas chaves são de HMAC (referência da carteira na auditoria) e de assinatura do
  token de acesso, por variável de ambiente vinda do Secrets Manager. A API não chama a AWS e não tem permissão no KMS,
  que é só do TxSigner.
- O RDS é cifrado em repouso e guarda 7 dias de backup; um dado apagado continua nos backups por esse prazo.
- A máscara de log e o validador da auditoria reconhecem carteiras e segredos, não CPF, e-mail nem nome.
- O resumo de acesso é gravado em JSON puro no pedido do titular por 12 meses. A resposta da emissão do convite fica 24
  horas no registro de idempotência.
- `AnonymizationService` limpa carteira, sessões, feedback, nomes de bots, dados do REAL e as linhas das portas
  `TenantErasure`; a resposta fixa de exclusão está repetida no catálogo de textos do admin.

**Versões dos textos**

- A vigente é a v5, desde 2026-12-22. A v4 nunca vigorou. O REAL exige a v5
  (`memetrade.real.required-terms-version`), e um teste confere que esse valor é o da versão marcada.
- Uma v6 é uma pasta nova em `terms/`. A versão é escolhida na subida da API; uma API no ar não muda de versão sozinha.

## Interaction Diagrams

### Ciclo de um bot PAPER (worker)

```mermaid
sequenceDiagram
  participant SD as SlotDispatcher
  participant CR as CycleRunner
  participant DB as PostgreSQL
  participant MK as CycleMarketReader e MarketDataQuery
  participant DE as DecisionEngine
  participant OG as OrderGate riskcontrol
  participant PR as PortfolioRiskView pnl
  participant PE as PaperExecution ledger
  participant AU as AuditEventPublisher
  SD->>CR: run bot e slot, uma thread por bot
  CR->>DB: abre transacao READ COMMITTED, lock_timeout 2 s
  CR->>DB: bot_cycle RUNNING, unico por bot e slot
  CR->>DB: trava a linha do bot e confere ACTIVE e kill switch
  CR->>PE: posicoes e saldo via LedgerReadModel
  CR->>MK: janela, preco, decimais e avaliacao dos tokens
  CR->>DE: decide, funcao pura
  CR->>DB: grava decision com entradas e contexto
  CR->>OG: avalia ordem candidata BUY ou SELL
  OG->>MK: preco e liquidez
  OG->>PR: exposicao, perda do dia, patrimonio, saldo virtual
  OG->>DB: order_evaluation, e se recusada order_rejection
  OG->>AU: ORDER_REJECTED quando recusada
  OG-->>CR: Approved ou Rejected com gatilhos de pausa
  CR->>PE: execute com chave order:decisionId
  PE->>DB: trava a conta, confere a chave, grava paper_order, fill, ledger_entry, position, pnl_daily
  PE->>AU: PAPER_ORDER_FILLED ou NOT_FILLED
  CR->>DB: bot_cycle COMPLETED
  CR->>DB: commit unico
```

Texto alternativo: o despachante roda cada bot ativo numa thread; o ciclo abre UMA transação, reivindica o slot, trava
o bot e confere o estado e o kill switch, lê posições, saldo e mercado, decide (função pura) e grava a decisão. Uma
ordem BUY ou SELL passa pela barreira, que lê mercado e a visão de risco, grava a avaliação e, se recusar, a recusa e o
evento `ORDER_REJECTED` e devolve os gatilhos de pausa. Aprovada, a execução PAPER trava a conta, confere a chave de
idempotência e grava ordem, fill, lançamentos, posição e resumo diário. Tudo termina num único commit; uma falha
técnica desfaz tudo e o slot vira `FAILED` em outra transação.

### Kill switch

```mermaid
sequenceDiagram
  participant A as apps/admin
  participant C as AdminKillSwitchController
  participant S as KillSwitchService
  participant DB as PostgreSQL
  participant AP as KillSwitchApplier
  participant B as BotAdministration bots
  participant R as KillSwitchReconciler
  participant W as CycleRunner worker
  A->>C: PUT /api/v1/admin/kill-switch com Idempotency-Key, estado e motivo
  C->>S: valida corpo e reivindica a chave
  S->>DB: trava kill_switch_state, grava versao nova, kill_switch_change e KILL_SWITCH_ON ou OFF
  C->>AP: applyCurrent depois do commit
  AP->>DB: ApplyLock e leitura da cerca
  AP->>B: applySystemPause ou liftSystemPause em lotes
  B->>DB: motivo SYSTEM em cada bot ativo, system_pause_state
  AP->>DB: pendingBots e limpa reconcileNeeded pela cerca
  R->>AP: a cada 30 s e na subida, quando reconcileNeeded
  W->>DB: no inicio de cada ciclo confere systemPaused e pula o slot
```

Texto alternativo: o administrador envia o novo estado com motivo e chave de idempotência; o serviço grava o estado,
o histórico e o evento numa transação; depois do commit, o aplicador, sob uma trava própria, lê o estado vigente e
pede ao módulo `bots` que pause (motivo `SYSTEM`) ou libere os bots em lotes. Se algo falhar, a marca
`reconcileNeeded` fica e o reconciliador repete a cada 30 s e na subida. O worker, no início de cada ciclo, confere se
o sistema está pausado e pula o slot.

### Coleta de mercado e efeitos

```mermaid
flowchart TD
  D["MarketCollectorJob despacho a cada 1 s"] --> F["SourceCaller fora da transacao: 5 s, ate 3 tentativas"]
  F -->|falha| X["source FAILED, valores anteriores mantidos"]
  F -->|sucesso| V["ObservationValidator descarta invalidos"]
  V --> T["Uma transacao: tokens, valores atuais, amostra de 5 min, estado da fonte, marca global"]
  T --> E["evento MarketCollectionCompleted"]
  E --> R1["RiskRecalculator recalcula avaliacoes"]
  E --> R2["EquityMarkingJob marca patrimonio e pico"]
  E --> R3["PendingCloseJob conclui fechamentos pendentes"]
```

Texto alternativo: o despacho roda a cada segundo e coleta cada fonte no seu intervalo; a chamada à fonte acontece
fora da transação, com limite de 5 s e até 3 tentativas; uma falha marca a fonte como `FAILED` e mantém os valores
anteriores; um sucesso passa pela validação e grava tudo numa transação; o evento de fim de coleta dispara o recálculo
do risco, a marcação de patrimônio e a conclusão dos fechamentos pendentes.

### Entrada por convite

```mermaid
sequenceDiagram
  participant B as apps/web
  participant AC as AuthController e InviteLookupController
  participant LV as LoginVerificationService
  participant IC as InviteAccountCreation
  participant DB as PostgreSQL
  participant AP as AuditEventPublisher
  B->>AC: GET /api/v1/invites/codigo
  AC-->>B: estado, validade e textos vigentes
  B->>AC: POST /api/v1/auth/challenge com Idempotency-Key
  AC-->>B: mensagem com dominio, nonce, chain e expiracao
  B->>AC: POST /api/v1/auth/verify com assinatura, inviteCode e versao aceita
  AC->>LV: verify Ed25519 nativo
  LV->>DB: consome o desafio
  LV->>IC: cria a conta
  IC->>DB: app_user, wallet, convite USED, terms_acceptance
  IC->>AP: ACCOUNT_CREATED na saida da auditoria
  IC->>DB: user_session
  AC-->>B: token de acesso e cookie de renovacao
```

Texto alternativo: o app consulta o convite e recebe os textos vigentes; pede um desafio; a carteira assina a
mensagem; o app envia assinatura, código e versão aceita; a API confere a assinatura com Ed25519 nativo, consome o
desafio e, numa transação, cria pessoa, carteira, uso do convite, aceite, evento de auditoria e sessão.

### P&L REAL hoje (leitura, 2026-11-21)

```mermaid
sequenceDiagram
  participant W as apps/web RealPnlCard
  participant C as RealPnlController
  participant S as RealPnlService
  participant P as RealExecutionPort settledOrders
  participant DB as PostgreSQL real_order
  participant M as MarketDataQuery
  participant K as RealPnlCalculator
  W->>C: GET /api/v1/real/pnl com token de acesso
  C->>S: pnl tenant e pessoa do token
  S->>P: settledOrders tenant e pessoa
  P->>DB: real_order com tx_signature, CONFIRMED ou FAILED, por updated_at
  DB-->>S: ordens BOT e USER_LIQUIDATION, sem as vendas condicionais
  S->>S: FAILED vira fill so com a taxa, BUY com lamports, taxa e aluguel, SELL com lamports recebidos
  S->>M: precos em dolar dos mints e do SOL embrulhado, decimais dos mints
  S->>K: of fills e precos em lamports por unidade base
  K-->>S: realizado, nao realizado ou vazio, taxas, aluguel, posicoes por mint
  C-->>W: texto inteiro em lamports, UNKNOWN quando falta preco, Cache-Control no-store
```

Texto alternativo: o cartão REAL do app pede `GET /api/v1/real/pnl`. O controlador pega tenant e pessoa do token e chama
o serviço, que lê pelo M6 todas as ordens da pessoa que chegaram à rede (confirmadas ou falhas com assinatura), em
ordem de atualização. São ordens dos bots e da liquidação; as vendas das saídas condicionais não estão ali. Uma ordem
falha vira só taxa; uma compra soma lamports gastos, taxa e aluguel ao custo; uma venda realiza os lamports recebidos
menos a taxa e o custo médio da parte vendida. O serviço converte o preço em dólar de cada mint em lamports por unidade
base com o preço do SOL embrulhado e os decimais; qualquer peça ausente deixa o preço desconhecido. O cálculo devolve o
realizado, o não realizado (ou desconhecido), as taxas e as posições por mint, sem divisão por bot.

### P&L PAPER por bot (leitura)

```mermaid
sequenceDiagram
  participant W as apps/web BotDetail ou PnlScreen
  participant C as PnlController
  participant Q as PnlQueryService
  participant L as LedgerReadModel
  participant PM as PortfolioMarks e ExitValuation
  participant K as PnlCalculator
  W->>C: GET /api/v1/pnl com from, to e botId
  C->>Q: report pessoa, periodo e bot
  Q->>L: account botId, confere tenant e dono
  alt bot de outra pessoa
    Q-->>C: 404 NOT_FOUND
  else bot sem conta PAPER
    Q-->>C: relatorio vazio
  end
  Q->>L: dailySummary dos dias UTC inteiros do bot
  Q->>L: fills dos dias parciais do bot
  Q->>L: openPositions do bot
  Q->>PM: valor de saida agora de cada posicao aberta
  Q->>K: report linhas por token com realizado, taxas e marca
  K-->>Q: totais, UNKNOWN quando uma linha nao tem preco
  C-->>W: realizado, nao realizado, taxas e linhas por token em USDC
```

Texto alternativo: o detalhe do bot (ou a tela de P&L) pede `GET /api/v1/pnl` com o período e o `botId`. O serviço, numa
leitura `REPEATABLE READ`, confere que a conta PAPER do bot é da pessoa (outro dono dá 404; sem conta, relatório
vazio), soma o realizado e as taxas do resumo diário nos dias UTC inteiros e dos fills nos dias parciais, lê as posições
abertas do bot e as avalia pelo valor de saída agora. O cálculo monta as linhas por token e os totais; uma linha sem
preço deixa o não realizado total desconhecido. O realizado já vem gravado em cada fill, porque o custo médio por bot é
aplicado no momento do preenchimento.

### Venda de uma saída condicional no ledger REAL

```mermaid
sequenceDiagram
  participant J as ConditionalReadJob
  participant T as TriggerPort Jupiter
  participant F as FillPosting
  participant DB as PostgreSQL
  participant L as RealLedger M2
  J->>T: le a condicional aberta da posicao
  T-->>J: executada, com a assinatura da execucao
  J->>F: post condicional, lado e efeito lido na rede
  F->>DB: compare-and-set OPEN ou CANCELLING para FILLED
  F->>L: SWAP_FILL_OUT lamports recebidos e tokens vendidos, referencia conditional:id
  F->>L: NETWORK_FEE quando a carteira do bot pagou
  F->>DB: evento real.conditional.state
  Note over F,L: nenhum real_order e criado, entao o P&L REAL nao ve esta venda
```

Texto alternativo: o job de leitura consulta a condicional na Jupiter; quando ela foi executada, `FillPosting` muda o
estado para `FILLED` por compare-and-set e, na mesma transação, grava no ledger REAL a venda (`SWAP_FILL_OUT`) e,
quando for o caso, a taxa, com a referência `conditional:<id>`, e anuncia a mudança no canal ao vivo. Nenhuma ordem
`real_order` é criada: as posições do ledger REAL e a exportação fiscal veem a venda, o P&L REAL não.

### Ciclo de um bot REAL (worker)

```mermaid
sequenceDiagram
  participant CR as CycleRunner
  participant RC as RealCycle
  participant BW as RealStateQuery botwallet
  participant L as RealLedger view
  participant DE as DecisionEngine
  participant RS as RealDecisionStep
  participant G as RealRiskGate
  participant RE as RealExecutionPort
  CR->>RC: inputs do bot REAL
  RC->>BW: estado REAL da pessoa e carteira do bot
  RC->>L: saldo e posicoes da carteira inteira
  RC-->>CR: saldo operavel e posicoes em dolar com o preco do SOL
  CR->>DE: decide
  CR->>CR: grava decision com mode REAL
  CR->>RC: order BUY em lamports ou SELL da posicao inteira do mint
  RC->>RS: submit candidato
  RS->>RE: ordem em andamento do bot ou liquidacao ativa descartam
  RS->>G: evaluate na transacao do ciclo
  G-->>RS: Approved com reserva ou Rejected
  RS->>RE: recordDecision PENDING
  CR->>CR: BUY gravado abre bot_holding, commit unico
```

Texto alternativo: no worker, o ciclo de um bot REAL lê o estado REAL da pessoa e, pelo `RealLedger`, o saldo e as
posições da carteira do bot inteira (de todos os bots REAL da pessoa), convertidos em dólar com o preço do SOL. O motor
decide; a decisão é gravada com `mode = 'REAL'`. Uma compra vira lamports; uma venda usa a quantidade inteira do mint
na carteira. O passo REAL descarta a decisão quando o bot já tem ordem em andamento ou a pessoa tem uma liquidação
ativa, confere a posse do bot, passa pela barreira REAL e grava a decisão PENDING no M6, tudo na transação do ciclo.
A execução (cotação, assinatura, envio e confirmação) acontece depois, fora do ciclo, no `realexecution`.

### Comando de um bot hoje (stop como exemplo, 2026-12-01)

```mermaid
sequenceDiagram
  participant W as apps/web BotDetail
  participant C as BotController
  participant S as BotCommandService
  participant L as LockOrder
  participant I as IdempotencyGuard identity
  participant M as BotStateMachine
  participant P as PaperExecution ledger
  participant DB as PostgreSQL bot
  participant A as BotAudit outbox
  W->>C: POST /api/v1/bots/id/commands/stop com Idempotency-Key
  C->>S: stop pessoa do token, bot e chave
  S->>L: lock_timeout 2 s e trava o bot por tenant e pessoa
  alt bot de outra pessoa ou inexistente
    L-->>C: vazio, BotNotFoundException, 404 sem evento
  end
  S->>I: reivindica a chave, mesma chave devolve a mesma resposta
  S->>M: stop confere ACTIVE ou PAUSED
  opt bot PAPER
    S->>P: closePositions na mesma transacao
  end
  S->>DB: grava STOPPED ou CLOSING_PENDING
  S->>A: BOT_STOPPED ou BOT_CLOSING_PENDING na mesma transacao
  C-->>W: BotSummary
```

Texto alternativo: a tela envia o comando com uma chave de idempotência; o serviço aplica o limite de espera por trava,
trava o bot filtrando tenant e pessoa (um bot de outra pessoa ou inexistente vira 404, sem evento na trilha), reivindica
a chave, confere a transição na máquina de estados pura, fecha as posições PAPER pelo ledger (um bot REAL não vende) e
grava o estado e o evento na mesma transação. Uma exclusão nova se encaixaria neste mesmo molde.

### Seleção dos tokens no ciclo (2026-12-01)

```mermaid
flowchart TD
  B["Bot ACTIVE no slot"] --> Q{"Selecao tem regras?"}
  Q -->|nao| E["listed vazio"]
  Q -->|sim| L["CycleMarketReader.listed: 1 pagina de 100 por liquidez"]
  L --> R["TokenSelectionResolver"]
  E --> R
  X["Tokens explicitos ate 10"] --> R
  P["Tokens com posicao aberta"] --> R
  R --> F["Explicitos, depois os que passam em todas as regras, Unknown fora, ate 10, depois posicoes"]
  F --> D["Leitura de mercado e DecisionEngine"]
  D --> G{"Bot REAL e compra?"}
  G -->|sim| K["RealRiskGate recusa token bloqueado"]
  G -->|nao| O["Barreira PAPER ou venda"]
```

Texto alternativo: no ciclo de um bot ativo, a listagem do scanner só é lida quando a seleção tem regras (uma página de
100 tokens por liquidez). O resolvedor junta os tokens explícitos, depois os tokens da listagem que passam em todas as
regras (um campo desconhecido exclui o token), até 10, e por fim os tokens com posição aberta. A decisão lê o mercado
desses tokens; num bot REAL, uma compra de token da lista de bloqueio é recusada pela barreira REAL.

### Requisição de uma página do app do convidado (2026-12-06)

```mermaid
sequenceDiagram
  participant N as Navegador
  participant MW as middleware.ts
  participant L as app/layout.tsx servidor
  participant P as page.tsx e tela da feature
  participant SH as AppShell cliente
  participant API as apps/api
  N->>MW: GET /scanner
  MW->>MW: newNonce 128 bits e buildCsp
  MW->>L: cabecalhos x-nonce e Content-Security-Policy
  L->>L: le API_ORIGIN no servidor, renderiza por requisicao
  L-->>N: HTML com scripts do Next com o nonce e link para globals.css
  N->>N: CSP aceita estilo de self e com nonce, recusa atributo style
  N->>P: hidrata ApiProvider, SessionProvider e LiveChannelProvider
  P->>SH: tela dentro do AppShell com current e titleId
  SH->>API: dados pela API tipada com token em memoria
  API-->>SH: JSON com decimais em texto e unknown explicito
```

Texto alternativo: a requisição da página passa pelo middleware, que cria um nonce aleatório e monta a CSP; o leiaute
raiz roda no servidor a cada requisição, lê a origem da API e devolve o HTML com os scripts do Next.js marcados com o
nonce e a folha de estilo do próprio app. O navegador aplica a CSP: estilos de arquivo do app e com nonce passam, um
atributo `style` no HTML é recusado. No cliente, os provedores hidratam, a tela da feature se coloca no `AppShell` e
busca os dados pela API tipada, com o token só em memória.

### Uma dica de valor do scanner e o spec que a confere (2026-12-06)

```mermaid
sequenceDiagram
  participant U as Pessoa ou spec Playwright
  participant C as MarketValueCell span data-status
  participant T as span role tooltip filho da celula
  U->>C: foco por Tab ou ponteiro
  C->>C: setOpen true
  C->>T: remove hidden
  T-->>U: fonte, horario, frescor e origens divergentes
  Note over U,T: o smoke procura role tooltip dentro de data-status KNOWN, e o spec de teclado confere a dica visivel dentro da primeira celula de preco
  U->>C: blur ou saida do ponteiro
  C->>T: hidden de novo
```

Texto alternativo: cada valor de mercado do scanner é um elemento focável com `data-status`; o foco ou o ponteiro abre a
dica, que é um filho da própria célula com `role="tooltip"`, sempre presente no DOM e escondido por `hidden`. Os specs
`u1-walking-skeleton/smoke.spec.ts` e `keyboard.spec.ts` procuram a dica DENTRO da célula; uma dica montada em portal ou
só quando aberta deixa de ser encontrada.

### Página do app do convidado com o tema de hoje (2026-12-10)

```mermaid
sequenceDiagram
  participant N as Navegador
  participant MW as middleware.ts
  participant L as app/layout.tsx servidor
  participant NP as NonceProvider cliente
  participant TB as AppShell e TopBar
  participant RX as Dialog ou Sheet Radix
  N->>MW: GET /scanner
  MW->>MW: nonce novo e CSP com style-src self e nonce
  MW->>L: cabecalhos x-nonce e Content-Security-Policy
  L->>L: le x-nonce e API_ORIGIN, classes das fontes Inter e JetBrains Mono no html
  L-->>N: HTML com globals.css, theme.css escuro fixo e scripts do Next com o nonce
  N->>NP: hidrata, setNonce do get-nonce uma vez
  N->>TB: barra lateral a partir de 1280 px ou topo com Menu
  TB->>RX: abre o menu ou um dialogo
  RX->>N: style da trava de rolagem com o nonce, aceito pela CSP
```

Texto alternativo: o middleware cria um nonce e a CSP; o leiaute raiz lê o nonce e a origem da API no servidor e põe
as variáveis das fontes no `<html>`. O HTML chega com a folha do Tailwind, o tema escuro fixo e os scripts do Next.js
marcados com o nonce; não há script de tema nem escolha de paleta. No navegador, o `NonceProvider` registra o nonce no
`get-nonce` uma vez; quando um diálogo ou o painel lateral do Radix abre, a trava de rolagem cria um `<style>` com esse
nonce, que a CSP aceita.

### Onde um tema escolhido teria de entrar (2026-12-10)

```mermaid
flowchart TD
  A["Requisicao da pagina"] --> B["middleware.ts gera nonce, web e admin"]
  B --> C["app/layout.tsx servidor"]
  C --> D{"Script de tema antes da pintura"}
  D -->|"dangerouslySetInnerHTML"| X["barrado por react/no-danger"]
  D -->|"arquivo proprio com nonce"| Y["exige pasta de arquivos estaticos, inexistente hoje"]
  C --> E["theme.css com um unico :root escuro"]
  E --> F["contrast.ts le so o primeiro :root"]
  C --> G["TopBar ou AdminLayout: lugar do botao"]
  G --> H["localStorage permitido fora de features/real e app/real"]
```

Texto alternativo: toda página passa pelo middleware, que gera o nonce nos dois apps, e pelo leiaute raiz. Um script
que aplique o tema antes da primeira pintura não pode ser escrito com `dangerouslySetInnerHTML`, porque o ESLint dos
dois apps proíbe; como arquivo próprio com o nonce, ele precisaria de uma pasta de arquivos estáticos que nenhum app tem
hoje. O tema de hoje é um único `:root` escuro, e o leitor dos testes de contraste lê só esse bloco. O botão de tema
cabe na moldura (`TopBar` no web, `AdminLayout` no admin), onde gravar no `localStorage` é permitido; nas pastas do REAL
o ESLint o proíbe.

### Marcação do patrimônio PAPER hoje (2026-12-11)

```mermaid
sequenceDiagram
    participant Src as Coleta de mercado
    participant Job as EquityMarkingJob (API)
    participant Lock as ShedLock pnl-equity-marking
    participant LRM as LedgerReadModel
    participant Upd as EquityPeakUpdater
    participant Mk as PortfolioMarks / C11
    participant DB as equity_peak
    Src->>Job: MarketCollectionCompleted (só no mesmo processo)
    Note over Job: ou fallback a cada 60 s
    Job->>Lock: executeWithLock
    Job->>LRM: accountsToMark (OPEN, CLOSING)
    loop uma transação por conta
        Job->>Upd: mark(botId)
        Upd->>LRM: lockAccountForMarking (lock_timeout 1 s)
        Upd->>Mk: openMarks(posições)
        Mk-->>Upd: Valued ou Unvalued
        Upd->>DB: last_equity (NULL se desconhecido), pico só sobe
    end
```

Texto: depois de cada coleta no mesmo processo, ou a cada 60 s, o job pega a trava `pnl-equity-marking`, lista as contas
abertas ou fechando e, para cada uma numa transação própria, trava a conta por até 1 s, lê saldo e posições, avalia cada
posição pelo preço atual e grava o último patrimônio (vazio se algum preço é desconhecido) e o pico, que só sobe. Não
existe linha de histórico.

### Histórico de preço do mercado hoje (2026-12-11)

```mermaid
flowchart LR
    C[Coleta por fonte] --> MS[JdbcMarketStore]
    MS --> MO[market_observation valor atual]
    MS --> OS[observation_sample balde de 5 min]
    OS --> W[MarketDataQuery.window até 24 h]
    W --> CR[CycleMarketReader do worker]
    CL[MarketHistoryCleanup a cada hora] -->|apaga mais de 24 h| OS
    MO --> SC[Lista do scanner]
```

Texto: cada coleta grava o valor atual em `market_observation` e uma amostra por balde de 5 min em `observation_sample`.
A janela de preço e volume do C11 lê as amostras de até 24 h e só o ciclo dos bots a usa. A limpeza horária apaga as
amostras com mais de 24 h. O scanner lê os valores atuais e não tem série.

### Uma página da lista do scanner e onde a busca entraria (2026-12-13)

```mermaid
sequenceDiagram
    participant Tela as ScannerScreen (web)
    participant Cliente as guest-api listQuery
    participant Filtro as ScannerRateLimitFilter
    participant Ctrl as ScannerController
    participant Parser as ScannerQueryParser
    participant Svc as ScannerService
    participant Lista as JdbcMarketListingQuery
    participant Hist as PriceHistoryQuery
    Tela->>Cliente: filtros do endereco (FILTER_NAMES), ordem, cursor
    Cliente->>Filtro: GET /api/v1/scanner/tokens?limit=50&...
    Filtro->>Filtro: grupo scanner, 60 por minuto por pessoa
    Filtro->>Ctrl: requisicao autenticada
    Ctrl->>Parser: parse(parametros) com a lista ACCEPTED
    Note over Parser: a busca seria um nome novo em ACCEPTED e no Reader
    Parser-->>Ctrl: ScannerQuery (Filters, sort, order, cursor, limit)
    Ctrl->>Svc: list(query)
    Svc->>Lista: list(ListingRequest com snapshotAt e Filters)
    Note over Lista: CTE cand sobre a tabela token, onde a busca filtraria symbol ou mint
    Lista-->>Svc: tokens da pagina, total, excluidos por unknown, novos
    Svc->>Hist: change24h(precos da pagina)
    Hist-->>Svc: variacao por token
    Svc-->>Ctrl: ScannerPage com o proximo cursor (digest dos filtros)
    Ctrl-->>Tela: ScannerPageDto com a fonte de dados
```

Texto: a tela lê os filtros do endereço e chama a lista pelo cliente tipado; o filtro de limite conta a leitura no grupo
`scanner`; o controlador valida todos os parâmetros de uma vez pela lista fechada do `ScannerQueryParser`; o serviço
chama a consulta única da lista e depois a variação de 24 h da página; o cursor guarda um resumo dos filtros. Uma busca
entra como parâmetro novo no parser, viaja nos filtros (ou ao lado deles, no `ListingRequest`) até a CTE `cand` e entra
no resumo do cursor.

### Um link com aparência de botão numa tela do app (2026-12-16)

Como o navegador decide o visual de "Criar bot" (`bots-create`) na lista de bots hoje.

```mermaid
sequenceDiagram
    participant Tela as BotList.tsx
    participant Kit as buttonVariants (components/ui/button.tsx)
    participant TW as Tailwind (camadas base, components, utilities)
    participant Base as globals.css (camada base, regra a)
    participant Nav as Navegador
    Tela->>Kit: buttonVariants()
    Kit-->>Tela: classes da pílula (bg-primary, h-11, rounded-full, font-semibold)
    Tela->>Nav: Link href=/bots/new com essas classes
    Nav->>TW: aplica as utilidades da pílula
    Nav->>Base: aplica a regra a (text-primary, underline)
    TW-->>Nav: a cor e o fundo da utilidade ganham da regra base
    Base-->>Nav: o sublinhado fica, porque nenhuma utilidade mexe em text-decoration
    Nav-->>Tela: pílula azul com o texto sublinhado (o canvas pede sem sublinhado)
```

Texto alternativo: a tela pede as classes da pílula ao kit e as põe num `<Link>`. O navegador aplica as utilidades do
Tailwind e a regra `a` da camada `base`. A cor e o fundo da pílula ganham, porque as utilidades vêm depois da camada
`base`; o sublinhado da regra `a` continua, porque nenhuma classe do kit trata de `text-decoration`. O resultado é a
pílula sublinhada que a prancheta não tem.

### Publicação de uma versão nova dos termos e o novo aceite (2026-12-20)

```mermaid
sequenceDiagram
  participant API as API (subida)
  participant Guest as Convidado (apps/web)
  participant Filter as TermsReacceptanceFilter
  participant Accept as TermsAcceptanceService
  participant DB as terms_acceptance
  API->>API: LegalActivation escolhe v4 (revisada, vigente, publicável)
  Guest->>Filter: GET /api/v1/bots
  Filter->>DB: existe aceite de v4 desta pessoa e tenant?
  DB-->>Filter: não
  Filter-->>Guest: 403 TERMS_REACCEPTANCE_REQUIRED (currentVersion=v4)
  Guest->>Guest: /novo-aceite com os resumos e as duas caixas
  Guest->>Accept: POST /api/v1/terms/acceptances {version: v4} + Idempotency-Key
  Accept->>DB: INSERT REACCEPTANCE ON CONFLICT DO NOTHING
  Accept-->>Guest: 200 TermsStatus upToDate=true
  Guest->>Filter: GET /api/v1/bots
  Filter-->>Guest: segue para a rota
```

Texto do diagrama: na subida a API ativa a v4. O primeiro pedido do convidado fora dos prefixos permitidos recebe 403
com a versão vigente; o app leva a pessoa para `/novo-aceite`, ela marca as duas caixas e o app grava o aceite. Depois
disso, a trava deixa passar. A carteira do bot e o saque não passam pela trava.

### Pedido de exclusão até a anonimização (2026-12-20)

```mermaid
sequenceDiagram
  participant Person as Titular (Conta)
  participant Req as DataRequestService
  participant Admin as Administrador (apps/admin)
  participant Anon as AnonymizationService
  participant Mods as Módulos (bots, feedback, identity, REAL)
  Person->>Req: POST /api/v1/privacy/requests {type: DELETION}
  Req-->>Person: RECEIVED, prazo de 15 dias
  Admin->>Req: transição para IN_PROGRESS
  Admin->>Anon: POST .../anonymization com "ANONIMIZAR"
  Anon->>Mods: para os bots, apaga o feedback, revoga sessões, apaga endereço e provedor, encerra a carteira do bot
  Anon-->>Admin: pedido DONE e ACCOUNT_ANONYMIZED na trilha
```

Texto do diagrama: o titular abre o pedido na Conta (ou pelo e-mail do encarregado, com verificação por assinatura).
O administrador o coloca em andamento e confirma a anonimização digitando `ANONIMIZAR`. Numa transação, os módulos param
os bots, apagam o feedback da pessoa, revogam as sessões, apagam o endereço e o provedor da carteira e, no REAL,
encerram a carteira do bot e apagam os endereços e consentimentos; o pedido fica concluído. A anonimização é recusada
com saldo, posição, ordem ou saque em andamento na carteira do bot.

### Administrador emite um convite (2026-12-21)

```mermaid
sequenceDiagram
  participant Admin as Administrador (apps/admin /convites)
  participant Dialog as IssueInviteDialog
  participant Filters as Filtros da API
  participant Ctrl as AdminInviteController
  participant Idem as IdempotencyGuard
  participant Svc as InviteService
  participant DB as PostgreSQL (invite)
  Admin->>Dialog: abre "Emitir convite"
  Dialog->>Dialog: gera Idempotency-Key
  Dialog->>Filters: GET /api/v1/admin/tenants
  Filters-->>Dialog: tenants ACTIVE
  Dialog->>Filters: POST /api/v1/admin/invites {tenantId, expiresAt} + Idempotency-Key
  Filters->>Filters: CORS do admin, token, AdminRouteFilter (só ADMIN), chave UUID
  Filters->>Ctrl: issue
  Ctrl->>Idem: execute(ADMIN_INVITE_ISSUE)
  Idem->>Svc: issue(tenantId, expiresAt, admin)
  Svc->>DB: grava digest SHA-256 e 4 últimos caracteres
  Svc-->>Ctrl: convite com o código completo
  Idem-->>Ctrl: resposta guardada SEM o código
  Ctrl-->>Dialog: 201 com o código (só se não for repetição)
  Dialog-->>Admin: código e "Copiar link" (app/convite/código)
```

Texto do diagrama: o diálogo de emissão gera a chave de idempotência ao abrir, lista os tenants ativos e envia o tenant
e a validade. A API passa pelo CORS do admin, pela autenticação, pela regra da rota administrativa e pela chave de
idempotência. Numa transação, o serviço grava só o digest e o sufixo do código; o mecanismo de idempotência guarda a
resposta sem o código. O código completo volta só na primeira resposta 201, e o administrador copia o link para enviar
por fora do produto, porque o projeto não envia e-mail.

### Leitura pública de um documento legal com limite por IP (2026-12-21)

```mermaid
sequenceDiagram
  participant Browser as Navegador (web ou admin)
  participant ALB as ALB (host api)
  participant Cors as CorsFilter
  participant Limit as LegalDocumentsRateLimitFilter
  participant Ip as ClientIpResolver
  participant Auth as AuthenticationFilter
  participant Ctrl as LegalDocumentsController
  Browser->>ALB: GET /api/v1/legal/current (Origin do app)
  ALB->>Cors: X-Forwarded-For com o IP do cliente
  Cors->>Limit: origem aceita, sem credenciais
  Limit->>Ip: resolve o IP (só com par direto em TRUSTED_PROXIES)
  alt passou de 60 por minuto
    Limit-->>Browser: 429 RATE_LIMITED com Retry-After e no-store
  else dentro do limite
    Limit->>Auth: segue
    Auth->>Ctrl: GET público, sem sessão
    Ctrl-->>Browser: 200 com ETag
  end
```

Texto do diagrama: o navegador do web ou do admin lê o documento vigente. O CORS aceita só as origens dos dois apps,
sem credenciais e expondo só o `ETag`. O limitador usa o IP resolvido pelo `ClientIpResolver` como chave e isenta só
as redes internas pelo par direto; acima de 60 pedidos por minuto responde `429` com `Retry-After`. Dentro do limite, a
autenticação deixa passar o `GET` público e o controlador devolve o documento com `ETag`. Uma rota pública nova do
site comercial seguiria o mesmo caminho, com CORS do domínio raiz e um limitador próprio.

### Onde o pedido de convite e a contagem de visitas entrariam (2026-12-21)

**Atualização de 2026-12-29**: o desenho abaixo é o plano de 2026-12-21 e já foi construído (`apps/site`, módulos
`waitlist` e `sitevisits`, tela "Lista de espera"). Duas diferenças: a emissão a partir da lista usa a rota própria
`POST /api/v1/admin/waitlist/requests/{requestId}/invite`, e a contagem de visitas grava só o total por dia.

```mermaid
flowchart LR
  Site["Site estático no domínio raiz (ainda não existe)"] -->|"POST pedido de convite (novo)"| Api["API: filtros CORS, limite por IP, autenticação"]
  Site -->|"beacon de visita (novo)"| Api
  Api --> Idem{"IdempotencyKeyFilter exige Idempotency-Key em POST"}
  Idem --> Store[("Tabela nova de pedidos, expurgo em 90 dias")]
  Admin["apps/admin: Lista de espera (nova)"] -->|"rotas /api/v1/admin/** (novas)"| Api
  Admin -->|"emitir convite (existente)"| Invite["POST /api/v1/admin/invites"]
  Store -.->|"linha nova"| Catalog["RetentionCatalog + retention.tsv"]
```

Texto do diagrama: em 2026-12-21 nada disso existia. O site estático enviaria o pedido de convite e o beacon de visita
à API; os dois passariam pela cadeia de filtros, inclusive o `IdempotencyKeyFilter`, que exige a chave em todo `POST`.
O pedido seria gravado numa tabela nova com expurgo em 90 dias, que entra no catálogo de retenção e no `retention.tsv`.
A tela "Lista de espera" do admin leria e apagaria os pedidos por rotas administrativas novas e reutilizaria a emissão
de convite que já existe.

### Convite, aceite, assinatura e criação da conta (2026-12-29)

```mermaid
sequenceDiagram
  actor P as Pessoa
  participant Adm as apps/admin
  participant Web as apps/web InviteScreen
  participant W as Phantom ou Solflare
  participant API as API identity
  participant DB as PostgreSQL
  Adm->>API: POST emitir convite com tenant e validade, sem e-mail
  API->>DB: invite PENDING com o digest do codigo
  API-->>Adm: codigo completo uma unica vez
  Adm-->>P: link enviado a mao, fora do produto
  P->>Web: abre /convite/codigo
  Web->>API: GET /api/v1/invites/codigo
  API-->>Web: estado, validade, versao e textos
  P->>Web: marca termos e risco
  Web->>W: conecta a carteira
  Web->>API: POST /api/v1/auth/challenge
  API->>DB: login_challenge
  API-->>Web: mensagem com nonce
  Web->>W: pede a assinatura
  W-->>Web: assinatura
  Web->>API: POST /api/v1/auth/verify com codigo e versao aceita
  API->>DB: consome o nonce
  alt convite, carteira, tenant ou versao recusados
    API->>DB: LOGIN_REJECTED na saida da auditoria
    API-->>Web: 401, 404, 409 ou 422
  else tudo confere
    API->>DB: numa transacao app_user, wallet, invite USED, terms_acceptance, ACCOUNT_CREATED, user_session
    API-->>Web: token de acesso e cookie de renovacao
    Web-->>P: painel
  end
```

<!-- Text fallback: o administrador emite o convite com tenant e validade, sem e-mail; a API guarda o digest e devolve o código uma vez; o link é enviado à mão. A pessoa abre o convite, o app lê o estado e os textos, ela marca termos e risco e conecta a carteira. O app pede o desafio, a carteira assina e o app envia assinatura, código e versão aceita. A API consome o nonce; se o convite, a carteira, o tenant ou a versão forem recusados, registra a recusa e responde 401, 404, 409 ou 422. Se tudo confere, uma única transação cria a conta e a carteira, marca o convite como usado, grava o aceite e a auditoria e abre a sessão; a pessoa cai no painel. -->

O formulário "Seus dados" do intent entraria entre a abertura do convite e o aceite, só na memória da tela, e os dados
iriam no `verify`, para a mesma transação.

### Novo aceite no login de uma conta existente (2026-12-29)

```mermaid
sequenceDiagram
  actor P as Pessoa
  participant Web as apps/web
  participant Auth as AuthenticationFilter
  participant T as TermsReacceptanceFilter
  participant API as Controladores
  participant DB as PostgreSQL
  P->>Web: conecta e assina em /entrar
  Web->>API: POST /api/v1/auth/verify sem convite
  API->>DB: consome o nonce e exige conta ACTIVE
  API-->>Web: sessao aberta, mesmo sem o aceite da versao vigente
  Web->>Auth: GET do painel com o token
  Auth->>DB: rele a sessao e o estado da conta
  Auth->>T: pessoa e tenant
  T->>DB: existe aceite da versao vigente
  alt rota liberada como conta, documentos, pedidos de titular, carteira do bot ou saque
    T->>API: segue sem o novo aceite
    API-->>Web: resposta normal
  else aceite em falta
    T-->>Web: 403 TERMS_REACCEPTANCE_REQUIRED com currentVersion
    Web-->>P: /novo-aceite com o caminho de volta
    P->>Web: aceita
    Web->>API: POST /api/v1/terms/acceptances
    API->>DB: terms_acceptance com origem REACCEPTANCE
    API-->>Web: aceite registrado
    Web-->>P: volta para a tela pedida
  end
```

<!-- Text fallback: a pessoa entra assinando com a carteira, sem convite; a API exige conta ativa e abre a sessão mesmo sem o aceite da versão vigente. Em cada requisição, o filtro de autenticação relê a sessão e o estado da conta, e o filtro do novo aceite confere se existe aceite da versão vigente. As rotas liberadas (conta, documentos legais, pedidos de titular, leitura da carteira do bot e saque) seguem sem o novo aceite. Nas demais, a API responde 403 com a versão vigente, o app abre a tela de novo aceite com o caminho de volta, a pessoa aceita, a API grava o aceite com origem REACCEPTANCE e o app volta para a tela pedida. -->

Não existe hoje um passo de cadastro nesse caminho. Uma trava nova para "cadastro pendente" teria a mesma forma e
precisaria das mesmas rotas liberadas.
