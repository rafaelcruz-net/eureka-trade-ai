# Inventário de componentes — eureka-trader-ai

Cada título abaixo é o nome canônico do componente (usado também no bloco Scope of Analysis). Dependências em
[dependencies.md](dependencies.md); rotas e contratos em [api-documentation.md](api-documentation.md); tabelas em
[architecture.md](architecture.md#inventário-de-dados). "Profundidade" registra quanto esta varredura leu de cada um.

Atualização de 2026-11-21: a varredura focada do intent `261121-paper-real-unico` releu a fundo `bots`, `ledger`,
`pnl`, `realexecution`, `realexits`, `web-bots`, `web-real`, `web-dashboard` e `web-pnl-route`. As demais entradas
descrevem o estado de 2026-11-13. Existem hoje componentes que este inventário ainda não descreve: o módulo `botwallet`
(carteira do bot, depósito, saque, liberação, reconciliação com a rede), o subpacote `riskcontrol/real` (barreira REAL
`RealRiskGate`) e o app `apps/txsigner` (assinatura isolada com o KMS).

Atualização de 2026-12-01: a varredura focada do intent `261201-bot-delete-discovery` releu a fundo `bots`, `decision`,
`scanner`, `marketdata`, `riskcontrol`, `pnl`, `administration`, `openapi-contracts`, `web-bots` e `admin-app`, cada um
com uma linha "2026-12-01" abaixo; `ledger` e `audit` foram só percorridos. `realexecution`, `realexits`, `web-real`,
`web-dashboard` e `web-pnl-route` continuam no estado de 2026-11-21.

Atualização de 2026-12-06: a varredura focada do intent `261206-frontend-redesign` releu a fundo `apps/web/` e
`apps/admin/` com foco no visual: `web-app`, `web-shell`, `web-styles`, `admin-app`, `admin-styles` e `e2e-tests` (os
três do meio são entradas novas), cada um com uma linha "2026-12-06". As features do web (`web-bots`, `web-real`,
`web-dashboard`, `web-pnl-route`) foram só percorridas (arquivos, controles e marcação); o backend não foi relido.

Atualização de 2026-12-10: a varredura focada do intent `261210-restyle-v2` releu a fundo `apps/web/` e `apps/admin/`
depois da construção do intent `261206-frontend-redesign`: `web-app`, `web-shell`, `web-styles`, `web-ui-kit`,
`admin-app`, `admin-styles`, `admin-ui-kit` e `e2e-tests` (os dois kits são entradas novas), cada um com uma linha
"2026-12-10". As features das telas foram só percorridas; o backend não foi relido.

Atualização de 2026-12-11: a varredura focada do intent `261211-canvas-charts` releu a fundo `pnl` (pico de
patrimônio, marcação, P&L de período, visão por modo), a leitura pública do `ledger`, `marketdata`, `scanner`,
`db-migrations`, `openapi-contracts`, `web-dashboard` e as entradas novas `web-scanner` e `load-scenarios`, cada um com
uma linha "2026-12-11". `apps/web/src/features/pnl/` e os demais arquivos do `ledger` foram só percorridos; os
frontends fora do painel e do scanner, o `apps/admin` e o restante do backend não foram relidos.

Atualização de 2026-12-13: a varredura focada do intent `261213-canvas-fidelity` releu a fundo `web-shell`,
`web-scanner`, `scanner` (a lista: parser, consulta, cursor e controlador), a lista do `marketdata`
(`MarketListingQuery`, `JdbcMarketListingQuery`, `ListingMembership`) e as entradas novas `web-text-catalogs` e
`admin-shell`, descritas em [Atualização de 2026-12-13](#atualização-de-2026-12-13-intent-261213-canvas-fidelity).
As features do web fora do scanner, as telas do admin, `web-ui-kit`, `e2e-tests` e `load-scenarios` foram só
percorridas (textos, `data-testid` e o que os testes leem); o restante do backend não foi relido.

Atualização de 2026-12-29: a varredura focada do intent `261229-cadastro-usuario` releu a fundo a entrada, a conta e os
dados pessoais em `identity`, `privacy`, `audit` e `shared`, as telas ligadas a elas nos dois apps e os segredos no
Terraform, e criou as entradas `waitlist` e `sitevisits`, descritas em
[Atualização de 2026-12-29](#atualização-de-2026-12-29-intent-261229-cadastro-usuario).

## Backend (`apps/api`)

### shared
- **Local**: `apps/api/src/main/java/com/memetrade/shared/`
- **Responsabilidade**: relógio injetável (`ClockConfig`); erros RFC 7807 (`ApiException`, `ErrorCode`,
  `ProblemDetailsHandler`); filtros comuns (`CorrelationIdFilter`, `SecurityHeadersFilter`, `ModeGuardFilter`);
  cursor de tupla (`KeysetCursor`); limitador por pessoa e rota; máscara de carteira (`WalletAddress`) e de logs
  (`LogMasking`, `Base58AddressValueMasker`); guarda de configuração na subida (`RuntimeSettingsGuard`,
  `LoadtestProfileGuard`); seleção de processo (`ProcessRole`, `ProcessRoleCondition`); declaração de retenção
  (`shared/retention`); saúde e rodadas de jobs.
- **Relevância para o Trading REAL**: `ModeGuardFilter` e `REAL_MODE_UNAVAILABLE` são o bloqueio HTTP do modo REAL.
- **Profundidade**: profunda nos filtros, erros e processo; superficial no restante.

### identity
- **Local**: `apps/api/src/main/java/com/memetrade/identity/`
- **Responsabilidade**: documentos legais e termos versionados (`TermsCatalog`, `CurrentTerms`, `LegalCatalogReader`),
  reaceite (`TermsReacceptanceFilter`), convites, criação de conta por convite, login por assinatura Ed25519 nativa
  (convidado e administrador), sessões com rotação, tela Conta, idempotência comum (`IdempotencyService`,
  `IdempotencyGuard`), limites de taxa, autenticação e autorização administrativa, expurgos de desafios e sessões,
  portas de dados pessoais e de anonimização.
- **Relevância para o Trading REAL**: a carteira de login (`wallet`, uma por conta, endereço único) é a candidata a
  "carteira principal" de saque; a idempotência é obrigatória em toda Unit nova; a mensagem de login fixa
  `solana:mainnet`.
- **Profundidade**: profunda na interface pública e na assinatura; superficial no domínio, infra e web.

### audit
- **Local**: `apps/api/src/main/java/com/memetrade/audit/`
- **Responsabilidade**: publicação validada na saída (`JdbcAuditEventPublisher`, `AuditEventValidator`), relay para a
  trilha (`AuditOutboxRelay`, 1 s), carteira trocada por HMAC (`WalletHasher`), consulta administrativa, expurgo de 12
  meses pelo pool de retenção, limpeza da saída, recuperação na subida e saúde dos jobs.
- **Relevância para o Trading REAL**: o validador recusa a chave `signature` e sequências Base58 de 80 a 90
  caracteres (assinatura de transação) e trata palavras Base58 de 32 bytes como carteira.
- **Profundidade**: profunda no validador e nas ações; superficial no restante.

### marketdata
- **Local**: `apps/api/src/main/java/com/memetrade/marketdata/`
- **Responsabilidade**: porta de fonte (`MarketSourceAdapter`, C19) com duas fontes simuladas determinísticas
  (`infra/simulated/SimulatedMarketSource`, `sim-a` e `sim-b`, mints sintéticos); coleta por fonte com limite de 5 s e
  até 3 tentativas fora da transação (`SourceCaller`, Resilience4j); validação; resolução do valor exibido (o KNOWN mais
  recente de fonte não FAILED) com divergência por tolerância; histórico de 5 min; leitura C11 (`MarketDataQuery`), da
  lista do scanner e das entradas do risco; limpeza horária; marcas de estado das fontes.
- **Relevância para o Trading REAL**: ponto de entrada de um adaptador de preço real; hoje `KNOWN_SOURCES` aceita só
  `sim-a` e `sim-b` e ArchUnit proíbe `java.net` no módulo. (Estado de 2026-11-13.)
- **2026-12-01**: existe a fonte real `infra/coingecko` (`CoinGeckoAdapter`: preços em lotes, descoberta de pools novos e
  em alta a cada 5 min, até 50, detalhes de holders e criação, orçamento de chamadas e circuito Resilience4j) ao lado
  das simuladas; `MarketListingQuery` lista a foto com filtros inclusivos e `excludedByUnknown`; `WatchedTokens` mantém
  precificados os tokens pedidos por outros módulos; `MarketValue` continua `Known`/`Unknown` (`NOT_PROVIDED`,
  `SOURCE_UNAVAILABLE`, `NOT_YET_OBSERVED`).
- **Relevância para o intent `261201-bot-delete-discovery`**: a descoberta automática depende da listagem e da cobertura
  da fonte real; campo desconhecido nunca passa num filtro.
- **Profundidade**: profunda no pacote `api` (2026-12-01); superficial em `infra`.
- **2026-12-11**: o histórico é `observation_sample`, uma amostra por token, fonte e campo (`PRICE`, `LIQUIDITY`,
  `VOLUME_24H`, `HOLDERS`) em baldes de 5 min UTC (`JdbcMarketStore.BUCKET`, `ON CONFLICT DO NOTHING`), apagada depois
  de 24 h por `MarketHistoryCleanup` (papel API, toda hora às :07 UTC, ShedLock `market-history-cleanup`, lotes de
  10 000, uma transação por lote, que também apaga `marketdata_provider_usage` com mais de 13 meses). `window(token,
  length)` devolve preço e volume por balde, cortado em 24 h, com balde vazio `UNKNOWN(NOT_YET_OBSERVED)`; o único
  chamador é `bots.worker.CycleMarketReader`. A coleta simulada roda na API a cada 30 s (`MarketCollectorJob`); a
  CoinGecko roda no worker (`CoinGeckoCollectorJob`) com 30 mints por chamada, descoberta de até 50 tokens a cada 5 min,
  250 chamadas por minuto e 450 000 por mês (`CoinGeckoProperties`, `CallBudget`). `market_token_resolved` não guarda
  preço.
- **Relevância para o intent `261211-canvas-charts`**: a tabela horária de preço por 7 dias pode ser derivada das
  amostras antes da limpeza, sem chamada nova ao fornecedor.
- **Profundidade (2026-12-11)**: profunda na leitura C11, no armazenamento, na janela, na limpeza, na coleta e nos
  limites da CoinGecko; superficial no corpo do adaptador.


### scanner
- **Local**: `apps/api/src/main/java/com/memetrade/scanner/`
- **Responsabilidade**: lista do scanner com filtros, ordenação e cursor de foto, detalhe da avaliação de um token,
  limitador por pessoa e rota; responde `503 SOURCE_UNAVAILABLE` quando todas as fontes falham.
- **2026-12-01**: `ScannerService` fixa `snapshotAt` na primeira página, calcula idade em minutos inteiros e a cobertura
  (campos conhecidos de 5) e nunca transforma `unknown` em zero; `ScannerQueryParser` aceita `minLiquidity`,
  `maxAgeMinutes`, `minVolume24h`, `minHolders`, `maxRiskScore`, `sourceId`, `sort` e `order` e recusa parâmetro
  desconhecido. Os filtros do scanner (`MarketListingQuery.Filters`) e as regras do bot (`SelectionRule`) são parecidos,
  mas não iguais (o scanner tem `sourceId` e limites só mínimos ou só máximos por campo).
- **Relevância para o intent `261201-bot-delete-discovery`**: é a lista que o filtro padrão da descoberta reaproveita.
- **Profundidade**: profunda (2026-12-01).
- **2026-12-11**: `ScannerRow` tem símbolo, nome, cobertura (de 5), preço, liquidez, volume 24 h e holders
  (`ResolvedField`), idade em minutos e risco; não tem variação em 24 h nem série. `ScannerService` é criado por
  `ScannerConfig` (não é `@Service`); limite padrão 50 e máximo 100 por página (`ScannerQueryParser`); limitador por
  pessoa e rota (`SCANNER_RATE_LIMIT_PER_MINUTE`, `ScannerRateLimitFilter`). A rota é `GLOBAL` no registro de rotas
  (dado de mercado sem tenant).
- **Relevância para o intent `261211-canvas-charts`**: a tendência por token e a variação em 24 h entram aqui ou numa
  rota vizinha de leitura global.
- **Profundidade (2026-12-11)**: profunda (todos os arquivos).


### riskassessment
- **Local**: `apps/api/src/main/java/com/memetrade/riskassessment/`
- **Responsabilidade**: indicador de risco 0 a 100 por fatores com curvas e pesos versionados (`RiskCalculator`,
  `WeightSet`), recálculo após cada coleta (`RiskRecalculator`), leitura C12, administração de versões de pesos
  (`RiskWeightAdministration`, sem rota REST).
- **Profundidade**: superficial.

### riskcontrol
- **Local**: `apps/api/src/main/java/com/memetrade/riskcontrol/`
- **Responsabilidade**: barreira obrigatória de ordens (`OrderGate`, C14; `OrderGateService`, `LimitChecks`,
  `SlippageEstimate`) que falha fechada; motivos em ordem fixa (`ORDER_SIZE`, `TOKEN_EXPOSURE`, `TOTAL_EXPOSURE`,
  `SLIPPAGE`, `MIN_LIQUIDITY`, `STALE_DATA`, `INTERVAL`, `DUPLICATE`, `INSUFFICIENT_PAPER_BALANCE`, `DAILY_LOSS`,
  `DRAWDOWN`); gatilhos de pausa; registro de avaliações e recusas; consulta de recusas; contagem para o administrador;
  expurgo diário das avaliações aprovadas antigas pelo papel `risk_retention`.
- **Relevância para o Trading REAL**: todas as verificações do PRD §9 por ordem já existem, mas leem o ledger PAPER e
  estimam o slippage pela política simulada.
- **2026-12-01**: o subpacote `real` (barreira REAL M5, `RealRiskGate`, `RealRiskPolicy`) guarda a lista de bloqueio
  global `real_blocked_token` (sem tenant); `blockToken`/`unblockToken` só pela `administration`, auditados como
  `REAL_TOKEN_BLOCKED`/`REAL_TOKEN_UNBLOCKED`; a política recusa só COMPRAS de token bloqueado
  (`TOKEN_NOT_ELIGIBLE`, detalhe `BLOCKED`); o `realexits` também recusa condicional de token bloqueado.
- **Relevância para o intent `261201-bot-delete-discovery`**: a descoberta REAL pode escolher um token bloqueado; a
  barreira o recusa na compra, mas a seleção não o exclui.
- **Profundidade**: profunda no `api` e na lista de bloqueio (2026-12-01); superficial no restante.

### bots
- **Local**: `apps/api/src/main/java/com/memetrade/bots/`
- **Responsabilidade**: bots PAPER (assistente, validação, máquina de estados `DRAFT` → `VALIDATED` → `ACTIVE` ↔
  `PAUSED` → `CLOSING_PENDING` → `STOPPED`), limites versionados imutáveis, motivos de pausa (`PERSON`, `DAILY_LOSS`,
  `DRAWDOWN`, `SYSTEM`, `ADMIN_RELEASED`, `WAITING_ACTIVE_SLOT`), comandos idempotentes, canal ao vivo
  (`DashboardStreamController`, `DashboardMarkPoller`), pausa do sistema (C16) e, no processo worker, o ciclo de 5 min
  (`SlotDispatcher`, `CycleRunner`, `CycleAuthContext`), meia-noite UTC, verificação de fechamento e expurgo de
  decisões.
- **Relevância para o Trading REAL**: o ciclo é o orquestrador de decisão, barreira e execução, hoje numa única
  transação de banco.
- **REAL (2026-11-21)**: `bot.market` (`BotMarket`: `PAPER` ou `REAL`, fixo desde a criação); criação REAL exige
  carteira do bot ATIVA; bot REAL não financia conta PAPER nem fecha posições ao parar; no worker, `RealCycle` lê o saldo
  e as posições da carteira do bot inteira (M1 e M2) e `RealDecisionStep` passa pela barreira REAL e grava a decisão no
  M6 na transação do ciclo; a venda usa a quantidade inteira do mint na carteira; `RealBotOwnership` (api) responde ao
  M6 se o bot é REAL, ATIVO e da pessoa; `BotSummary` traz `mode` fixo `PAPER` e `market`.
- **Relevância para o intent `261121-paper-real-unico`**: a lista de bots já devolve os dois modos; o ciclo REAL é o
  ponto onde "vender só a própria quantidade" muda.
- **Profundidade**: profunda (2026-11-21) no ramo REAL do ciclo, nos comandos, no modelo e nas rotas; superficial no
  canal ao vivo, nos repositórios e na carga.
- **2026-12-01**: `BotSummary.mode` passou a ser sempre igual a `market` (obsoleto no contrato); a criação REAL lê a
  elegibilidade dentro do comando (`RealEligibilityReader`, `409 REAL_NOT_ELIGIBLE`, recusa auditada como
  `BOT_REAL_CREATION_REFUSED`); um bot REAL não tem saldo virtual nem limites próprios; `BotDirectoryImpl` implementa o
  diretório C8 do `pnl` (STOPPED vira `REMOVED`, rascunhos nunca aparecem); a quantidade própria (`Own*`,
  `OwnHoldingsStep`, flag `memetrade.real.own-quantity-sell`, desligada por padrão) limita a venda de um bot REAL; a
  lista aceita `market` e devolve `matchingCount` e `totalCount`. Não há exclusão: nenhum comando, rota, estado, coluna
  ou evento; a seleção vazia é recusada (BR1.3) em `BotConfigValidator.selection` e em `BotCommandService.validate`.
- **Relevância para o intent `261201-bot-delete-discovery`**: dono da exclusão (comando, estado ou coluna, lista,
  auditoria, 404) e da seleção vazia (validação e leitura da listagem no ciclo).
- **Profundidade (2026-12-01)**: profunda nos estados, na máquina de estados, na validação, nos comandos, nas
  consultas, no repositório, no diretório e na leitura do mercado do ciclo; superficial no canal ao vivo e na carga.

### decision
- **Local**: `apps/api/src/main/java/com/memetrade/decision/`
- **Responsabilidade**: motor de decisão puro e determinístico, sem IA (`DecisionEngine`, `MomentumVolumeStrategy`,
  `RangeBreakoutStrategy`, `ExitRules`, `OrderSizer`, `TokenSelectionResolver`), texto da decisão em pt-BR,
  persistência da decisão explicada (`JdbcDecisionRepository`, `DecisionJson`).
- **2026-12-01**: `SelectionRule` (campos `LIQUIDITY`, `VOLUME_24H`, `HOLDERS`, `AGE_MINUTES`, `RISK_SCORE`; `GTE`/`LTE`
  inclusivos) e `TokenSelectionResolver` (explícitos, depois os aprovados por todas as regras com `unknown` fora, por
  liquidez decrescente e mint, até `MAX_SELECTED` = 10, depois as posições abertas); `OwnQuantityContext` leva a
  quantidade própria para o texto da decisão; o repositório apaga decisões HOLD/NO_TRADE antigas junto com o ciclo.
- **Profundidade**: profunda na seleção e no resolvedor (2026-12-01); superficial no motor e nas estratégias.

### ledger
- **Local**: `apps/api/src/main/java/com/memetrade/ledger/`
- **Responsabilidade**: execução PAPER (C15: `PaperExecutionImpl`, `FundingService`, `ClosingService`), cálculo puro do
  preenchimento (`FillCalculator`, política `SimulationPolicy` v1, `Scales`), gravação conjunta do preenchimento
  (`FillRecorder`, `LedgerEntries`, `PositionAccounting`), fechamento pendente (`PendingCloseJob`), compensação,
  leitura pública (`LedgerReadModel`), rotas de leitura, marcas de mudança, contagem de ordens para a privacidade.
- **Relevância para o Trading REAL**: modelo de ledger append-only e chave única com `mode` reaproveitáveis; todas as
  tabelas aceitam só `PAPER`. (Estado de 2026-11-13.)
- **REAL (2026-11-21)**: ledger REAL próprio (M2: `RealLedger`, `JdbcRealLedger`, tabela `real_ledger_entry` com
  `CHECK (mode = 'REAL')`), por carteira do bot e sem `bot_id`; convenção de sinal (`RealEntryRules`), saldo e reserva
  (`RealBalances`, `RealBalance`), posições por custo médio da carteira (`RealPositions`: só a perna em SOL, parte
  vendida para baixo), fluxos, saldos de token para a reconciliação e leitura em fluxo para a exportação fiscal. As
  tabelas PAPER continuam só PAPER.
- **Relevância para o intent `261121-paper-real-unico`**: o P&L PAPER por bot se apoia na conta, nas posições e no
  realizado por fill de cada bot; o REAL não tem nada por bot no ledger.
- **Profundidade**: profunda (2026-11-21) nas interfaces PAPER e REAL, no domínio e na gravação REAL; superficial nos
  repositórios PAPER e na carga.
- **2026-12-11**: `LedgerReadModel` é a única leitura do ledger pelo `pnl`; filtra por tenant, pessoa e `PAPER`;
  `accountsToMark` lista as contas `OPEN` e `CLOSING` por `bot_id`; `lockAccountForMarking` trava a conta
  (`FOR UPDATE` com `lock_timeout`) e devolve saldo e posições do mesmo instante; `dailySummary` lê `pnl_daily` por dia
  UTC. Não há leitura de histórico de saldo.
- **Profundidade (2026-12-11)**: profunda na interface e nas consultas de `LedgerReadModelImpl`; superficial no
  restante.


### pnl
- **Local**: `apps/api/src/main/java/com/memetrade/pnl/`
- **Responsabilidade**: P&L de um período (`PnlQueryService`, `PnlCalculator`, `ExitValuation`), visão de risco C13
  (`PortfolioRiskViewImpl`, `RiskSnapshotCalculator`), pico de patrimônio (`EquityPeakUpdater`, `EquityMarkingJob`),
  reconciliação agendada e sob demanda (`ReconciliationService`, `ReconciliationJob`), saúde dos jobs do ledger.
- **Relevância para o Trading REAL**: a reconciliação compara só fatos internos; a visão de risco usa saldo virtual.
- **REAL (2026-11-21)**: P&L REAL da pessoa (`RealPnlService`, `real/RealPnlCalculator`, `RealPnlController` em
  `GET /api/v1/real/pnl`), por custo médio por mint com taxa e aluguel no custo, a partir das ordens assentadas do M6
  (não do ledger REAL), sem período nem bot; não inclui as vendas das saídas condicionais.
- **Relevância para o intent `261121-paper-real-unico`**: dono do P&L por bot e por modo; o P&L PAPER por bot já existe
  (`GET /api/v1/pnl?botId=`); o REAL por bot, o rateio e o total por modo começam aqui.
- **Profundidade**: profunda (2026-11-21) no P&L PAPER e REAL; superficial na visão de risco, no pico e na
  reconciliação.
- **2026-12-01**: o intent `261121-paper-real-unico` foi construído: `pnl.api.BotDirectory` (C8, implementado por
  `bots`), `BotEntry`, `BotPnlStatus` (`ACTIVE`, `PAUSED`, `REMOVED`), bloco PAPER (`PaperModeBlockReader`) e REAL
  (`RealBotPnl`, `real/RealPnlEngine`, rateio `RealProration`/`LargestRemainder`, reconciliação `RealPnlReconciliation`),
  visão por modo (`modeview`), `RealBotHoldings` (quantidade própria de um bot REAL); rotas `/api/v1/pnl/by-mode`,
  `/pnl/compare`, `/bots/{botId}/pnl/lines`. `PnlController.refuseNotFound` é o único chamador de
  `ownedByAnotherTenant` e audita `TENANT_MISMATCH`.
- **Relevância para o intent `261201-bot-delete-discovery`**: um bot excluído precisa continuar no diretório para o P&L
  por modo continuar reconciliável; o diretório hoje é a única lista de bots fora do módulo `bots`.
- **Profundidade (2026-12-01)**: profunda no `api`, no diretório, nos blocos por modo e no caminho do 404; superficial
  nos motores de cálculo.
- **2026-12-11**: `equity_peak` (uma linha por bot PAPER, `CHECK (mode = 'PAPER')`, gatilho que impede o pico
  de baixar) guarda só `last_equity` e o pico; `EquityPeakUpdater` grava no financiamento, em cada preenchimento e na
  marcação; `EquityMarkingJob` (papel API, ShedLock `pnl-equity-marking`) roda depois de cada coleta do mesmo processo e
  a cada 60 s, uma transação por conta, `lock_timeout` de 1 s; patrimônio desconhecido vira NULL. `PnlQueryService`
  calcula o P&L de `[from, to)` com dias inteiros de `pnl_daily` e bordas pelos preenchimentos, não realizado pelo preço
  de agora, até 366 dias (`reportSince` sem o limite, para a janela `ALL`). `PnlWindow` é `All` ou `Range`;
  `ModePnlView` manda os dois blocos ao pool com o mesmo prazo (`block-timeout` 1200 ms) e nunca calcula com eles.
- **Relevância para o intent `261211-canvas-charts`**: dono natural da série horária do patrimônio PAPER e da rota
  dela; a série é só PAPER e fica fora do `modeview`.
- **Profundidade (2026-12-11)**: profunda no pico, na marcação, no P&L de período, nas janelas, na visão por modo e
  nas rotas; superficial nos motores REAL.


### realexecution
- **Local**: `apps/api/src/main/java/com/memetrade/realexecution/`
- **Responsabilidade**: ordens REAL (M6, `RealExecutionPort`): fila de decisões dos bots (`DecisionConsumer`), máquina
  de estados `PROPOSED` → `QUOTED` → `SIGNED` → `SENT` → `CONFIRMED`/`FAILED`/`AMBIGUOUS`/`CANCELLED`
  (`RealOrderStateMachine`, `OrderTransitions`, `OrderDriver`), cotação e swap pela Jupiter (`JupiterClient`,
  `SwapRouter`, `QuoteMath`), montagem da mensagem Solana sem SDK (`domain/solana`), sessão de assinatura do modo
  Assinada (`SigningSessionService`, `SigningDeadlineJob`), confirmação e ordem ambígua (`ConfirmationJob`,
  `AmbiguousJob`), assentamento e lançamentos no ledger REAL (`OrderSettlement`, `RealOrderLedger`,
  `RealLedgerEntries`), modo da pessoa (`RealModeService`), liquidação "vender tudo e sacar" (`LiquidationService`,
  `LiquidationJob`), métricas, expurgo e saúde das dependências (`UpstreamHealthJob`).
- **Dados**: `real_decision_request`, `real_order` (origem `BOT` com `bot_id` ou `USER_LIQUIDATION` sem `bot_id`),
  `real_liquidation` (0019).
- **Relevância para o intent `261121-paper-real-unico`**: `real_order.bot_id` é a única ligação entre uma venda ou
  compra REAL e um bot; as vendas da liquidação ficam sem bot.
- **Profundidade**: profunda nas interfaces, no modelo, na liquidação e nos lançamentos; superficial no `OrderDriver`,
  no cliente da Jupiter e nos jobs.

### realexits
- **Local**: `apps/api/src/main/java/com/memetrade/realexits/`
- **Responsabilidade**: saídas condicionais da API Trigger da Jupiter (stop, alvo, OCO; `ConditionalService`,
  `ConditionalStateMachine`, `TriggerPort`, `SimulatedTriggerAdapter`), uma por posição (mint) da carteira do bot;
  leitura e cancelamento (`ConditionalReadJob`, `ConditionalCancelJob`); gravação da venda executada no ledger REAL
  (`FillPosting`: `SWAP_FILL_OUT` e `NETWORK_FEE` com a referência `conditional:<id>`); `ExitGuardService` implementa o
  `PositionExitGuard` do M6; eventos do canal ao vivo; exportação fiscal CSV (`fiscal/*`, `VENDA_CONDICIONAL` para as
  referências `conditional:`); métricas e expurgo.
- **Dados**: `real_conditional_order` (0022), sem `bot_id`.
- **Relevância para o intent `261121-paper-real-unico`**: a venda condicional não cria `real_order`, então fica fora do
  P&L REAL e não tem bot; é uma das "vendas sem bot" que o intent manda ratear.
- **Profundidade**: profunda no modelo, na gravação da venda, nas interfaces e no mapeamento fiscal; superficial nos jobs
  e na criação.

### administration
- **Local**: `apps/api/src/main/java/com/memetrade/administration/`
- **Responsabilidade**: kill switch (estado único com versão, histórico append-only, `KillSwitchService`,
  `KillSwitchApplier` como único chamador da pausa do sistema, `ApplyLock`, `KillSwitchReconciler` a cada 30 s e na
  subida), estado do sistema com contagens (`SystemStatusAssembler`), lista de tenants.
- **Relevância para o Trading REAL**: pausa todos os bots; não cancela transações enviadas nem ordens condicionais
  externas.
- **2026-12-01**: `web/RealAdminController` (`/api/v1/admin/real`) expõe usuários REAL e liberação, teto, lista de
  bloqueio de tokens (`GET`/`POST /token-blocks`, `DELETE /token-blocks/{mint}`), kill switch REAL, divergências com
  compensação e confirmação de restauração; cada mudança tem `Idempotency-Key`, motivo, uma transação e
  `AdminAccess.requireAdministrator`; chama só `botwallet.api` e `riskcontrol.api`. Nenhuma configuração de descoberta
  ou de filtro padrão existe.
- **Relevância para o intent `261201-bot-delete-discovery`**: molde da rota administrativa nova do filtro padrão
  (idempotência, motivo, auditoria pelo módulo dono, `Cache-Control: no-store`).
- **Profundidade**: profunda (2026-12-01).

### feedback
- **Local**: `apps/api/src/main/java/com/memetrade/feedback/`
- **Responsabilidade**: envio de comentário idempotente com limite de 10 por hora, listagem administrativa sem pessoa
  nem carteira, expurgo diário de 180 dias pelo papel `feedback_retention`, porta J3 para a privacidade.
- **Profundidade**: superficial.

### privacy
- **Local**: `apps/api/src/main/java/com/memetrade/privacy/`
- **Responsabilidade**: catálogo de retenção e sua conformidade, pedidos de titular (criação, transições, verificação
  por assinatura, prazos, expurgo de 12 meses), resumo de acesso montado pelas portas J1 a J4, anonimização de conta
  (para os bots, revoga sessões, apaga feedback, anula o endereço da carteira).
- **Relevância para o Trading REAL**: a anonimização hoje assume só fundos virtuais.
- **Profundidade**: superficial.

### ops
- **Local**: `apps/api/src/main/java/com/memetrade/ops/`
- **Responsabilidade**: `MigrationRunner` (perfil `migrate`) e `HealthProbe` (healthcheck do contêiner sem curl).
- **Profundidade**: profunda.

### db-migrations
- **Local**: `apps/api/src/main/resources/db/changelog/`
- **Responsabilidade**: 15 changesets SQL formatados para Liquibase, de `0001-identity` a `0015-anonymization`, com
  `CHECK` de modo, gatilhos append-only, matriz de privilégios por coluna e papéis de retenção; expand-contract com
  rollback declarado.
- **Profundidade**: profunda nas estruturas, modos, gatilhos e privilégios.
- **2026-12-11**: 34 changesets (`0001-identity` a `0034-real-close-request`), aditivos, cada um com
  `--rollback`. `observation_sample` está em `0006-discovery.sql` (índices por token, campo e instante e por instante;
  `autovacuum_vacuum_scale_factor = 0.02`); `equity_peak` e `pnl_daily` em `0008-ledger-pnl.sql`; `shedlock` em
  `0005-audit-trail.sql`; `market_token_resolved` em `0031-market-resolved.sql`. O próximo changeset livre é o `0035`.
- **Profundidade (2026-12-11)**: profunda nas tabelas da área; lista dos demais.


### api-resources
- **Local**: `apps/api/src/main/resources/` (exceto `db/`)
- **Responsabilidade**: configuração por perfil (`application.yml`, `-worker`, `-migrate`, `-test`, `-loadtest`), logs
  JSON mascarados (`logback-spring.xml`), termos v1 e v2 com aviso de risco, política de privacidade e tabela de
  retenção, registro de rotas e jobs (`tenancy/route-registry.yml`, 72 entradas).
- **Profundidade**: profunda.

### api-tests
- **Local**: `apps/api/src/test/`
- **Responsabilidade**: 169 classes de teste unitário, 170 de integração (Testcontainers com PostgreSQL real), regras
  ArchUnit, contratos OpenAPI, migrações e compatibilidade, configuração por processo, observabilidade, Compose e
  workflows, registro de rotas, ferramenta de carteira de teste (`tools/SmokeWalletTool`); suporte em `testsupport/`.
- **Profundidade**: profunda nas regras de arquitetura; superficial no restante (estrutura e nomes).

## Frontends

### web-app
- **Local**: `apps/web/`
- **Responsabilidade**: app do convidado — entrada por carteira, convite com aceite, tela Conta, painel ao vivo,
  scanner com avaliação, bots (lista, assistente, detalhe), P&L, ledger e reconciliação, documentos legais, reaceite,
  pedidos de titular, feedback; CSP com nonce; token só em memória; tipos gerados do OpenAPI guest.
- **Profundidade**: profunda em `package.json`, `jest.config.ts`, `middleware.ts` e `features/auth/wallets.ts`;
  superficial no restante. (Estado de 2026-11-13; as partes abaixo foram relidas em 2026-11-21. Desde o intent
  `261113-trading-real-bot` o app também tem a área REAL em `src/app/real/` e `src/features/real/`.)
- **2026-12-06**: 20 telas (rotas em [code-structure.md](code-structure.md#rotas-e-telas)), 294 arquivos em `src/` (96 de
  teste), 27.294 linhas de produção; configuração: `next.config.ts` (`standalone`), `tsconfig.json` (`strict`,
  `noUncheckedIndexedAccess`), `jest.config.ts` (jsdom, `@/` → `src/`, piso de 80% de linhas, exclusões fixas),
  `eslint.config.mjs` (regras por pasta), `.prettierrc.json`, `Dockerfile` (lockfile, usuário não root, saúde por
  `/api/health`); `middleware.ts` com `style-src 'self' 'nonce-…'`; dependências de produção numa lista fechada de 7
  pacotes conferida por `features/real/real-lint.test.ts`; testes que leem o código (`lib/shell.test.tsx`,
  `features/dashboard/lint-rules.test.ts`, `content/prohibited-terms.test.ts`). Nenhuma biblioteca de UI, CSS ou ícones.
- **Relevância para o intent `261206-frontend-redesign`**: dono das 20 telas, do `package.json` e do lockfile que
  recebem Tailwind e shadcn/ui, da configuração do PostCSS (inexistente) e da CSP.
- **Profundidade (2026-12-06)**: profunda na configuração, no middleware, no leiaute raiz, nas rotas e nos testes que
  leem o código; superficial no corpo das telas das features.

- **2026-12-10**: 20 telas (as mesmas); 336 arquivos em `src/` (115 de teste), 29.271 linhas de produção; dependências
  de produção numa lista fechada de 17 pacotes (as 7 de antes mais 5 do Radix, `class-variance-authority`, `clsx`,
  `get-nonce`, `lucide-react` e `tailwind-merge`); `postcss.config.mjs` com `@tailwindcss/postcss`; `layout.tsx` com
  Inter e JetBrains Mono por `next/font/google` e o `NonceProvider`; `middleware.ts` sem mudança de CSP; nenhuma rota com
  `loading.tsx` nem `<Suspense>` (guard `app/streaming-guard.test.ts`); `e2e-captures/` para as capturas manuais.
- **Relevância para o intent `261210-restyle-v2`**: dono do `layout.tsx` (fontes e lugar de um script de tema), do
  `package.json` e da lista fechada, do `jest.setup.ts` (mock de fontes) e das 20 telas nos dois temas.
- **Profundidade (2026-12-10)**: profunda na configuração, no leiaute raiz, no middleware, nos testes que leem o código e
  nas rotas; superficial no corpo das telas.

### web-shell
- **Local**: `apps/web/src/components/` (`shell/AppShell.tsx`, `shell/PrimaryNav.tsx`, `shell/NoticesRegion.tsx`,
  `shell/WalletBadge.tsx`, `shell/SiteFooter.tsx`, `shell/session-account.ts`, `TableScroll.tsx`, `SimulatedBadge.tsx`,
  `DesktopOnlyNotice.tsx`) e `apps/web/src/app/layout.tsx`
- **Responsabilidade**: moldura única das telas logadas: cabeçalho com "MemeTrade Analytics" e a etiqueta "MODO PAPER
  (simulado)" (ou PAPER + selo REAL com carteira do bot ativa), navegação principal com `aria-current`, "Feedback",
  carteira abreviada, "Sair", faixa de assinatura do modo Assinada, região "Avisos" (`aria-live="polite"`, junta
  mensagens em 2 s), aviso do canal ao vivo, `main#conteudo` rotulado pelo h1, rodapé legal com a versão aceita; tabela
  larga com rolagem própria (`TableScroll`); selo SIMULADO; aviso "só computador" abaixo de 1280 px (fora de `/termos` e
  `/privacidade`).
- **Dependências**: `features/dashboard/messages` (`navMessages`), `features/auth` (`SignOutButton`),
  `features/feedback` (`FeedbackButton`), `features/live` (`LiveChannelAnnouncer`), `features/real` (`RealBadge`,
  `SigningBanner`, `useSessionReal`).
- **`data-testid` da moldura**: `app-shell`, `app-mode-tags`, `app-real-badge`, `app-primary-nav`,
  `app-nav-<seção>-link`, `app-nav-real-badge`, `app-notices-region`, `skip-to-content-link`, `desktop-only-notice`,
  `simulated-badge`.
- **Testes**: `shell/AppShell.test.tsx`, `shell/SiteFooter.test.tsx`, `lib/shell.test.tsx`.
- **Relevância para o intent `261206-frontend-redesign`**: o "layout de cada app com a navegação" do escopo Must troca
  aqui; os `data-testid`, `aria-current` e a ordem dos itens precisam ficar.
- **Profundidade (2026-12-06)**: profunda.

- **2026-12-10**: arquivos de hoje: `shell/AppShell.tsx`, `TopBar.tsx` (novo), `PrimaryNav.tsx`, `Logo.tsx` (novo),
  `NoticesRegion.tsx`, `WalletBadge.tsx`, `SiteFooter.tsx`, `session-account.ts`, mais `Address.tsx`,
  `DesktopOnlyNotice.tsx`, `SimulatedBadge.tsx`, `TableScroll.tsx` e `screen-classes.ts`. Barra lateral fixa de 240 px
  a partir de 1280 px (`app-sidebar`, `app-logo`), topo fixo (`TopBar`) com o botão "Menu" (`app-menu-button`) que abre
  a navegação num `Sheet` (`app-menu-sheet`) abaixo de 1280 px, selo do modo (`app-simulated-badge` ou `app-mode-tags`
  com `app-real-badge`), "Feedback", carteira e "Sair"; `main#conteudo` até 1200 px. A cópia da navegação dentro do
  painel não tem `data-testid`. O `Logo` é um "M" sobre `bg-primary` ao lado de "MemeTrade Analytics".
- **Relevância para o intent `261210-restyle-v2`**: o topo é o lugar do botão "Tema escuro"; o `Logo` e o `icon.svg`
  levam a marca; os `data-testid` acima e o `aria-current` ficam.
- **Profundidade (2026-12-10)**: profunda.

### web-styles
- **Local**: `apps/web/src/app/globals.css`, `apps/web/src/lib/theme/tokens.ts`
- **Responsabilidade**: tema escuro único: variáveis `:root` (`--background` `#0f1115`, `--surface` `#171a21`,
  `--surface-raised` `#1f232c`, `--text` `#e8eaed`, `--text-muted` `#b3b9c4`, `--accent` `#8ab4ff`, `--focus` `#ffd166`,
  `--danger` `#ff8a80`, `--warning` `#ffcc66`, `--unknown` `#c9b8ff`, `--border` `#3a404c`, `--real` `#f59e0b`), pilha de
  fontes do sistema, foco visível de 3 px, estilos de elemento (`button`, `button.secondary`, `main`), cerca de 90 classes
  por tela (`.scanner-layout`, `.assessment-panel`, `.pnl-mode-block`, `.real-card`, `.dialog`, `.notice-*`,
  `.value-tooltip`, `.term-tip`, `.table-scroll`, `.visually-hidden` e outras) e 5 blocos para até 767 px; `tokens.ts`
  repete as cores em TypeScript com `textPairs` e `contrastRatio` (WCAG 2.1).
- **Testes**: contraste de 4,5:1 em `lib/shell.test.tsx` e para o âmbar do REAL em
  `features/real/components/base.test.tsx` (o `tokens.test.ts` citado nos comentários não existe no web).
- **Relevância para o intent `261206-frontend-redesign`**: o "CSS antigo" que sai no fim da parte 3 é este arquivo; o
  tema novo substitui os dois lugares e precisa manter o teste de contraste.
- **Profundidade (2026-12-06)**: profunda.

- **2026-12-10**: `globals.css` (95 linhas) só com a entrada do Tailwind, o `theme.css` e a camada `base` em `@apply`;
  `theme.css` (131 linhas) com o tema escuro único (`:root` com `color-scheme: dark`, 20 cores e o raio), o `@theme
  inline`, as fontes, 6 animações e o bloco de movimento reduzido; `lib/theme/contrast.ts` (pares e leitor do `:root`)
  no lugar do `tokens.ts`, que saiu. Testes: `app/theme.test.ts` (contraste, variáveis, paridade com o admin),
  `app/styles-guard.test.ts` (sem CSS à mão nem classes antigas), `app/durations.test.ts` (até 200 ms),
  `lib/shell.test.tsx` e `features/real/components/base.test.tsx` (contraste).
- **Relevância para o intent `261210-restyle-v2`**: o tema claro e o escuro entram neste arquivo; o leitor do `:root` e
  os testes de contraste precisam passar a ler as duas paletas.
- **Profundidade (2026-12-10)**: profunda.

### web-ui-kit
- **Local**: `apps/web/src/components/ui/`, `apps/web/src/lib/utils.ts`, `apps/web/src/lib/csp/NonceProvider.tsx`
- **Responsabilidade**: cópia do shadcn/ui só com o que as telas usam: `alert`, `alert-dialog`, `badge` (variantes
  `simulated`, `real`, `unknown`, `state`), `button` (6 variantes e 4 tamanhos, `asChild` pelo `Slot`), `card`
  (`Card`, `CardSection`, cabeçalho e título), `dialog` (Radix, com `portal` opcional e sem botão de fechar próprio),
  `input` (`fieldClasses`), `label`, `native-controls` (classes de `<select>`, rádio e caixa nativos), `separator`,
  `sheet` (painel lateral pela esquerda), `skeleton`, `table`; `cn()` (`clsx` com `tailwind-merge`); `NonceProvider`
  entrega o nonce ao Radix.
- **Dependências**: `@radix-ui/react-*`, `class-variance-authority`, `clsx`, `tailwind-merge`, `get-nonce`.
- **Testes**: `badge-alert.test.tsx`, `button.test.tsx`, `fields.test.tsx`, `layout-parts.test.tsx`,
  `overlays.test.tsx`, `lib/csp/NonceProvider.test.tsx`.
- **Relevância para o intent `261210-restyle-v2`**: o selo de seis variantes, os botões, os campos, os cartões e o menu
  do canvas mudam aqui; o kit é copiado igual no admin.
- **Profundidade (2026-12-10)**: profunda.

### web-bots
- **Local**: `apps/web/src/features/bots/`, `apps/web/src/app/bots/`
- **Responsabilidade**: lista de bots com estado, motivos de pausa e ações válidas (`BotList`), criação com modelo e
  nome (`BotCreate`), assistente de configuração e limites (`BotWizard`, `LimitFields`, `validation.ts`), detalhe do bot
  com comandos, decisões, ordens e posições abertas pelo P&L PAPER do bot (`BotDetail`, que chama
  `api.getPnl({ from, to, botId })` e usa `features/pnl/BotTradesTable`); rotas `/bots`, `/bots/new`,
  `/bots/new/[botId]`, `/bots/[botId]`.
- **Relevância para o intent `261121-paper-real-unico`**: toda a feature é PAPER: títulos "Bots PAPER", botão "Iniciar
  bot PAPER", nenhuma escolha nem exibição de `market`; `createBot` não envia `market`. (Estado de 2026-11-21.)
- **2026-12-01**: a feature tem hoje o filtro por modo (`BotModeFilter`), o passo do modo na criação (`ModeStep`,
  `getRealEligibility`, `RealConfirmDialog`), o passo de limites REAL só leitura (`RealBotLimitsStep`) e o detalhe com o
  P&L por modo e as linhas do bot (`getPnlByMode`, `listBotPnlLines`). `states.ts` mostra só as ações aceitas
  (`validCommands`: VALIDATED→start, ACTIVE→pause/stop, PAUSED→resume/stop); `validation.ts` e `BotWizard.tsx` repetem
  BR1.3 (`selectionEmpty`). 32 arquivos, 9 de teste.
- **Relevância para o intent `261201-bot-delete-discovery`**: a ação "Excluir" com desfazer e o passo de seleção sem
  token nem regra mudam aqui.
- **Profundidade (2026-12-01)**: profunda em `states.ts`, `validation.ts`, no assistente e nas rotas; superficial nos
  testes.
- **2026-12-06**: 49 arquivos (18 de teste); a exclusão e a descoberta entraram (`DeleteBotDialog`, `UndoToast`,
  `deletion-state.ts`, `deletion-messages.ts`, `RealCloseDialog`, `close-messages.ts`, `SelectionStep`,
  `EditSelectionDialog`, `BotFilterPanel`, `LastCycleTokens`, `RealDiscoveryAcceptance`, `useDefaultFilter.ts`,
  `BotNotFound`); maiores arquivos `BotDetail.tsx` (851 linhas), `BotWizard.tsx` (584), `BotList.tsx` (551),
  `SelectionStep.tsx` (415); diálogo próprio (`Dialog.tsx`) e dica de termo (`Term`); o spec
  `zz-bot-deletion` procura botões e diálogos pelo nome acessível ("Excluir o bot <nome>", "Desfazer", "Apagar
  rascunho").
- **Profundidade (2026-12-06)**: superficial (arquivos, diálogos e marcação).

### web-real
- **Local**: `apps/web/src/features/real/`
- **Responsabilidade**: área REAL do convidado: visão geral com o cartão do P&L REAL (`OverviewScreen`, `RealPnlCard`),
  ativação da carteira do bot, depósito e saque, modo de operação, ordens e assinatura do modo Assinada
  (`SigningBanner`, `SigningDialog`, `sign-transaction.ts`), saídas condicionais (`ConditionalDialog`,
  `ConditionalsTab`), exportação fiscal (`FiscalExportPanel`), cartão REAL do painel (`DashboardRealPnl`, só com
  carteira ativa); valores em `bigint` (`money.ts`), DTOs convertidos em `api.ts`, `real-lint.test.ts` com as proibições
  da pasta.
- **Relevância para o intent `261121-paper-real-unico`**: o P&L REAL é mostrado por posição (mint), sem bot; a
  conversão `toPnl` e o cartão são o ponto de partida do P&L REAL por bot e do total REAL.
- **Profundidade**: profunda em `api.ts`, `money.ts` e nos cartões de P&L; superficial nas telas de carteira, modo,
  ordens e assinatura.
- **2026-12-06**: 49 arquivos (17 de teste); `components/ModalDialog.tsx` usa o `<dialog>` nativo com `showModal()`;
  `RealBadge` (◆ REAL em âmbar) aparece no cabeçalho e na navegação; `real-lint.test.ts` guarda também a lista fechada
  das dependências de produção do app; o bloco REAL do ESLint vale para `src/features/real/**` e `src/app/real/**`.
- **Profundidade (2026-12-06)**: superficial (arquivos, diálogo, selo e teste de dependências).

### web-dashboard
- **Local**: `apps/web/src/features/dashboard/`
- **Responsabilidade**: painel `/` com o cartão de bots (`BotsCard`, `BotRow`), o cartão do P&L PAPER do dia
  (`PnlCard`, rótulo "MODO PAPER (simulado)") e o cartão REAL (`DashboardRealPnl`) lado a lado, nunca somados; estado
  (`dashboard-reducer.ts`, `dashboard-loader.ts`, `DashboardProvider`), canal ao vivo por `fetch` (`sse-reader.ts`,
  `stream-client.ts`, `envelopes.ts`, que já aceita `market` no resumo do bot), avisos de dados.
- **Relevância para o intent `261121-paper-real-unico`**: o cartão de bots se chama "Bots PAPER" e o de P&L é só PAPER;
  o total por modo e a lista única passam por aqui.
- **Profundidade**: profunda na tela, nos cartões, nos textos e nos envelopes; superficial no cliente do canal e nos
  testes.
- **2026-12-06**: 32 arquivos (10 de teste); os cartões por modo estão em `DashboardModeCards`; `messages.ts` da feature
  guarda os textos da navegação (`navMessages`) usados pela moldura; `dashboard-layout.test.ts` e `lint-rules.test.ts`
  leem o código.
- **Profundidade (2026-12-06)**: superficial.
- **2026-12-11**: `DashboardScreen` monta `BotsCard` e `DashboardModeCards`; os cartões por modo leem
  `GET /api/v1/pnl/by-mode?period=ALL` (com `market` ao tentar de novo ou por evento) e a elegibilidade REAL em
  paralelo; cada cartão tem janela de 30 s de atualização (`windowedRefresh`) disparada por `pnl.updated` (PAPER) ou
  pelos estados finais REAL; os valores são escritos por `PnlModeBlock` (`variant="compact"`). O carregador lê bots,
  última ordem, reconciliação e o fallback de fontes. Nenhum gráfico.
- **Relevância para o intent `261211-canvas-charts`**: o gráfico do P&L PAPER entra no bloco Simulado, sem tocar o
  bloco Real.
- **Profundidade (2026-12-11)**: profunda na tela, nos cartões por modo, no carregador e nas ações do redutor.
### web-scanner
- **Local**: `apps/web/src/features/scanner/`
- **Responsabilidade**: tela S3 (`ScannerScreen`): filtros no endereço, páginas por cursor, atualização dos valores a
  cada 15 s na mesma página sem mover foco nem seleção, tokens novos esperando "Atualizar lista"; `ScannerTable` com as
  colunas token, preço, liquidez, volume 24 h, holders, idade, cobertura e risco dentro de `TableScroll`; células com
  dica própria (`MarketValueCell`, `RiskCell`); painel lateral não modal de avaliação (`AssessmentPanel`, fatores e
  pesos) aberto pela linha; avisos de fonte (`DataSourceNotice`).
- **Relevância para o intent `261211-canvas-charts`**: a tendência por token entra numa coluna ou célula da tabela e o
  gráfico de preço no painel de detalhe; os specs leem `scanner-row-*`, `scanner-coverage-*` e a estrutura da tabela.
- **Profundidade (2026-12-11)**: profunda na tela, na tabela e no painel; superficial nos testes.



### web-pnl-route
- **Local**: `apps/web/src/app/pnl/`
- **Responsabilidade**: rota `/pnl`, página fina que monta `features/pnl/PnlScreen` (P&L, ledger e reconciliação
  PAPER).
- **Profundidade**: profunda na página; `features/pnl` não foi lida nesta execução.
- **2026-12-06**: `features/pnl` tem 33 arquivos (14 de teste), entre eles `PnlModeBlock.tsx` (894 linhas, o maior
  componente do app), `ComparisonView.tsx` (490, com os `<select>` nativos `compare-paper-select` e
  `compare-real-select`), `PeriodSelector`, `BotPnlLines`, `ProratedLines`, `PnlDeletedRow` (`data-deleted="true"`) e
  `SignedValue` (`data-status="UNKNOWN"`).

### admin-app
- **Local**: `apps/admin/`
- **Responsabilidade**: app do administrador — entrada por carteira da lista, estado do sistema, convites, feedback,
  kill switch com faixa de aviso, pedidos de titular e anonimização, documentos legais; tipos gerados do OpenAPI admin.
- **2026-12-01**: rotas em `src/app/` (`/`, `/convites`, `/feedback`, `/kill-switch`, `/pedidos`, `/pedidos/[id]`,
  `/pedidos/novo`, `/privacidade`, `/termos`, `/real`, `/real/usuarios/[id]`, `/real/tokens`, `/real/kill-switch`,
  `/real/divergencias`, `/real/restauracao`), cada página fina dentro de `AdminShell`; features `accounts`, `auth`,
  `data-requests`, `feedback`, `invites`, `killswitch`, `layout` (navegação: Estado, Convites, Kill switch, REAL,
  Feedback, Pedidos), `legal`, `real` (telas, `useAdminLoad`, `useAdminAction` com chave nova por ação,
  `AdminActionDialog`, `money.ts`, `real-lint.test.ts`) e `status`. `RealTokensScreen` é o modelo mais próximo de uma
  tela de configuração com motivo e confirmação.
- **Relevância para o intent `261201-bot-delete-discovery`**: a tela nova do filtro padrão entra como rota e feature
  aqui, com item novo na navegação.
- **Profundidade**: profunda na estrutura, nas rotas e na tela de tokens (2026-12-01); superficial nas demais telas.
- **2026-12-06**: 17 telas (entraram `/filtro-padrao` com `features/default-filter` e `/metas` com
  `features/beta-goals`); `/termos` e `/privacidade` ficam fora do `AdminShell`; 108 arquivos em `src/` (22 de teste),
  8.144 linhas de produção; moldura em `features/layout/` (`AdminShell` decide entre `AdminSignIn`, `RestrictedAccess`
  e `AdminLayout`; `AdminLayout` com 8 links `admin-nav-*` sem `aria-current`, carteira `admin-wallet`, `admin-sign-out`,
  `KillSwitchBanner`, nota `admin-no-personal-data`, `SiteFooter`); diálogos em `components/Dialog.tsx` (`div
  role="dialog"`) e `features/real/components/AdminActionDialog.tsx` (`<dialog>` nativo); `middleware.ts` com
  `style-src 'self' 'unsafe-inline'`, `Permissions-Policy` e `no-store` em toda página; `dev` na porta 3001 e `start` na
  3000 (dentro do contêiner); `SystemStatusPage` marca cada contagem com `data-state="known|unknown"`.
- **Relevância para o intent `261206-frontend-redesign`**: dono das 17 telas da parte 4 do escopo, da segunda cópia dos
  componentes e do tema e do CSS antigo do admin.
- **Profundidade (2026-12-06)**: profunda na configuração, no middleware, no leiaute, na moldura, nos diálogos e no
  estado do sistema; superficial no corpo das demais telas.

- **2026-12-10**: 17 telas (as mesmas); 140 arquivos em `src/` (34 de teste), 9.428 linhas de produção; lista fechada
  de 16 pacotes de produção (a do web sem `get-nonce`); `postcss.config.mjs`; `layout.tsx` com as mesmas fontes e o
  `SkipLink`, sem ler o nonce; `middleware.ts` sem mudança (`style-src 'self' 'unsafe-inline'`). Moldura em
  `features/layout/`: `AdminLayout` (barra lateral `admin-sidebar` com o nome em texto `admin-app-name`, topo com
  `admin-menu-button` e `admin-menu-sheet`, `admin-area`, `admin-wallet`, `admin-sign-out`,
  `admin-no-personal-data`), `AdminNav` (8 links `admin-nav-*`, agora com `aria-current`), `KillSwitchBanner`.
  `SystemStatusPage` mantém `data-state="known|unknown"` num `<div>` com as classes do `Card`.
- **Relevância para o intent `261210-restyle-v2`**: o mesmo comportamento de tema do web e a marca grafite entram no
  `AdminLayout` e no `layout.tsx`.
- **Profundidade (2026-12-10)**: profunda na configuração, no leiaute, na moldura e nos testes que leem o código;
  superficial no corpo das telas.

### admin-styles
- **Local**: `apps/admin/src/app/globals.css`, `apps/admin/src/lib/theme/tokens.ts`, `apps/admin/src/lib/theme/tokens.test.ts`
- **Responsabilidade**: as mesmas variáveis do web mais `--banner-background` `#3d1414` (faixa do kill switch), cerca de
  40 classes (`.status-grid`, `.kill-switch-banner`, `.deadline-alert`, `.filter-form`, `.goal-indicators`, `.dialog`,
  `.legal-*`, `.table-scroll` e outras) e 2 blocos para até 767 px; `tokens.ts` com as cores, 15 pares e o cálculo de
  contraste; `tokens.test.ts` exige 4,5:1 em todos os pares.
- **Relevância para o intent `261206-frontend-redesign`**: o tema do admin precisa sair do mesmo arquivo de tema do web
  (restrição C-04 do intent) sem perder `bannerBackground` e o teste de contraste.
- **Profundidade (2026-12-06)**: profunda.

- **2026-12-10**: `globals.css` com a entrada do Tailwind, o `theme.css` e uma camada `base` mínima; `theme.css` igual
  ao do web byte a byte (sem a cor `--banner-background` de antes; a faixa do kill switch usa as cores do tema);
  `tokens.ts` e `tokens.test.ts` saíram; testes `app/theme.test.ts`, `app/styles.test.ts`, `app/durations.test.ts` e o
  contraste do âmbar em `features/real/real-admin.test.tsx`.
- **Profundidade (2026-12-10)**: profunda.

### admin-ui-kit
- **Local**: `apps/admin/src/components/ui/`, `apps/admin/src/lib/utils.ts`
- **Responsabilidade**: a mesma cópia do kit do web, arquivo por arquivo (inclusive os 5 testes); sem `NonceProvider`
  (a CSP do admin aceita estilo inline).
- **Relevância para o intent `261210-restyle-v2`**: toda mudança no kit do web precisa ser repetida aqui.
- **Profundidade (2026-12-10)**: profunda.

### openapi-contracts
- **Local**: `apps/api/openapi/`
- **Responsabilidade**: contratos gerados do código e versionados: `openapi-guest.yaml` (61 operações em 2026-12-01) e
  `openapi-admin.yaml` (38 operações); os testes de contrato e o `check:api` dos apps comparam.
- **Relevância para o intent `261201-bot-delete-discovery`**: a rota de exclusão e a de filtro padrão mudam os dois
  arquivos e os tipos gerados dos dois apps.
- **Profundidade**: profunda nas rotas de bots, P&L, scanner e administração REAL (2026-12-01).
- **2026-12-11**: `openapi-guest.yaml` com 69 operações e `openapi-admin.yaml` com 42; nenhum esquema de série,
  histórico ou variação em 24 h no contrato do convidado.
- **Profundidade (2026-12-11)**: contagem e busca de esquemas.


### e2e-tests
- **Local**: `apps/web/e2e/`
- **Responsabilidade**: 15 specs Playwright (U1 a U9 exceto U6, documentos legais, reaceite, pedidos de titular,
  anonimização, prontidão do executor), suporte de carteira de teste e de leitura da trilha; rodados por
  `scripts/verify.sh`.
- **Profundidade**: superficial.
- **2026-12-06**: 27 arquivos `*.spec.ts` em 25 pastas (os de 2026-11-13 mais `real-bot-wallet`, `real-ops`,
  `real-swap`, `real-ui`, `real-v1-exports`, `real-v2-exits` e os `zz-*` que mudam a conta do smoke e rodam por último),
  94 chamadas `test(`; `playwright.config.ts`: Chromium 1440x900, `pt-BR`, `America/Sao_Paulo`, 1 worker, sem repetição,
  `forbidOnly` na CI, sem servidor próprio. Como os specs localizam: 559 `getByTestId`, 35 `getByRole` (`heading` por
  nível e nome, `dialog` e `alertdialog` por nome, `button` por nome, `region` por nome, `link`, `listitem`,
  `columnheader`, `checkbox`, `status`, `main`), 6 `getByText`, 3 `getByLabel` (opções de modo "Assinada", "Automática
  total", "Automática nas saídas"), 21 seletores CSS (`[data-testid^=…]`, `[data-status]`, `[data-deleted]`,
  `[role="tooltip"]` dentro da célula, `tbody tr`, `td`, `th[title=…]`, `#invite-terms-heading`, `[id=…]`), 179
  asserções de texto, 25 `check()`, 6 `selectOption` em `<select>` nativo, 38 `keyboard.press`, 25 `toBeFocused`,
  medição de `scrollWidth - clientWidth` em 320 e 360 px; atributos conferidos: `aria-current`, `aria-disabled`
  (`mode-REAL`), `aria-expanded` (botão do índice dos documentos legais em tela estreita), `data-state` (`status-guests` do admin), `href`, `target`,
  `role`. Nenhuma comparação de imagem (`toHaveScreenshot`).
- **Relevância para o intent `261206-frontend-redesign`**: é a rede de segurança do redesenho; o que os specs leem é a
  lista do que não pode mudar.
- **Profundidade (2026-12-06)**: profunda nas estratégias de localização e na configuração; superficial no corpo dos
  specs.

- **2026-12-10**: 31 arquivos `*.spec.ts` em 29 pastas (novos: `csp-radix`, que confere o nonce do `<style>` da trava
  de rolagem e escuta `securitypolicyviolation`; `u3-real-csp`; `u4-admin-width`; `zz-u2-screen-width`); 127 chamadas
  `test(`; 608 `getByTestId`, 39 `getByRole`, 5 `getByText`, 3 `getByLabel`, 179 asserções de texto, 6
  `selectOption`, 27 `check()`, 44 `keyboard.press`, 32 `toBeFocused`, 14 medições de `scrollWidth`, 1 leitura de
  `data-state`; nenhuma comparação de imagem, de cor calculada ou de `prefers-color-scheme`. `playwright.config.ts`
  sem mudança (Chromium 1440x900). `apps/web/e2e-captures/` tira as capturas em 1280x900 e 360x800 em Chromium,
  Firefox e WebKit, à mão ou por um workflow manual, e confere o contorno de foco e a largura.
- **Relevância para o intent `261210-restyle-v2`**: os specs não leem cor nem tema; as capturas são a prova visual nos
  dois temas.
- **Profundidade (2026-12-10)**: profunda nas estratégias de localização e na configuração; superficial no corpo dos
  specs.

## Infraestrutura e entrega

### db-bootstrap
- **Local**: `infra/postgres/`
- **Responsabilidade**: cria e atualiza os logins (dono, aplicação, retenção) e os papéis de grupo `audit_retention`,
  `risk_retention`, `feedback_retention`; transfere a posse para o dono; privilégios padrão.
- **Profundidade**: superficial.

### compose-stack
- **Local**: `docker-compose.yml`, `infra/docker-compose.test.yml`, `apps/*/Dockerfile`, `.env.example`
- **Responsabilidade**: serviços `postgres`, `db-bootstrap`, `db-migrate`, `api`, `worker`, `web`, `admin`, todos em
  `127.0.0.1`, imagens base fixadas por digest, usuário não root, healthchecks, rede com faixa fixa; o worker não
  recebe a chave de assinatura, as origens nem o login de retenção; a sobreposição `test` semeia a conta e os convites
  do smoke.
- **Profundidade**: profunda.

### ci-workflows
- **Local**: `.github/workflows/`, `.github/dependabot.yml`, `.githooks/pre-commit`, `.gitleaks.toml`,
  `.gitleaks-version`, `security/exceptions.yml`
- **Responsabilidade**: CI (`backend`, `frontend`, `admin`, `contract`, `smoke`, `e2e`), segurança (Gitleaks, CodeQL,
  OWASP Dependency-Check, `pnpm audit`), carga manual, Dependabot, hook de pré-commit, exceções com validade.
- **Profundidade**: profunda.

### dev-scripts
- **Local**: `scripts/`
- **Responsabilidade**: `setup.sh` (liga o hook), `verify.sh` (gera carteira de teste fora do repositório, sobe o
  ambiente de teste, espera saúde e a primeira coleta, roda os specs, varre logs atrás de endereço completo, derruba
  tudo), `load-test.sh` e `load/*.mjs` (cenários de carga com testes próprios), `perf-audit.sh`.
- **Profundidade**: superficial (cabeçalho de `verify.sh` lido a fundo).
### load-scenarios
- **Local**: `scripts/load/`, `.github/workflows/load-test.yml`
- **Responsabilidade**: cenários de carga em `node:test` (`load-test.mjs` e um módulo por cenário, com testes próprios)
  e o workflow manual com 13 cenários. `pnl-by-mode.mjs`: 20 usuários, um por pessoa semeada
  (`LoadtestPnlSeed`: 5 bots PAPER e 5 REAL com 730 dias de histórico), uma leitura a cada 2 s, 60 s de aquecimento, 9
  leituras por ciclo (C4 `ALL`, `RANGE` 30 e 366 dias, `/real/pnl`, linhas por bot, comparação), portões p95 ≤ 1 s,
  atribuição p95 ≤ 500 ms, nenhuma resposta diferente de 200, `UNAVAILABLE` por tempo ≤ 0,5%; 30% dos bots marcados
  como excluídos. O job tem limite de 90 min nesse cenário.
- **Relevância para o intent `261211-canvas-charts`**: as rotas novas de série são leitura do servidor no P&L; o
  portão do `load-test` vale para elas, e mudar o workflow é com o fundador.
- **Profundidade (2026-12-11)**: profunda em `pnl-by-mode.mjs` e no workflow; superficial nos demais cenários.


### project-docs
- **Local**: `README.md`, `docs/adr/`, `docs/api/`, `docs/privacy/`, `PRD_MemeTrade_Analytics_v1.3_SaaS.md`,
  `PromptInicial.txt`
- **Responsabilidade**: guia de execução local, 5 ADRs, anexos de contrato por Unit, retenção e auditoria, requisito de
  produto.
- **Profundidade**: profunda nas seções do PRD sobre carteiras, REAL, risco, arquitetura e gates; superficial no
  restante.

## Atualização de 2026-12-13 (intent `261213-canvas-fidelity`)

Releitura no commit `200ed21` (código dos apps igual ao `b08d6de`). Cada entrada abaixo completa a entrada de mesmo
nome acima, ou é nova.

### web-text-catalogs
- **Local**: `apps/web/src/lib/i18n/messages.ts` (catálogo principal, 520 linhas) e os catálogos das features:
  `features/dashboard/messages.ts` (`dashboardMessages`, `navMessages`), `features/bots/messages.ts`,
  `features/data-requests/messages.ts` (os três importados pelo principal), `features/bots/mode-messages.ts`,
  `close-messages.ts`, `deletion-messages.ts`, `features/pnl/mode-messages.ts`, `features/real/messages.ts`,
  `features/legal/messages.ts` e `features/reacceptance/messages.ts` (fora do principal).
- **Responsabilidade**: todo texto de interface do app do convidado, em português do Brasil; textos com valor viram
  funções (`showing(from, to, total)`, `stepIndicator(step, name)`), estados e motivos viram `Record<string, string>`.
- **Usado por**: todas as telas e a moldura; o kit `src/components/ui` recebe o texto por propriedade.
- **Testes que o leem**: `content/prohibited-terms.test.ts` (só o catálogo principal e o que ele importa); os testes
  Jest das telas leem a maior parte dos textos pelo catálogo (`messages.*`), não pelo literal.
- **Relevância para o intent `261213-canvas-fidelity`**: quase toda troca de texto do canvas é uma linha aqui; os
  literais que os specs leem (lista em [code-quality-assessment.md](code-quality-assessment.md)) mudam junto com o
  spec. Os catálogos fora do principal escapam da varredura de termos proibidos.
- **Profundidade (2026-12-13)**: profunda no catálogo principal e no `navMessages`; os demais catálogos foram
  percorridos por busca de texto.

### admin-shell
- **Local**: `apps/admin/src/features/layout/` (`AdminShell.tsx`, `AdminLayout.tsx`, `AdminNav.tsx`,
  `AdminEntryHeader.tsx` com `BrandMark`, `KillSwitchBanner.tsx`, `KillSwitchContext.tsx`, `ThemeToggle.tsx`) e
  `apps/admin/src/features/real/components/RealSection.tsx` (abas do REAL e o selo "◆ REAL").
- **Responsabilidade**: barra lateral com a marca "M", "MemeTrade Admin", "Administração" e os 8 itens com ícone do
  `lucide-react` (Estado, Convites, Kill switch, REAL, Feedback, Pedidos LGPD, Filtro padrão, Metas do beta); topo com
  "Menu" (Sheet abaixo de 1280 px), o rótulo "Administração", "Tema escuro", "Administrador <carteira>", "Sair" e a
  nota fixa `admin-no-personal-data`; faixa do kill switch; `main#conteudo`; `SiteFooter` com os links legais. O h1
  fica em cada tela, como no web.
- **`data-testid`**: `admin-shell`, `admin-sidebar`, `admin-app-name`, `admin-menu-button`, `admin-menu-sheet`,
  `admin-area`, `admin-wallet`, `admin-sign-out`, `admin-no-personal-data`, `admin-nav-<item>`, `kill-switch-banner`.
- **Testes**: `features/layout/layout.test.tsx`, `AdminFrame.test.tsx`, `AdminEntryHeader.test.tsx`,
  `ThemeToggle.test.tsx`; `lib/theme/parity.test.ts` (kit e tema iguais aos do web); o spec `u4-admin-width` lê o link
  "Estado" focado no Sheet.
- **Relevância para o intent `261213-canvas-fidelity`**: o topo do canvas (`AdminTop`) leva o h1 da tela com o selo
  REAL nas telas do REAL e não tem a nota fixa nem o rodapé; a nota (AC7.4.2) e o rodapé (BR1.11) são regras do
  produto.
- **Profundidade (2026-12-13)**: profunda em `AdminLayout.tsx` e `AdminNav.tsx`; superficial nos demais.

### web-shell (2026-12-13)
- Arquivos de hoje: `shell/AppShell.tsx`, `TopBar.tsx`, `PrimaryNav.tsx`, `Logo.tsx`, `ThemeToggle.tsx` (novo),
  `NoticesRegion.tsx`, `WalletBadge.tsx`, `SiteFooter.tsx`, `session-account.ts`. Barra lateral de 232 px
  (`w-58`) a partir de 1280 px; o menu (`PrimaryNav`) só tem texto, itens de 44 px com `aria-current`; o item
  "Carteira do bot" com o selo REAL só aparece com `useSessionReal().available`. O topo tem o selo do modo, "Tema
  escuro" (`theme-toggle`, `aria-pressed`), "Enviar feedback", a carteira (`app-wallet-badge`) e "Sair". A marca é
  "MemeTrade Analytics" (`navMessages.appName`).
- **Relevância para o intent `261213-canvas-fidelity`**: ícone por item, h1 no topo com o selo, marca "MemeTrade" e o
  lugar do selo REAL mudam aqui; `TopBar.test.tsx`, `AppShell.test.tsx` e `layout-parts.test.tsx` leem a marca, "Bots
  PAPER" e "◆".
- **Profundidade (2026-12-13)**: profunda.

### web-scanner (2026-12-13)
- `ScannerScreen.tsx` (494 linhas): filtros no endereço (`fromSearchParams`/`toSearchParams` de `filters.ts`), páginas
  por pilha de cursores, atualização silenciosa a cada 15 s, tokens novos esperando "Atualizar lista", estados de
  carregando, erro, inválido, todas as fontes com falha, aguardando a primeira coleta, vazio com e sem filtro; o
  `AssessmentPanel` só aparece depois de escolher uma linha e fecha com Esc ou "Fechar", devolvendo o foco ao botão da
  linha. `ScannerFiltersForm.tsx`: 8 controles à vista (idade com atalhos, liquidez, volume, holders, risco, origem,
  ordem e direção) e "Aplicar filtros", com `scanner-filter-<nome>`, `scanner-sort`, `scanner-order` e
  `<select>` nativos. `ScannerTable.tsx`: 10 colunas (Token, Price, 24h, Liquidity, Volume 24h, Holders, Idade,
  Cobertura, Risco, Tendência), cada linha com o botão `scanner-row-select-<mint>` ("Abrir avaliação de X").
  `AssessmentPanel.tsx`: `aside role="dialog" aria-modal="false"` com "Avaliação de X", resumo de preço, gráfico de preço
  (1h/4h/1D), indicador, fatores e pesos. Nenhum link para `/bots/new`.
- **Relevância para o intent `261213-canvas-fidelity`**: as 7 colunas do canvas, os 3 filtros à vista com "Mais
  filtros", a busca, o detalhe fixo e o botão "Criar bot PAPER com este token" mudam aqui.
- **Profundidade (2026-12-13)**: profunda na tela, nos filtros, na tabela e no painel; superficial nos testes.

### scanner (2026-12-13)
- Lista: `ScannerController` → `ScannerQueryParser` (lista fechada `ACCEPTED`) → `ScannerQuery` (com
  `filtersDigest`) → `ScannerService.list` → `MarketListingQuery.list` e `PriceHistoryQuery.change24h`; cursor
  `ScannerCursor` versão 2. Testes da lista: `ScannerQueryParserTest`, `ScannerCursorTest`, `ScannerServiceTest`,
  `ScannerControllerTest`, `ScannerListQueryIT`, `ScannerIT`, `ScannerListChange24hIT`, `ScannerRoutesIT`,
  `ScannerRateLimitIT`, `ScannerRateLimitFilterTest`; contrato em `contract/GuestOpenApiContractTest`.
- **Profundidade (2026-12-13)**: profunda em `ScannerController`, `ScannerQueryParser`, `ScannerQuery`,
  `ScannerService` e `ScannerCursor`; superficial nos testes, nos DTOs e nas demais rotas do módulo.

### marketdata (2026-12-13)
- `MarketListingQuery` (contrato da lista e da seleção da descoberta; record `Filters` com 6 campos opcionais e
  `anyActive()`) e `JdbcMarketListingQuery.build` (consulta única com CTEs `live`, `cand`, `pivot`, `scored`,
  `classified`, `ordered`, `counted`); `ListingMembership` é o predicado de pertencer à lista, dividido com o preço
  horário.
- **Profundidade (2026-12-13)**: profunda nos três arquivos da lista; o restante do módulo não foi relido.

### e2e-tests (2026-12-13)
- 32 pastas em `apps/web/e2e/` (mais `support/` e `runner/`); o `verify.sh` roda 29 delas (linhas 161-162), 110 casos
  em 31 arquivos no commit de partida (medida da viabilidade). `zz-admin-default-filter` fica fora do `verify.sh`.
  Não existe `apps/admin/e2e`: os specs do admin ficam aqui (`u4-admin-width`, `u8-admin-feedback`,
  `zz-admin-default-filter`).
- **Profundidade (2026-12-13)**: profunda em `u1-walking-skeleton/keyboard.spec.ts`; os demais specs foram lidos por
  busca das asserções de texto.

### load-scenarios (2026-12-13)
- O cenário `charts` (`scripts/load/charts.mjs`) mede a lista do scanner por `SCANNER_LIST_ROUTE =
  '/api/v1/scanner/tokens?limit=100'` (20 pessoas, uma leitura a cada 15 s, p95 de no máximo 1 s) ao lado da
  tendência; o teste `load-test-charts.test.mjs` confere a cadência sem servidor. Nenhum cenário mede uma lista com
  busca.
- **Profundidade (2026-12-13)**: superficial (a parte do scanner de `charts.mjs`).

## Atualização de 2026-12-16 (intent `261216-web-canvas-fidelity`)

Releitura do `apps/web` no commit `6d0ecfc`, com foco no visual. Releram-se a fundo `web-app` (configuração,
middleware e layout raiz), `web-styles`, `web-ui-kit`, `web-shell` e a entrada nova `web-captures`; `web-dashboard`,
`web-bots` e `web-real` só nas peças que compõem o visual (a tela do painel, o `BotsShell`, o `RealArea` e o
`real-classes.ts`); `web-scanner`, `web-pnl-route`, `web-text-catalogs` e `e2e-tests` foram só percorridos. Cada entrada
abaixo completa a entrada de mesmo nome acima, ou é nova. O `apps/admin` foi lido só para descrever a paridade.

### web-app (2026-12-16)
- 20 rotas de página, 244 arquivos de produção (34.046 linhas) e 150 de teste em `src/`; lista fechada de 17
  dependências de produção; `next.config.ts` com `standalone`, `poweredByHeader: false` e `reactStrictMode`;
  `middleware.ts` com a CSP (`style-src 'self' 'nonce-…'`, `font-src 'self'`) e `no-store` nas rotas privadas;
  `layout.tsx` com as duas fontes locais, o `ThemeScript` com nonce como primeiro filho do `<head>`, o link "Pular para o
  conteúdo", os provedores (nonce, API, sessão, canal ao vivo) e o `DesktopOnlyNotice` (abaixo de 1280 px).
- **Relevância para o intent `261216-web-canvas-fidelity`**: a CSP e o ESLint impedem estilo inline; o layout é o lugar
  de um peso novo de fonte.
- **Profundidade (2026-12-16)**: profunda na configuração, no middleware e no layout raiz; superficial nas telas.

### web-styles (2026-12-16)
- `globals.css` (98 linhas): ordem das camadas, Tailwind, `theme.css` e a camada `base` em `@apply` com regras para
  `html`, `body`, `:focus-visible`, `h1` (24/700, −0,02em), `h2` (18/600), `h3` (16/600), `p`/`dl`/`ul`/`ol`/`table`
  (`my-4`), `ul`/`ol` (`pl-10` e marcadores), `dd` (`ml-10`), `strong`/`b`/`th` (700), `a` (`text-primary`, sublinhado),
  `select`/`textarea` sem classe, `fieldset` (borda) e `fieldset label` (`ml-2`). O admin só tem `html`, `body`, `h1` e
  `:focus-visible`.
- `theme.css` (268 linhas): duas paletas com as mesmas variáveis (inclusive `--link` e os seis papéis do canvas), raios
  6/12/20/24 px, fontes, texto-base de 15 px com altura 1,5, `tracking-title`, animações de 150 a 200 ms e movimento
  reduzido; sem sombras. Igual ao do admin menos 5 linhas.
- `fonts/`: seis WOFF2 (101.108 bytes) e o `OFL.txt`; sem Plus Jakarta Sans 500.
- **Testes**: `app/theme.test.ts`, `app/styles-guard.test.ts`, `app/font-guard.test.ts`, `app/layout.test.tsx`,
  `app/durations.test.ts`.
- **Relevância para o intent `261216-web-canvas-fidelity`**: as regras de base que saem, as sombras, a cor de link e o
  peso 500 entram aqui; cada mudança alcança os testes de paridade com o admin.
- **Profundidade (2026-12-16)**: profunda.

### web-ui-kit (2026-12-16)
- `button` (pílula; `default` 44 px, `sm` 40, `lg` 52; 600 em todas as variantes; `link` em `text-primary`; sem
  `no-underline`), `card` (raio 20, `p-5 md:p-6`, `gap-4`, `shadow-none`; `CardTitle` 18/600), `badge` (seis variantes,
  12/600, raio 6), `input` (`fieldClasses`: 44 px, raio 12, `text-sm`), `label` (14/500), `table` (cabeçalho 12/600,
  linhas com `border-divider`), `alert` (raio 20, faixa lateral de 4 px; variantes `default`, `destructive`, `warning`,
  `real`), `dialog` e `alert-dialog` (raio 20, `shadow-lg`, sobreposição `--overlay`), `sheet` (232 px, `shadow-lg`),
  `native-controls`, `nav-item` (44 px, raio 12, ícone de 20 px, ativo em `--accent` no web), `page-heading` (24/700,
  −0,02em, selo dentro do h1), `separator`, `skeleton`.
- **Paridade**: cada arquivo do kit do admin é igual byte a byte ao do web (`apps/admin/src/lib/theme/parity.test.ts`);
  hoje os 15 arquivos de fonte do kit são iguais nos dois apps, e arquivo só do web é aceito.
- **Relevância para o intent `261216-web-canvas-fidelity`**: os pesos, tamanhos, espaçamentos e sombras do canvas
  mudam aqui ou numa variante só do app.
- **Profundidade (2026-12-16)**: profunda nas fontes do kit; os testes pelas asserções de classe.

### web-shell (2026-12-16)
- `AppShell`: barra lateral fixa de 232 px (`w-58`) a partir de 1280 px com a marca "MemeTrade" e o `PrimaryNav`;
  `TopBar` com o h1 da tela (`PageHeading`) e o selo do modo dentro dele, "Tema escuro", "Enviar feedback", a carteira
  (chip mono) e "Sair", fixo a partir de 1280 px com `min-h-16`; faixa de assinatura do REAL, região de avisos, aviso do
  canal; `main#conteudo` com `max-w-[75rem]` e `px-4 py-6 md:px-8 md:py-8`; `SessionSiteFooter` com os links legais
  em `text-primary` (sublinhados pela regra base), a versão aceita e a marca.
- `PrimaryNav`: Painel, Scanner, Bots PAPER, P&L PAPER, Carteira do bot (com o selo REAL, só com o REAL ligado) e
  Conta, com ícones do `lucide-react`.
- **Relevância para o intent `261216-web-canvas-fidelity`**: a altura do topo, a largura e o respiro do conteúdo e a
  cor dos links do rodapé mudam aqui.
- **Profundidade (2026-12-16)**: profunda nos componentes; superficial nos testes.

### web-dashboard (2026-12-16)
- `DashboardScreen` monta, numa grade de `gap-6`: `DashboardHeader` (hora da última atualização), `DataNoticesBanner`,
  `DashboardModeCards`, a linha com `PnlChartCard` e `ScannerTokensCard` (2:1 a partir de 1280 px) e `BotsCard`. O
  `BotsCard` é uma lista de `BotRow` com links de texto ("Abrir scanner", "Criar bot PAPER", "Continuar rascunho", todos
  os bots), não a tabela nem o botão "Novo bot" da prancheta Main.
- **Profundidade (2026-12-16)**: profunda na tela e no `layout.ts`; superficial nos cartões.

### web-bots (2026-12-16)
- `BotsShell` passa o título, o `testId` e o selo do modo ao `AppShell` (`main` com `grid content-start gap-4`).
  `BotList` usa `buttonVariants()` em `<Link>` para "Criar bot" e "Abrir".
- **Profundidade (2026-12-16)**: profunda no `BotsShell`; superficial nas telas.

### web-real (2026-12-16)
- `RealArea` monta o `AppShell` com o selo REAL dentro do h1 e `realMainClasses`; `real-classes.ts` tem largura própria
  (1180 e 880 px), cartões próprios (`realPanelClasses`, raio 20, `p-5 md:p-7`), caixas internas com raio 14, opções em
  cartão com raio 16 e o segmentado em pílula. `OverviewScreen` usa `<Link className={buttonVariants(...)}>` em
  "Depósito e saque", "Ordens" e "Modo".
- **Profundidade (2026-12-16)**: profunda no `RealArea` e no `real-classes.ts`; superficial nas telas.

### web-captures
- **Local**: `apps/web/e2e-captures/` (`captures.spec.ts`, `playwright.config.ts`, `auth-cookies.ts`,
  `run-captures.sh`, `README.md`)
- **Responsabilidade**: capturas de tela inteira de cada tela do web (W01 a W20, com o menu, o detalhe do token e os
  estados do scanner) e do admin, em 1280x900 e 360x800, no Chromium, no Firefox e no WebKit, nos dois temas; confere
  a tela pronta pelo `data-testid`, a ausência de rolagem lateral em 360 px e o contorno de foco; as telas do REAL saem
  com respostas simuladas por `page.route`. Roda fora do `verify.sh`, à mão ou pelo workflow manual `captures`, que
  sobe o ambiente com uma cópia do `verify.sh`.
- **Dependências**: o ambiente do `verify.sh`, as carteiras descartáveis do smoke, os specs de ponta a ponta (que
  deixam a conta com bots e ordens).
- **Relevância para o intent `261216-web-canvas-fidelity`**: é a prova da comparação lado a lado de cada parte; não tem
  filtro por tela (os casos são agrupados por parte do intent antigo), e o filtro por parte é código novo.
- **Profundidade (2026-12-16)**: profunda na configuração, no script e na estrutura dos casos; superficial no corpo
  das capturas.

## Atualização de 2026-12-20 (intent `261221-textos-legais`)

A varredura focada do intent `261221-textos-legais` (profundidade Minimal) releu a fundo o catálogo dos textos legais,
a ativação das versões, o aceite e o reaceite, o catálogo de retenção, a anonimização e os pedidos de titular, as
colunas de dado pessoal das migrações e as páginas legais e de novo aceite do `apps/web`. As entradas abaixo trazem uma
linha "2026-12-20" (`identity`, `privacy`, `db-migrations`, `api-resources`, `project-docs`) ou são novas
(`web-legal`, `web-reacceptance`). O `apps/admin` foi só percorrido; o restante não foi relido. O inventário de dados
pessoais que os textos precisam descrever está em
[business-overview.md](business-overview.md#contexto-do-intent-261221-textos-legais-2026-12-20) e não se repete aqui.

### identity (2026-12-20)
- **2026-12-20**: 188 arquivos. Documentos legais em `domain/legal/` (`LegalActivation`, `LegalVersion`,
  `LegalTextParser`, `DeploymentFields`, `LegalSettings`, `ActiveLegalDocuments`) e `infra/LegalCatalogReader`; aceite
  em `domain/terms/` (`TermsAcceptanceService`, `TermsAcceptanceSource` com `INVITE` e `REACCEPTANCE`, `TermsStatus`,
  `CurrentTerms`); trava de novo aceite em `web/TermsReacceptanceFilter` com os prefixos de `ReacceptanceProperties` e
  a exceção do REAL em `domain/realterms/RealTermsRoutes`; rotas públicas em `web/LegalDocumentsController`; cookie de
  renovação `mt_refresh` em `web/RefreshCookie` (o do admin é `mt_admin_refresh`).
- **Relevância para o intent `261221-textos-legais`**: é o dono da ativação de uma versão nova (pasta `terms/v4/`) e
  da trava de novo aceite que ela liga.
- **Profundidade (2026-12-20)**: profunda em `domain/legal/`, `domain/terms/`, `domain/realterms/` e nas classes de
  catálogo, propriedades, controladores e filtro citados; superficial no login, sessões, convites e expurgos.

### privacy (2026-12-20)
- **2026-12-20**: 72 arquivos. `RetentionCatalog` com 22 linhas (13 do PAPER e da base, 9 do REAL), cada uma com quem
  aplica o prazo (`GUARD` ou `PURGE`); `PendingRetention` vazia; anonimização (`AnonymizationService`, confirmação
  exata `ANONIMIZAR`, portas `TenantErasure` dos módulos); pedidos de titular (`DataRequestService`, tipos `ACCESS`,
  `CORRECTION`, `DELETION`, `OTHER`, origem `ACCOUNT` ou `EMAIL`, prazo de 15 dias, 10 pedidos por hora,
  verificação por assinatura válida 24 horas em `IdentityVerificationService`, alerta de atraso a cada 15 minutos,
  expurgo dos pedidos 12 meses após concluídos).
- **Relevância para o intent `261221-textos-legais`**: a tabela de retenção do texto é conferida contra este catálogo
  (`RetentionConformanceTest`); prazos e ações de fim descritos no texto têm de bater com ele.
- **Profundidade (2026-12-20)**: profunda em `domain/`; superficial em `infra/` e `web/`.

### db-migrations (2026-12-20)
- **2026-12-20**: 37 changesets (`0001-identity` a `0037-u2-last-order-index`). Dado pessoal guardado: `wallet`
  (endereço público e provedor; nulos depois da anonimização, `0015`), `terms_acceptance` (versão e instante, sem
  `UPDATE` nem `DELETE`, `0007`), `login_challenge` (carteira, domínio, mensagem), `user_session` (só o digest da
  renovação, sem IP nem agente do navegador), `audit_event` (ator mascarado e `wallet_hmac`), `feedback_entry` (texto
  livre), `data_subject_request` (texto, contato por e-mail, resposta), `bot_wallet_account` (endereço da carteira do
  bot e da carteira principal). Nenhuma tabela guarda nome, e-mail de conta, IP ou documento.
- **Profundidade (2026-12-20)**: profunda em `0001`, `0004`, `0007`, `0014` e `0015`; superficial nas demais.

### api-resources (2026-12-20)
- **2026-12-20**: `terms/` tem três versões: `v1` (legacy, só PAPER, "Versão provisória, pendente de revisão
  jurídica", só termos e aviso de risco), `v2` (rascunho nunca publicado, sem revisão registrada) e `v3`
  (`current=true`, vigente desde 2026-11-20, revisão registrada como "Assessoria jurídica do projeto"; termos com 15
  seções, aviso de risco com 5, política com 10, resumo dos termos com 7 tópicos e da política com 6 e `retention.tsv` de 22 linhas).
  Configuração em `application.yml`: `memetrade.terms.location`, `memetrade.terms.reacceptance.allowed-prefixes`,
  `memetrade.legal.*` (campos de implantação por variável de ambiente) e `memetrade.privacy.*`.
- **Profundidade (2026-12-20)**: profunda em `terms/`; superficial em `application.yml`.

### web-legal
- **Local**: `apps/web/src/features/legal/`, `apps/web/src/app/termos/`, `apps/web/src/app/privacidade/`
- **Responsabilidade**: páginas públicas `/termos` e `/privacidade`, montadas no servidor a partir de
  `GET /api/v1/legal/*` (`legal-api.ts`, cache de 300 s, limite de 10 s), com `?versao=` para o histórico;
  `LegalDocument` mostra versão e data, faixa de versão não publicada, faixa fixa do PAPER, resumo, índice, seções, aviso
  de risco (só nos termos), tabela de retenção, campos de implantação ("a definir" quando vazios), botão "Fazer um
  pedido" e histórico de versões. Nenhum texto legal vive no app: só os rótulos de `messages.ts`.
- **Relevância para o intent `261221-textos-legais`**: mostra o texto novo sem mudança de código; a faixa fixa
  `paperNotice` e a marca `MemeTrade Analytics` ficam no app.
- **Profundidade**: profunda.

### web-reacceptance
- **Local**: `apps/web/src/features/reacceptance/`, `apps/web/src/features/auth/acceptance-store.ts`
- **Responsabilidade**: tela `/novo-aceite` com os dois resumos e os links para os textos completos; as duas caixas
  ("Li e aceito os termos de uso e a política de privacidade" e "Li e entendi o aviso de risco") compartilhadas com a
  entrada por convite; painel "Situação dos termos" da Conta; marcas do convite guardadas no `sessionStorage`
  (`memetrade.invite.acceptance`, só a versão e as duas marcas).
- **Relevância para o intent `261221-textos-legais`**: é o caminho que cada convidado percorre quando a v4 passa a
  valer.
- **Profundidade**: profunda nas mensagens, nas caixas e no armazenamento; superficial no corpo da tela.

### project-docs (2026-12-20)
- **2026-12-20**: 6 ADRs em `docs/adr/` (CORS com credenciais no login, papéis de banco, recusas sem agregação, duas
  fontes simuladas, indicador de risco em validação, TxSigner com processo próprio); `docs/privacy/` tem só
  `u2-retencao-e-auditoria.md` (auditoria com carteira mascarada e HMAC, expurgos, checklist e troca da chave HMAC);
  o checklist de abertura do beta dos textos legais está em `docs/api/u1-legal-documents.md`.
- **Profundidade (2026-12-20)**: profunda em `docs/privacy/` e nas seções de contexto e decisão dos ADRs.

## Atualização de 2026-12-21 (intent `261221-site-comercial`)

Varredura focada no que o site comercial toca ou reaproveita. Os componentes já existentes ganham uma linha
"2026-12-21"; `infra-terraform-services`, `infra-terraform-delivery` e `site-comercial-canvas` são entradas novas. O
handoff completo está em
`aidlc/spaces/default/intents/261221-site-comercial/inception/reverse-engineering/developer-scan.md`.

### identity (2026-12-21)
- **2026-12-21**: dono do CORS (`CorsConfig`, `GuestCorsPolicy`, `AdminCorsPolicy`), da autenticação e das isenções
  públicas (`AuthenticationFilter`), da regra das rotas administrativas (`AdminRouteFilter`, `AdminAuthorization`, a
  única classe de produção que cita `Role.ADMIN`), da trava de novo aceite, da chave de idempotência
  (`IdempotencyKeyFilter`, `IdempotencyGuard`), do IP do cliente (`ClientIpResolver`) e dos limitadores por IP
  (`domain/ratelimit/`). Dono dos convites: `domain/invite/` e `AdminInviteController`. Um pedido de convite e um
  beacon de visita públicos passariam por todos esses filtros.
- **Profundidade (2026-12-21)**: profunda em `web/`, `domain/invite/` e `domain/ratelimit/`; superficial no resto.

### privacy (2026-12-21)
- **2026-12-21**: o `RetentionCatalog` tem 22 regras (`ACCOUNT` … comandos do REAL), cada uma com `Enforcer`
  `GUARD`, `PURGE` (por id de expurgo) ou `PLANNED`; `RetentionConformance` confere o catálogo contra as declarações
  `RetentionEnforcerDeclaration` dos expurgos, a lista `PendingRetention` e o `retention.tsv` de toda versão não legacy
  dos textos legais. Os pedidos de titular têm origem `ACCOUNT` ou `EMAIL` (o e-mail fica em `contact`, até 254
  caracteres). Um expurgo de 90 dias dos pedidos de convite entraria aqui como regra nova.
- **Profundidade (2026-12-21)**: profunda em `domain/`; superficial em `infra/` e `web/`.

### administration (2026-12-21)
- **2026-12-21**: kill switch, estado do sistema, metas do beta, filtro padrão e administração do REAL; a lista de
  tenants ativos (`GET /api/v1/admin/tenants`) vem do `AdminSystemController`. Nenhum convite mora aqui.
- **Profundidade (2026-12-21)**: superficial (só a lista de pacotes e controladores).

### db-migrations (2026-12-21)
- **2026-12-21**: `db.changelog-master.yaml` inclui `0001` a `0037`; a próxima migração é `0038`. Cada arquivo tem
  changesets `memetrade:<NNNN>-<nome>` com rollback e só expande o esquema; `Migration0037IT` conta 1 changeset no
  arquivo dele.
- **Profundidade (2026-12-21)**: profunda no layout e na `0014` (pedidos de titular); as demais só pelo nome.

### api-resources (2026-12-21)
- **2026-12-21**: `application.yml` fixa `guest-app-origin` (`GUEST_APP_ORIGIN`), `admin.app-origin`
  (`ADMIN_APP_ORIGIN`), os limites por IP (login 10, consulta de convite 10, documentos legais 60 por minuto), as redes
  internas dos documentos legais, `trusted-proxies` e a lista `terms.reacceptance.allowed-prefixes`.
  `tenancy/route-registry.yml` lista toda rota com escopo `CLIENT`, `SESSION`, `GLOBAL` ou `ADMIN`. `terms/v4/` é a
  versão marcada (`current=true`, vigente a partir de 2027-01-01).
- **Profundidade (2026-12-21)**: profunda nos três itens acima.

### web-app (2026-12-21)
- **2026-12-21**: `middleware.ts` monta a CSP com nonce por requisição (`style-src 'self' 'nonce-…'`,
  `connect-src 'self' <API_ORIGIN>`, sem `'unsafe-inline'`) e põe `no-store` nas páginas privadas; `next.config.ts`
  usa `output: 'standalone'` e não declara cabeçalhos; o layout é `force-dynamic`, carrega as fontes por
  `next/font/local` e põe o `ThemeScript` com o nonce como primeiro filho do `<head>`.
- **Profundidade (2026-12-21)**: profunda no middleware, no `next.config.ts`, no layout e em `src/lib/theme/`.

### web-styles (2026-12-21)
- **2026-12-21**: `theme.css` tem a paleta clara em `:root` e a escura em `:root.dark` com as mesmas variáveis (as
  cores do canvas do site comercial são as mesmas: fundo `#f6f7f9`/`#0a0b0d`, primária `#3b5bfd`/`#6f86ff`, borda dos
  botões `#d5d9e2`/`#33363d`), a escala tipográfica, os raios e as larguras do canvas; `globals.css` tem só a base
  mínima. O texto do script do tema é fixo e travado por `theme-script-guard.test.ts`.
- **Profundidade (2026-12-21)**: profunda.

### admin-app (2026-12-21)
- **2026-12-21**: `middleware.ts` com nonce, `style-src 'self' 'unsafe-inline'`, `Permissions-Policy` e `no-store`;
  `features/invites/` (lista, emissão, revogação); `app/convites/page.tsx` lê `GUEST_APP_ORIGIN` no servidor para
  montar o link do convite; `app/pedidos/` são os pedidos de titular; `lib/api/` com o cliente que manda
  `Idempotency-Key` e os tipos gerados de `openapi-admin.yaml`; `lib/theme/parity.test.ts` exige cópia byte a byte do
  runtime do tema, de `lib/utils.ts`, da varredura de termos proibidos e do kit, com a lista fechada dos arquivos só do
  web.
- **Profundidade (2026-12-21)**: profunda nas pastas citadas; superficial no resto.

### admin-shell (2026-12-21)
- **2026-12-21**: `ADMIN_NAV_ITEMS` tem 8 itens (`/`, `/convites`, `/kill-switch`, `/real`, `/feedback`, `/pedidos`,
  `/filtro-padrao`, `/metas`), cada um com `href`, rótulo do catálogo, `testId` `admin-nav-*` e ícone do `lucide-react`; a tela
  nova entra aqui e nos testes de rotas e títulos (`app/routes.test.tsx`, `app/route-titles.test.tsx`).
- **Profundidade (2026-12-21)**: profunda em `AdminNav.tsx`.

### infra-terraform-services
- **Responsabilidade**: ALB público (HTTP → HTTPS, TLS 1.2+, certificado de `certificate_arn`, regras por host `api`,
  `web` e `admin`, host desconhecido 404, logs de acesso num bucket de 90 dias, sem WAF), serviços ECS da API, do
  worker, do web e do admin, IAM, segredos, logs e o agente de métricas.
- **Caminho**: `infra/terraform/modules/services/`.
- **Dependências**: módulos `network`, `data`, `kms`, `observability`; variáveis `api_domain`, `web_domain`,
  `admin_domain`, `certificate_arn` da raiz.
- **Profundidade (2026-12-21)**: profunda em `alb.tf` e `web-admin.tf`; superficial no resto.

### infra-terraform-delivery
- **Responsabilidade**: repositórios ECR das imagens (tag = SHA, imutável, varredura no push), provedor OIDC do
  GitHub e um papel de implantação por ambiente, que não assina, não lê segredo e não implanta o TxSigner. Não tem
  CloudFront, bucket de site nem certificado.
- **Caminho**: `infra/terraform/modules/delivery/main.tf`.
- **Profundidade (2026-12-21)**: profunda nos recursos e no cabeçalho de segurança.

### site-comercial-canvas
- **Responsabilidade**: referência visual do site comercial (Claude Design, 2026-12-21): `Main.dc.html` (tema claro,
  1440 × 5900, botão de tema e perguntas frequentes interativos), `SiteEscuro.dc.html` (importa o `Main` com
  `dark: true`), `canvas.json` (índice das duas pranchetas) e `README.md` (regras de uso: referência de visual, não
  código; dados fictícios; destino do formulário e links em aberto).
- **Caminho**: `docs/design/site-comercial/`.
- **Profundidade (2026-12-21)**: profunda (estrutura, formulário, cores e fontes; o texto longo não foi copiado).

### project-docs (2026-12-21)
- **2026-12-21**: `docs/privacy/u2-retencao-e-auditoria.md` diz como mudar o catálogo de retenção: a linha do
  `RetentionCatalog`, a propriedade do expurgo e o `retention.tsv` de cada versão não legacy mudam juntos.
- **Profundidade (2026-12-21)**: profunda em `docs/privacy/`.

## Atualização de 2026-12-29 (intent `261229-cadastro-usuario`)

### identity (2026-12-29)
- **2026-12-29**: a conta nasce em `domain/login/InviteAccountCreation`, numa transação depois da assinatura. O convite
  não guarda e-mail, a conta não guarda cadastro e `IdentityAdministration` não tem operação de listar, ler ou bloquear
  uma conta. O estado `DISABLED` é respeitado no login e na sessão, mas nada o grava. `TermsReacceptanceFilter` com
  `RealTermsRoutes` é o modelo para uma trava de cadastro pendente. Os semeadores `SmokeAccountSeeder` e
  `SmokeInviteSeeder` criam conta e convites sem cadastro.
- **Profundidade (2026-12-29)**: profunda em `domain/{login,invite,account,person,session}/`, no aceite, na ativação dos
  textos, nos controladores e filtros da entrada e nos repositórios de conta e convite; superficial no resto.

### waitlist
- **Local**: `apps/api/src/main/java/com/memetrade/waitlist/`
- **Responsabilidade**: pedido de convite do site (e-mail normalizado e único, limite por IP, expurgo em 90 dias), lista,
  exclusão e emissão do convite pelo administrador, e o total de pedidos por dia. Na emissão, o pedido é apagado antes
  de o convite existir, e o e-mail não passa para ele.
- **Dependências**: `identity.api`, `audit.api`, `shared`. Tabelas `waitlist_request` e `waitlist_daily_total` (`0038`).
- **Relevância para o intent `261229-cadastro-usuario`**: é a única origem do e-mail para o qual o convite foi emitido.
- **Profundidade (2026-12-29)**: profunda no domínio, na porta e no repositório; superficial em `web/`.

### sitevisits
- **Local**: `apps/api/src/main/java/com/memetrade/sitevisits/`
- **Responsabilidade**: contagem de visitas do site por dia UTC (`site_visit_day`, `0039`), sem nenhum dado do visitante.
- **Profundidade (2026-12-29)**: superficial.

### privacy (2026-12-29)
- **2026-12-29**: o `RetentionCatalog` tem 23 regras; a 23.ª é o pedido de convite, que vale desde a v5. O resumo de
  acesso é um JSON gravado no pedido do titular por 12 meses, e a exclusão limpa carteira, sessões, feedback, nomes de
  bots e os dados do REAL, com uma resposta de texto fixo. Nada disso conhece um cadastro.
- **Profundidade (2026-12-29)**: profunda no catálogo, na anonimização e na montagem do resumo; superficial em `web/`.

### audit (2026-12-29)
- **2026-12-29**: `WalletHasher` calcula o HMAC da carteira com chave por variável de ambiente, conferida na subida.
  `AuditEventValidator` recusa segredos, tokens, assinaturas e carteiras inteiras, mas não CPF, e-mail nem nome.
  `AuditActions` não tem ação de cadastro concluído, bloqueio ou desbloqueio.
- **Profundidade (2026-12-29)**: profunda nas três classes citadas; superficial no resto.

### shared (2026-12-29)
- **2026-12-29**: a máscara de log cobre só sequências Base58. `ErrorCode` não tem código para cadastro pendente, CPF,
  idade, e-mail divergente ou conta bloqueada. `FilterOrder` tem posição livre depois da trava do novo aceite.
- **Profundidade (2026-12-29)**: profunda em `error/`, `logging/` e `FilterOrder`; superficial no resto.

### db-migrations (2026-12-29)
- **2026-12-29**: 39 arquivos, até `0039-site-visits.sql`; a próxima migração é a `0040`. A `0038` cria as tabelas da
  lista de espera e a `0039`, a das visitas.
- **Profundidade (2026-12-29)**: profunda em `0001`, `0007`, `0013`, `0015` e `0038`; superficial nas demais.

### api-resources (2026-12-29)
- **2026-12-29**: a versão vigente dos textos é a `terms/v5/`, desde 2026-12-22 (a v4 nunca vigorou), e o REAL a exige em
  `memetrade.real.required-terms-version`. No `route-registry.yml`, só a emissão de convite e a da lista de espera
  recebem o tenant do cliente. O `application.yml` não tem nenhuma chave de cifra.
- **Profundidade (2026-12-29)**: profunda em `application.yml`, `terms/v5/` e nas rotas de entrada e do admin.

### api-tests (2026-12-29)
- **2026-12-29**: 106 arquivos usam `AuthFlow`, `TestAccounts` ou `TestInvites`, que criam conta e convite sem cadastro
  nem e-mail. `SensitiveValueScanner` procura carteiras, códigos de convite e textos de pedidos nos logs, não CPF.
- **Profundidade (2026-12-29)**: profunda no suporte citado; superficial nos testes de lista fechada (nomes dos casos).

### web-app (2026-12-29)
- **2026-12-29**: `features/auth/InviteScreen.tsx` mostra os textos e as duas marcas, conecta a carteira e entra. As
  marcas ficam no `sessionStorage`; a sessão, só na memória. `features/account/AccountScreen.tsx` já tem um título "Seus
  dados", com carteira, data e termos. `middleware.ts` lista as páginas privadas que saem com `no-store`.
- **Profundidade (2026-12-29)**: profunda em `features/auth/`, na conta, no middleware e em `lib/api/client.ts`.

### web-reacceptance (2026-12-29)
- **2026-12-29**: `ReacceptanceRedirect` trata o 403 do novo aceite num lugar só e leva a `/novo-aceite?voltar=`, com o
  caminho de volta conferido por `return-path.ts`. É o modelo para a tela de completar o cadastro.
- **Profundidade (2026-12-29)**: profunda.

### web-ui-kit (2026-12-29)
- **2026-12-29**: `CanvasField`, `CanvasInput` e `StepPills` cobrem rótulo, ajuda, erro e passos. Não há campo de data,
  lista de países nem campo com máscara.
- **Profundidade (2026-12-29)**: profunda nos campos; superficial no resto.

### admin-app (2026-12-29)
- **2026-12-29**: `IssueInviteDialog` pede só tenant e validade; `InvitesPage` não mostra e-mail nem quem usou o convite;
  `InviteFromWaitlistDialog` mostra o e-mail do pedido, mas não o envia no corpo. `AccessSummaryView` e
  `AnonymizeAccountDialog` listam dados e textos que um cadastro muda. Não existe tela de usuários.
- **Profundidade (2026-12-29)**: profunda em `invites`, `waitlist` e nos dois componentes de pedidos citados.

### admin-shell (2026-12-29)
- **2026-12-29**: `ADMIN_NAV_ITEMS` tem 9 itens, com `/lista-de-espera` depois de `/convites`.
- **Profundidade (2026-12-29)**: profunda em `AdminNav.tsx`.

### e2e-tests (2026-12-29)
- **2026-12-29**: `u3-identity-access` e `anonymization` criam conta por convite; `reacceptance` insere uma conta por SQL;
  os demais entram com a conta semeada do smoke. Nenhum passa por cadastro.
- **Profundidade (2026-12-29)**: profunda nesses três; superficial nos demais.

### project-docs (2026-12-29)
- **2026-12-29**: `docs/privacy/` descreve a retenção e a auditoria; o canvas da reestilização v2 tem o convite, a conta,
  o novo aceite, os convites do admin e os usuários do REAL, mas nenhuma prancheta para o formulário de cadastro, para
  completar o cadastro ou para a lista de usuários.
- **Profundidade (2026-12-29)**: profunda em `docs/privacy/` e nessas pranchetas.

### infra-terraform-services (2026-12-29)
- **2026-12-29**: `secrets.tf` declara 11 segredos sem valor, entregues por contêiner como variável de ambiente;
  `services_secrets.tftest.hcl` compara o conjunto exato de cada um. O RDS (`modules/data`) é cifrado em repouso e guarda
  7 dias de backup. O KMS (`modules/kms`) serve só ao TxSigner.
- **Profundidade (2026-12-29)**: profunda em `secrets.tf`, `iam.tf`, `modules/kms/` e `modules/data/`; superficial em
  `api-worker.tf`.
