# Documentação de APIs — eureka-trader-ai

Inventário dono das rotas REST e dos contratos internos. Componentes em
[component-inventory.md](component-inventory.md); tabelas em [architecture.md](architecture.md#inventário-de-dados).

## Convenções comuns

- **Base**: `/api/v1/`; o processo `api` escuta em 8080 e o actuator em 8081 (`health`, `prometheus`, `info`).
- **Contratos**: OpenAPI 3.1 gerado pelo springdoc e versionado em `apps/api/openapi/openapi-guest.yaml` (grupo
  `guest`: `/api/v1/**` menos `/api/v1/admin/**`) e `openapi-admin.yaml` (grupo `admin`: `/api/v1/admin/**` e
  `/api/v1/legal/**`). Os testes `GuestOpenApiContractTest` e `AdminOpenApiContractTest` comparam o gerado com o
  versionado; os frontends geram `schema.d.ts` e conferem com `check:api`.
- **Autenticação**: `Authorization: Bearer <token de acesso>` (HMAC próprio, 15 min); renovação por cookie HttpOnly
  SameSite=Strict (`/auth/refresh`); administrador por login e cookie próprios (`/api/v1/admin/auth/*`). O papel
  `ADMIN` só passa pela regra de rotas administrativas (`AdminRouteFilter`); um token de convidado em rota
  administrativa é `403 FORBIDDEN_ROLE` com um `REQUEST_FORBIDDEN`.
- **Escopo de dados** (`tenancy/route-registry.yml`): `CLIENT` (dados de uma conta, tenant do token, teste negativo
  obrigatório), `SESSION`, `GLOBAL` (sem dado de cliente) e `ADMIN`.
- **Idempotência**: toda rota que muda estado exige `Idempotency-Key` (UUID), tratada pelo `IdempotencyKeyFilter` e
  pelo `IdempotencyGuard`; mesma chave e corpo devolve a mesma resposta; corpo diferente devolve `409
  IDEMPOTENCY_CONFLICT`.
- **Erros**: RFC 7807 (`ProblemDetail`) com `type` estável por categoria (`https://memetrade.app/problems/<categoria>`),
  `code` legível por máquina e `correlationId`; catálogo em `shared/error/ErrorCode.java` (39 códigos), entre eles
  `REAL_MODE_UNAVAILABLE` (403), `PAUSED_BY_SYSTEM` (409), `DAILY_LOSS_LIMIT_REACHED` (409), `ACTIVE_BOT_LIMIT` (409),
  `VIRTUAL_BALANCE_ABOVE_CAP` (422), `SOURCE_UNAVAILABLE` (503), `TERMS_REACCEPTANCE_REQUIRED` (403), `LOCK_TIMEOUT`
  (503).
- **Corpo**: campos desconhecidos recusados (`fail-on-unknown-properties`); decimais trafegam como texto
  (`DecimalString`), nunca número JSON; valores de mercado como união discriminada por `status` (`KNOWN`/`UNKNOWN`).
- **Modo**: nenhuma rota declara `mode`; `ModeGuardFilter` recusa `mode` diferente de `PAPER` com `403
  REAL_MODE_UNAVAILABLE`.
- **Reaceite dos termos**: sem aceite da versão vigente, o convidado só alcança `/api/v1/legal/`,
  `/api/v1/terms/acceptances`, `/api/v1/account`, `/api/v1/auth/logout`, `/api/v1/auth/refresh` e `/api/v1/privacy/`;
  o resto devolve `403 TERMS_REACCEPTANCE_REQUIRED`.
- **Limites de taxa**: login 10/min por IP, consulta de convite 10/min, scanner 60/min por pessoa e rota, "verificar
  agora" 6/min, documentos legais 60/min, feedback 10/h, pedidos de titular 10/h; até 5 canais ao vivo por pessoa.

## Rotas do convidado (`openapi-guest.yaml`, 32 operações)

| Método | Caminho | Escopo | Módulo | Finalidade |
|---|---|---|---|---|
| POST | `/api/v1/auth/challenge` | GLOBAL | identity | Desafio de login (nonce, 5 min); idempotente até expirar |
| POST | `/api/v1/auth/verify` | GLOBAL | identity | Confere a assinatura, cria conta por convite, abre sessão |
| POST | `/api/v1/auth/refresh` | SESSION | identity | Renova o token pelo cookie, com rotação |
| POST | `/api/v1/auth/logout` | SESSION | identity | Encerra a sessão |
| GET | `/api/v1/invites/{code}` | GLOBAL | identity | Estado do convite e textos vigentes |
| GET | `/api/v1/account` | CLIENT | identity | Conta: carteira mascarada, sessão, termos aceitos, REAL `UNAVAILABLE` |
| POST | `/api/v1/terms/acceptances` | CLIENT | identity | Aceite da versão vigente (reaceite) |
| GET | `/api/v1/legal/current` | GLOBAL | identity | Documentos legais vigentes, sem login |
| GET | `/api/v1/legal/versions` | GLOBAL | identity | Histórico de versões |
| GET | `/api/v1/legal/versions/{version}` | GLOBAL | identity | Uma versão |
| GET | `/api/v1/scanner/tokens` | GLOBAL | scanner | Lista com filtros, ordem e cursor |
| GET | `/api/v1/tokens/{chain}/{mint}/assessment` | GLOBAL | scanner | Avaliação de risco de um token com fatores |
| GET | `/api/v1/strategy-templates` | GLOBAL | bots | Modelos de estratégia v1 |
| GET | `/api/v1/bots` | CLIENT | bots | Bots da pessoa |
| POST | `/api/v1/bots` | CLIENT | bots | Cria rascunho |
| GET | `/api/v1/bots/{botId}` | CLIENT | bots | Bot com rascunho e limites |
| PUT | `/api/v1/bots/{botId}/draft` | CLIENT | bots | Salva um passo do assistente |
| POST | `/api/v1/bots/{botId}/commands/{command}` | CLIENT | bots | `start`, `pause`, `resume`, `stop` (start financia a conta PAPER; stop fecha as posições) |
| POST | `/api/v1/bots/{botId}/limits` | CLIENT | bots | Nova versão de limites |
| GET | `/api/v1/bots/{botId}/decisions` | CLIENT | bots | Decisões explicadas, por cursor |
| GET | `/api/v1/bots/{botId}/rejections` | CLIENT | riskcontrol | Ordens recusadas com motivos |
| GET | `/api/v1/bots/{botId}/trades` | CLIENT | ledger | Ordens e preenchimentos do bot |
| GET | `/api/v1/bots/{botId}/day-usage` | CLIENT | ledger | Uso dos limites no dia UTC |
| GET | `/api/v1/ledger` | CLIENT | ledger | Lançamentos da pessoa, por cursor |
| GET | `/api/v1/pnl` | CLIENT | pnl | P&L de um período (realizado, não realizado ou `UNKNOWN`) |
| GET | `/api/v1/reconciliation` | CLIENT | pnl | Última reconciliação |
| POST | `/api/v1/reconciliation/run` | CLIENT | pnl | "Verificar agora" |
| GET | `/api/v1/stream/dashboard` | CLIENT | bots | Canal ao vivo (SSE lido com `fetch` e `Authorization`) |
| POST | `/api/v1/feedback` | CLIENT | feedback | Comentário de uma tela |
| GET | `/api/v1/privacy/requests` | CLIENT | privacy | Pedidos de titular da pessoa |
| POST | `/api/v1/privacy/requests` | CLIENT | privacy | Novo pedido |
| GET | `/api/v1/privacy/requests/{requestId}` | CLIENT | privacy | Um pedido |

### Mudanças e rotas REAL nas áreas analisadas (2026-11-21)

A contagem "32 operações" acima é de 2026-11-13. Nas áreas relidas nesta execução:

- `POST /api/v1/bots` aceita `market` opcional (`PAPER` padrão ou `REAL`); `REAL` sem carteira do bot ATIVA devolve
  `422 VALIDATION_FAILED` no campo `market`. O app web não envia `market`.
- `BotSummary` (lista, comandos, canal ao vivo) traz `mode` sempre `PAPER` e `market` (`PAPER` ou `REAL`).
- `GET /api/v1/pnl` continua só PAPER, com `botId`, `from` e `to` opcionais; um bot sem conta PAPER (por exemplo um bot
  REAL) dá relatório vazio, um bot de outra pessoa dá `404`.
- Rotas REAL dos módulos analisados (tenant e pessoa sempre do token):

| Método | Caminho | Módulo | Finalidade |
|---|---|---|---|
| GET | `/api/v1/real/pnl` | pnl | P&L REAL da pessoa: `realizedLamports`, `unrealizedLamports` (ausente quando desconhecido) e `unrealizedStatus` (`KNOWN`/`UNKNOWN`), `feesLamports`, `positions[]` por mint (`baseUnits`, `costLamports`, `valueLamports`, `unrealizedLamports`, `priceStatus`); inteiros como texto; sem `botId` nem período; `Cache-Control: no-store` |
| GET | `/api/v1/real/orders` | realexecution | Ordens REAL recentes da pessoa |
| GET | `/api/v1/real/orders/{realOrderId}` | realexecution | Uma ordem (estado, origem, bot ou liquidação, entrada, saída, taxa, quem pagou) |
| GET, POST | `/api/v1/real/orders/{realOrderId}/signing-session` | realexecution | Sessão de assinatura do modo Assinada (o navegador só assina) |
| POST | `/api/v1/real/orders/{realOrderId}/reject` | realexecution | A pessoa recusa assinar a ordem |
| PUT | `/api/v1/real/mode` | realexecution | Modo de operação da pessoa (`SIGNED`, `AUTO_EXITS`, `AUTO_FULL`) |
| POST | `/api/v1/real/liquidations` | realexecution | "Vender tudo e sacar": cancela as ordens não enviadas, vende cada posição e saca |
| POST, GET | `/api/v1/real/conditional-orders` | realexits | Cria e lista condicionais (stop, alvo, OCO) por posição da carteira do bot |
| GET | `/api/v1/real/conditional-orders/quote` | realexits | Posição e preço atual em USD (com fonte e horário) para definir stop e alvo |
| POST | `/api/v1/real/conditional-orders/{conditionalOrderId}/signature` | realexits | Assinatura da criação |
| DELETE | `/api/v1/real/conditional-orders/{conditionalOrderId}` | realexits | Cancela a condicional |
| GET | `/api/v1/real/exports/fiscal` | realexits | CSV fiscal do ledger REAL por período |

As rotas REAL da carteira do bot (`/api/v1/real/bot-wallet`, depósitos, saques, liberação) são do módulo `botwallet`,
não relido nesta execução.

## Rotas do administrador (`openapi-admin.yaml`, 24 operações)

| Método | Caminho | Módulo | Finalidade |
|---|---|---|---|
| POST | `/api/v1/admin/auth/challenge`, `/verify`, `/refresh`, `/logout` | identity | Entrada do administrador (carteira da lista) |
| GET, POST | `/api/v1/admin/invites` | identity | Lista e emite convites (única rota que recebe tenant do cliente) |
| POST | `/api/v1/admin/invites/{inviteId}/revoke` | identity | Revoga convite pendente |
| GET, PUT | `/api/v1/admin/kill-switch` | administration | Lê e muda o kill switch (estado e motivo) |
| GET | `/api/v1/admin/system-status` | administration | Contagens e estado das fontes, sem identificadores |
| GET | `/api/v1/admin/tenants` | administration | Tenants ativos |
| GET | `/api/v1/admin/audit-events` | audit | Trilha de auditoria por cursor (gera `AUDIT_QUERIED`) |
| GET | `/api/v1/admin/feedback` | feedback | Comentários sem pessoa nem carteira |
| GET, POST | `/api/v1/admin/privacy/requests` | privacy | Lista e registra pedido recebido por e-mail |
| GET | `/api/v1/admin/privacy/requests/{requestId}` | privacy | Detalhe com resumo de acesso |
| POST | `/api/v1/admin/privacy/requests/{requestId}/transitions` | privacy | Muda o estado do pedido |
| POST | `/api/v1/admin/privacy/requests/{requestId}/verification` e `/verification/confirm` | privacy | Verificação de identidade por assinatura |
| POST | `/api/v1/admin/privacy/requests/{requestId}/reply-sent` | privacy | Registra a resposta enviada |
| POST | `/api/v1/admin/privacy/requests/{requestId}/anonymization` | privacy | Anonimiza a conta (confirmação `ANONIMIZAR`) |
| GET | `/api/v1/legal/current`, `/versions`, `/versions/{version}` | identity | Documentos legais (compartilhados com o convidado) |

Não há rota REST para os pesos do indicador de risco: `RiskWeightAdministration` existe só como interface Java.
Também não há rota de carteira, depósito, saque, saldo on-chain, cotação ou execução REAL.

## Contratos internos (interfaces Java públicas entre módulos)

O projeto trata as interfaces dos pacotes `*.api` como contratos de esquema compartilhado, ao lado do OpenAPI. As
regras ArchUnit impedem um módulo de importar o que não está em `api` de outro (exceção documentada: `bots` usa
`decision.domain` e `decision.infra`).

| Contrato | Interface | Dono → consumidores | Regras relevantes |
|---|---|---|---|
| C10 | `identity.api.AuthContext`, `Principal(tenantId, userId, role)` | identity → todos | Tenant e pessoa só do contexto; no worker `CycleAuthContext` (ThreadLocal) liga o dono do bot |
| Idempotência | `identity.api.IdempotencyGuard`, `IdempotentOperation` (enum fechado de 28 operações), `IdempotencyScope` | identity → bots, ledger, pnl, administration, feedback, privacy | Escopo pré-login por carteira ou autenticado por tenant/pessoa; retenção `DEFAULT` (24 h), `UNTIL_RESULT_EXPIRES` ou `NOT_STORED` |
| C11 | `marketdata.api.MarketDataQuery` | marketdata → bots, decision, riskcontrol, ledger, pnl | `referencePrice`, `liquidity`, `decimals`, `window`, `sourceStatuses`; ausência é `Unknown`; `stale` acima de 5 min; falha técnica vira `Unknown(SOURCE_UNAVAILABLE)` |
| C12 | `riskassessment.api.RiskAssessmentQuery` | riskassessment → scanner, bots/decision | Indicador indisponível é `NO_TRADE`, nunca risco baixo |
| C13 | `pnl.api.PortfolioRiskView.snapshot(botId, chain, mint, utcDay)` | pnl → riskcontrol, bots | Exposição pelo custo, perda do dia pelos fills, patrimônio vazio quando o preço não é confiável, saldo virtual |
| C14 | `riskcontrol.api.OrderGate.evaluate(CandidateOrder, BotLimitsVersionRef)` | riskcontrol → bots | Exige transação aberta; `Approved` é o único caminho para a execução; `Rejected` com motivos em ordem fixa e gatilhos `DAILY_LOSS`/`DRAWDOWN`; falha técnica lança |
| C15 | `ledger.api.PaperExecution` (`fund`, `execute`, `closePositions`) | ledger → bots | `Propagation.MANDATORY`; recusa é `NotFilled` com motivo; `Duplicate`/`Conflict` por chave; nunca constrói, assina ou envia transação |
| — | `ledger.api.LedgerReadModel` | ledger → pnl, bots | Toda leitura filtra tenant, pessoa e PAPER; `lockAccountForMarking` trava a conta |
| C16 | `bots.api.BotAdministration` | bots → administration, privacy | `applySystemPause`, `liftSystemPause`, contagens, resumo do painel, `systemPaused()` |
| C18 | `marketdata.api.SourceStatusMarks`, `ledger.api.LedgerChangeMarks`, `bots.api.BotChangeMarks` | → canal ao vivo | Marcas que só crescem, lidas a cada 2 s |
| C19 | `marketdata.api.MarketSourceAdapter` | implementações → marketdata | `fetch(FetchRequest)` devolve tokens e observações; campo não informado é `Unknown(NOT_PROVIDED)`; só simuladas no beta |
| C21 | `riskcontrol.api.RejectionReason`, `RejectionCounts` | riskcontrol → web, administration | Ordem dos motivos fixa; contagem sem identificadores |
| J1 a J7 | `identity.api.PersonDataPort`, `AccountAnonymizationPort`, `bots.api.BotOwnerDataPort`, `feedback.api.FeedbackOwnerDataPort`, `ledger.api.PaperOrderCountPort`, `audit.api.AuditEventPublisher`, `shared.retention` | → privacy | Resumo de acesso e anonimização sem ler tabelas de outro módulo |
| Auditoria | `audit.api.AuditEventPublisher`, `AuditActions`, `AuditEventCommand` | audit → todos | Grava na saída na transação de quem chama; `AuditEventValidator` recusa chaves `nonce`, `signature`, `token`, `privatekey`, `seedphrase`, `mnemonic` e valores com JWT, Bearer ou sequência Base58 de 80 a 90 caracteres |

#### Contratos REAL nas áreas analisadas (2026-11-21)

| Contrato | Interface | Dono → consumidores | Regras relevantes |
|---|---|---|---|
| M2 | `ledger.api.RealLedger` (`record`, `balance`, `positions`, `flowsSince`, `view`, `tokenBalances`, `streamEntries`) | ledger → botwallet, bots, realexecution, realexits, riskcontrol | Grava na transação de quem chama; `false` quando a chave de idempotência já existe; leituras sempre por tenant e carteira do bot; `positions` por custo médio da carteira (`RealPositions`); nunca PAPER |
| M6 | `realexecution.api.RealExecutionPort` (`recordDecision`, `hasOrderInProgress`, `liquidationActive`, `cancelUnsent`, `ordersInTransit`, `unsentOrders`, `knownTransactions`, `recentOrders`, `settledOrders`, `changeMark`, `changedSince`) | realexecution → bots, pnl, botwallet, realexits, riskcontrol | `recordDecision` exige a transação do ciclo (`MANDATORY`) e é idempotente por `decisionId`; `settledOrders` devolve as ordens `CONFIRMED` ou `FAILED` com assinatura, inclusive as da liquidação |
| M6 (visão) | `RealOrderView` | realexecution → pnl, web | `botId` e `liquidationId` opcionais, `origin`, `side`, `mint`, entrada, saída lida da rede, taxa, `feePayer`, `rentLamports`, `operationMode`; nunca endereço |
| — | `realexecution.api.PositionExitGuard.releaseForSale(tenant, user, mint)` | declarado pelo realexecution, implementado pelo realexits | Antes de toda venda a mercado de uma posição (bot, liquidação, assinatura); `READY` ou `WAIT`; não trava nem chama a rede |
| — | `realexecution.api.RealExitChanges` | declarado pelo realexecution, implementado pelo realexits | Marca e mudanças das condicionais para o canal ao vivo |
| — | `bots.api.RealBotOwnership.activeRealBotOf(tenant, user, bot)` | bots → realexecution | Bot REAL, ATIVO, sem motivo de pausa, da pessoa |
| C15 | `ledger.api.PaperExecution` | ledger → bots | Continua só PAPER; bot REAL nunca o chama |

### Eventos de domínio (síncronos, na transação de quem publica)

| Evento | Publicado por | Ouvido por | Efeito |
|---|---|---|---|
| `MarketCollectionCompleted(sourceId, status, completedAt)` | `MarketCollectorJob` | `RiskRecalculator`, `EquityMarkingJob`, `PendingCloseJob` | Recalcula risco, marca patrimônio, conclui fechamentos pendentes |
| `PaperAccountFunded` | `FundingService` | `EquityPeakUpdater` | Cria o pico inicial |
| `FillRecorded` | `FillRecorder` | `EquityPeakUpdater` | Recalcula o pico; falha do ouvinte desfaz o preenchimento |

Canal ao vivo (2026-11-21): além dos eventos do painel PAPER, `bots/web/DashboardEvents` define `real.order.state`
(`RealOrderStateChanged`), `real.signing.requested` (`RealSigningSessionOpened`) e `real.conditional.state`
(`RealConditionalStateChanged`), lidos por marcas gravadas na mesma transação de cada mudança. Não há evento de P&L
REAL: o cartão REAL recarrega pela rota.

### Ações de auditoria

`AuditActions` lista 38 ações, entre elas `LOGIN_SUCCEEDED`, `LOGIN_REJECTED`, `REQUEST_FORBIDDEN`,
`TENANT_MISMATCH`, `ACCOUNT_CREATED`, `PAPER_ACCOUNT_FUNDED`, `PAPER_ORDER_FILLED`, `PAPER_ORDER_NOT_FILLED`,
`POSITION_CLOSE_PENDING`, `POSITION_CLOSE_COMPLETED`, `LEDGER_ENTRY_COMPENSATED`, `ORDER_REJECTED`, `BOT_STARTED`,
`BOT_PAUSED`, `BOT_RESUMED`, `BOT_STOPPED`, `BOT_LIMITS_CHANGED`, `BOT_SYSTEM_PAUSE_LIFTED`, `TERMS_ACCEPTED`,
`DATA_REQUEST_*` e `ACCOUNT_ANONYMIZED`; `KILL_SWITCH_ON` e `KILL_SWITCH_OFF` são publicados pelo módulo
`administration`. Não existem ações de execução REAL, depósito, saque ou reconciliação on-chain.

## APIs externas

Estado de 2026-11-13: nenhuma chamada externa existia em produção. As integrações previstas pelo PRD (§12: descoberta,
preços, Solana RPC/WebSocket, roteador de swap, pagamentos) não tinham adaptador; a única porta pronta era
`MarketSourceAdapter`. No navegador, o app usava o Wallet Standard só para `connect` e `solana:signMessage`.

Atualização de 2026-11-21, nas áreas analisadas: o `realexecution` chama a API da Jupiter (cotação e swap) por um
cliente HTTP próprio (`infra/jupiter/JupiterClient`, `JupiterConfig`) e monta a mensagem da transação Solana sem SDK
(`domain/solana`); o `realexits` fala com a API Trigger da Jupiter pela porta `TriggerPort`, com o adaptador simulado
(`SimulatedTriggerAdapter`) no perfil de teste; o app web assina transações do modo Assinada
(`features/real/sign-transaction.ts`). RPC Solana, KMS e TxSigner ficam no `botwallet` e no `apps/txsigner`, fora desta
execução.

Atualização de 2026-12-01: o `marketdata` tem a fonte real CoinGecko (`infra/coingecko`), com orçamento de chamadas,
circuito e descoberta de pools a cada 5 min.

## Atualização de 2026-12-01 (intent `261201-bot-delete-discovery`)

As contagens acima são de 2026-11-13 e 2026-11-21. No commit `d625870`, `openapi-guest.yaml` tem 61 operações e
`openapi-admin.yaml` tem 38.

### Rotas de bots hoje

| Método | Caminho | operationId | Observações |
|---|---|---|---|
| GET | `/api/v1/strategy-templates` | — | Modelos v1 |
| GET | `/api/v1/bots` | `listBots` | `state`, `market` (`PAPER`/`REAL`), `cursor`, `limit` (1 a 100, padrão 50); ordem `updated_at desc, bot_id desc`; devolve itens, cursor, `activeCount`, limite de ativos, `matchingCount`, `totalCount` e a flag da quantidade própria; inclui rascunhos e STOPPED |
| POST | `/api/v1/bots` | `createBot` | `templateId`, `name`, `market` opcional; `409 REAL_NOT_ELIGIBLE` com motivo (`KILL_SWITCH`, `REAL_DISABLED`, `WALLET_INACTIVE`, `NOT_RELEASED`, `QUARANTINE`); `422`; `503` fechado |
| GET | `/api/v1/bots/real-eligibility` | `getRealEligibility` | Se a pessoa pode criar bot REAL agora |
| GET | `/api/v1/bots/{botId}` | `getBot` | `404 NOT_FOUND` para bot de outra pessoa |
| PUT | `/api/v1/bots/{botId}/draft` | `saveBotDraft` | Passos 1 a 4; passo 1 recusa seleção vazia (BR1.3) com `422` no campo `tokenSelection` |
| POST | `/api/v1/bots/{botId}/commands/{command}` | `runBotCommand` | Só `start`, `pause`, `resume`, `stop`; `409 INVALID_TRANSITION`, `ACTIVE_BOT_LIMIT`, `PAUSED_BY_SYSTEM`, `DAILY_LOSS_LIMIT_REACHED` |
| POST | `/api/v1/bots/{botId}/limits` | `changeBotLimits` | Só PAPER; um bot REAL recebe `422` |
| GET | `/api/v1/bots/{botId}/decisions`, `/rejections`, `/trades`, `/day-usage`, `/pnl/lines` | `listBotDecisions`, `listBotRejections`, `listBotTrades`, `getBotDayUsage`, `listBotPnlLines` | Leituras por bot; só `/pnl/lines` audita a tentativa de outra conta |
| GET | `/api/v1/pnl`, `/pnl/by-mode`, `/pnl/compare` | — | P&L PAPER por período; P&L por modo (`ALL` ou `RANGE`, blocos separados, nunca somados); comparação de um bot PAPER com um REAL |

Não existe rota `DELETE /api/v1/bots/{botId}` nem comando `delete`/`undo`. O corpo de `saveBotDraft` leva
`tokenSelection { tokens[{chain, mint}], rules[{field, operator, value}] }`, valores decimais como texto.

### Rotas da administração REAL relevantes

| Método | Caminho | operationId | Observações |
|---|---|---|---|
| GET | `/api/v1/admin/real/token-blocks` | `listRealTokenBlocks` | Lista global, mais recente primeiro; `Cache-Control: no-store` |
| POST | `/api/v1/admin/real/token-blocks` | `blockRealToken` | `mint` Base58 e `reason` (1 a 500); `Idempotency-Key`; `201` |
| DELETE | `/api/v1/admin/real/token-blocks/{mint}` | `unblockRealToken` | `Idempotency-Key`; devolve `unblocked` |

Também em `/api/v1/admin/real`: `users`, `users/{userId}`, `users/{userId}/release` (POST e DELETE),
`users/{userId}/cap`, `kill-switch` (GET, PUT, DELETE), `divergences`, `divergences/{divergenceId}/compensation`,
`restore/confirmation`. Não há rota de configuração do scanner, de descoberta ou de filtro padrão.

### Contratos internos relevantes (2026-12-01)

| Contrato | Interface | Dono → consumidores | Regras relevantes |
|---|---|---|---|
| C8 | `pnl.api.BotDirectory` (`botsOf`, `botOf`, `ownedByAnotherTenant`) | declarado pelo `pnl`, implementado por `bots` | Rascunhos nunca aparecem; STOPPED é `REMOVED`; `ownedByAnotherTenant` é a única leitura fora do tenant, só pelo caminho do 404 do P&L (ArchUnit) |
| C15 (P&L) | `pnl.api.RealBotHoldings.holdings(tenant, user, bot, budget)` | `pnl` → ciclo REAL do worker | Quantidade própria de um bot REAL, fora de transação; falha vira `Unavailable` |
| — | `bots.api.OwnQuantitySell.enabled()` | `bots` → ciclo REAL e página de bots | Flag `memetrade.real.own-quantity-sell`, desligada por padrão |
| — | `marketdata.api.MarketListingQuery.list(ListingRequest)` | `marketdata` → `scanner`, ciclo dos bots | Foto por instante, filtros inclusivos, `unknown` por último e contado em `excludedByUnknown` |
| — | `riskcontrol.api.RealRiskGate` (`blockToken`, `unblockToken`, `blockedTokens`) | `riskcontrol` → `administration`, `realexits` | Lista global; bloqueio só barra compras REAL |
| Auditoria | `audit.api.AuditActions` (42 constantes) | `audit` → todos | Ações de bot: `BOT_CREATED`, `BOT_REAL_CREATION_REFUSED`, `BOT_STARTED`, `BOT_PAUSED`, `BOT_RESUMED`, `BOT_DAILY_LOSS_CLEARED`, `BOT_LIMITS_CHANGED`, `BOT_STOPPED`, `BOT_CLOSING_PENDING`, `BOT_SYSTEM_PAUSE_LIFTED`; o validador aceita qualquer ação em maiúsculas com sublinhado |

## Superfícies dos frontends (2026-12-06)

Varredura focada do intent `261206-frontend-redesign` em `apps/web/` e `apps/admin/`. Os contratos REST acima não
foram relidos; o intent não muda nenhum deles. A forma como os apps consomem a API é esta:

| Superfície | App | Onde | Comportamento |
|---|---|---|---|
| Cliente tipado | web | `src/lib/api/client.ts`, `guest-api.ts` (979 linhas) | `fetch` com `Authorization: Bearer` do token em memória, `credentials` só na renovação, `ApiError` com o `Problem` RFC 7807, `RequestCancelled`; tipos de `schema.d.ts` gerado de `openapi-guest.yaml` |
| Cliente tipado | admin | `src/lib/api/client.ts`, `admin-api.ts` (440 linhas) | Mesmo molde sobre `openapi-admin.yaml` |
| Provedor | web | `src/lib/api/ApiProvider.tsx` | Recebe `apiOrigin` do servidor; com `redirectOnTermsReacceptance` manda a pessoa a `/novo-aceite` no `403 TERMS_REACCEPTANCE_REQUIRED`; uma segunda instância "quieta" sem esse desvio para o REAL |
| Canal ao vivo | web | `features/dashboard/stream-client.ts`, `sse-reader.ts` | `fetch` com o cabeçalho de autorização; `EventSource` proibido por ESLint e por teste |
| Saúde | web e admin | `src/app/api/health/route.ts` | `GET` → `200 {"status":"UP"}` com `Cache-Control: no-store`; usada pelo `HEALTHCHECK` do contêiner |
| Cabeçalhos de página | web | `src/middleware.ts` | CSP com nonce, `X-Content-Type-Options: nosniff`, `X-Frame-Options: DENY`, `Referrer-Policy: no-referrer`; `Cache-Control: no-store` só em `/convite`, `/convite/*`, `/conta`, `/conta/*` e `/novo-aceite` |
| Cabeçalhos de página | admin | `src/middleware.ts` | Os mesmos, mais `Permissions-Policy` fechada e `Cache-Control: no-store` em toda página; a rota de saúde fica fora do matcher |

CSP montada por `buildCsp` em cada app:

| Diretiva | web | admin |
|---|---|---|
| `script-src` | `'nonce-…' 'strict-dynamic'` (+ `'unsafe-eval'` só em desenvolvimento) | `'self' 'nonce-…' 'strict-dynamic'` (+ `'unsafe-eval'` em desenvolvimento) |
| `style-src` | `'self' 'nonce-…'` | `'self' 'unsafe-inline'` |
| `img-src` | `'self' data:` | `'self' data:` |
| `font-src` | `'self'` | — (cai em `default-src 'self'`) |
| `connect-src` | `'self' <API_ORIGIN>` | `'self' <API_ORIGIN>` |
| Demais | `default-src 'self'`, `frame-ancestors 'none'`, `object-src 'none'`, `base-uri 'self'`, `form-action 'self'` | `default-src 'self'`, `frame-ancestors 'none'`, `base-uri 'none'`, `object-src 'none'`, `form-action 'self'` |

## Superfícies dos frontends (2026-12-10)

Relidas na varredura focada do intent `261210-restyle-v2` (commit `6dab7e7`). Os clientes de API, a rota de saúde e a
CSP de cada app são os da tabela de 2026-12-06 acima, sem mudança de diretiva. O que mudou é a forma como os apps usam
o nonce e o que a CSP implica para um tema escolhido pela pessoa:

| Superfície | App | Onde | Comportamento |
|---|---|---|---|
| Nonce no servidor | web | `src/app/layout.tsx` | Lê `x-nonce` dos cabeçalhos da requisição (posto pelo `middleware.ts`) e o entrega ao `NonceProvider` |
| Nonce no navegador | web | `src/lib/csp/NonceProvider.tsx` | `setNonce` do `get-nonce` uma vez, num efeito; `useNonce()` para componentes do Radix com a propriedade `nonce`; nonce ausente não faz nada |
| Nonce no admin | admin | `src/middleware.ts` | Gera o nonce e o repassa em `x-nonce`, mas o `layout.tsx` não o lê: os scripts do Next.js recebem o nonce pelo cabeçalho de CSP da requisição; os estilos não precisam (`'unsafe-inline'`) |
| Fontes | web e admin | `src/app/layout.tsx` | `next/font/google` baixa as fontes no build e as serve do próprio app (`font-src 'self'` no web; `default-src 'self'` no admin) |
| Ícone da aba | web | `src/app/icon.svg` | Servido pela convenção de arquivo do Next.js; `img-src 'self' data:` |

Consequências para a reestilização v2:

- um script de tema embutido no HTML só roda no web com o atributo `nonce` da requisição (`script-src 'nonce-…'
  'strict-dynamic'`, sem `'self'`); no admin, `script-src` tem `'self'`, o nonce e `'strict-dynamic'`;
- a escolha do tema no navegador não passa pela API: nenhuma rota nova, nenhum campo novo no contrato.

## Superfícies das séries (2026-12-11)

Releitura do intent `261211-canvas-charts` no commit `c4b3d80`. Os contratos têm hoje 69 operações no
`openapi-guest.yaml` e 42 no `openapi-admin.yaml`; nenhuma devolve série temporal, histórico de preço ou variação em
24 h.

### Rotas existentes que os gráficos tocam

| Rota | Escopo | O que devolve hoje |
|---|---|---|
| `GET /api/v1/pnl/by-mode` | CLIENT | blocos PAPER e REAL de uma janela `ALL` ou `RANGE` (até 366 dias), cada um com o próprio status; nunca somados |
| `GET /api/v1/pnl` | CLIENT | P&L PAPER de `[from, to)` por token, realizado, não realizado e taxas; até 366 dias |
| `GET /api/v1/pnl/compare` | CLIENT | um bot PAPER e um REAL lado a lado |
| `GET /api/v1/scanner/tokens` | GLOBAL | página da foto do scanner (até 100, padrão 50): valores atuais, cobertura e risco; sem série |
| `GET /api/v1/tokens/{chain}/{mint}/assessment` | GLOBAL | avaliação de risco de um token |

Erros seguem o RFC 7807 com `correlationId`; parâmetro desconhecido é `400 VALIDATION_FAILED` (`QueryParameters` com
lista fechada); bot de outra pessoa é `404` auditado (`PnlController.refuseNotFound`).

### Contratos internos que alimentam uma série

- `MarketDataQuery.window(TokenId, Duration)` → `PriceVolumeWindow(token, from, to, points)`, um ponto por balde de
  5 min UTC com `price` e `volume24h` (`MarketValue`), cortado em 24 h; balde vazio `UNKNOWN`.
- `MarketDataQuery.referencePrice` e `referencePrices(Set<TokenId>)`: preço exibido atual, `Known` com fonte e
  `observedAt` ou `Unknown` com motivo.
- `LedgerReadModel.accountsToMark`, `lockAccountForMarking`, `balance`, `positions`, `dailySummary`: leituras do ledger
  PAPER por bot e pessoa.
- `EquityPeakUpdater.equityNow(botId)` e `peak(botId)`: patrimônio atual (vazio se desconhecido) e o último gravado.

### O que uma rota de série precisa cumprir

- Rota nova em `tenancy/route-registry.yml`: `CLIENT` com `negativeTest` de outro tenant para a série do patrimônio;
  `GLOBAL` para preço de token.
- Contrato gerado do código (`springdoc`) e versionado; `check:api` do `apps/web` e os testes de contrato comparam;
  os tipos do web são gerados, nunca escritos à mão.
- Valores em decimal como texto, instantes UTC, `unknown` explícito por ponto (nunca zero nem ausência silenciosa).

## A lista do scanner e as superfícies de texto (2026-12-13)

Releitura do intent `261213-canvas-fidelity` no commit `200ed21`.

### `GET /api/v1/scanner/tokens` (`listScannerTokens`)

- **Controlador**: `scanner/web/ScannerController.list`, papel API, autenticado (`auth.current()`), escopo `GLOBAL` no
  `tenancy/route-registry.yml` (linha 71): dado de mercado é global, nenhum dado de cliente é lido.
- **Parâmetros** (todos opcionais, cada um no máximo uma vez): `cursor` (texto opaco, até 1.024 caracteres), `limit`
  (1 a 100, padrão 50), `sort` (`AGE`, `LIQUIDITY`, `VOLUME_24H`, `HOLDERS`, `RISK_SCORE`; padrão `AGE`), `order`
  (`ASC`, `DESC`; padrão `ASC` para `AGE` e `RISK_SCORE`, `DESC` para os demais), `minLiquidity` e `minVolume24h`
  (decimal não negativo, até 30 dígitos e 18 casas), `maxAgeMinutes` e `minHolders` (inteiro de 0 a 999.999.999),
  `maxRiskScore` (0 a 100) e `sourceId` (`[a-z0-9-]{1,64}`). `tenantId` é aceito e ignorado. **Não há parâmetro de
  busca** por símbolo, nome ou mint.
- **Validação**: `ScannerQueryParser.parse` lista TODOS os campos inválidos num só `400 VALIDATION_FAILED`; um
  parâmetro fora da lista fechada `ACCEPTED`, ou repetido, também é um campo inválido. O cursor carrega o instante da
  foto, um resumo SHA-256 (8 bytes) dos filtros, a ordem, a posição do último item e quantos itens já foram mostrados;
  um cursor de outros filtros ou de outra ordem é recusado.
- **Respostas**: `200` com `ScannerPageDto` (itens com preço, variação de 24 h, liquidez, volume, holders, idade,
  cobertura de 5 campos e risco; `nextCursor`, `total`, `sources`, `excludedByUnknown`, `pendingNewTokens` e
  `dataSource`); `400`; `429 RATE_LIMITED` com `Retry-After` (grupo `scanner`, 60 leituras por minuto por pessoa,
  dividido com a tendência e o histórico de preço); `503 SOURCE_UNAVAILABLE` com o estado das fontes quando todas
  falham; `503 SERVICE_UNAVAILABLE` quando a leitura da variação de 24 h falha.
- **Contrato**: o `apps/api/openapi/openapi-guest.yaml` (linhas 2268-2340 para os parâmetros) é gerado das anotações
  do controlador e comparado com o arquivo versionado pelo `GuestOpenApiContractTest` (regerar com
  `-Dopenapi.write=true`). O mesmo teste confere que os parâmetros contêm `name=minLiquidity`, `name=maxRiskScore`, o
  enum do `sort` sem `CHANGE`, e as respostas `429` e `503`. O `apps/web` gera `src/lib/api/schema.d.ts` desse arquivo
  (`gen:api`) e o `check:api` falha se o arquivo gerado mudou; o tipo `ScannerFilters` de
  `apps/web/src/lib/api/guest-api.ts` é escrito à mão e precisa acompanhar.

### O que uma busca de token muda no contrato

- Um parâmetro novo na operação `listScannerTokens` (a rota não é nova: o `route-registry.yml` não ganha linha).
- O `GuestOpenApiContractTest` e o `openapi-guest.yaml` regerado; o `schema.d.ts` do web regerado; os testes de rota
  do web (`lib/api/routes.test.ts`, que conferem as URLs da lista) e os do parser (`ScannerQueryParserTest`, que confere
  a recusa de parâmetro desconhecido).
- O `TenantFromClientScanTest` lê o `openapi-guest.yaml` e procura parâmetros de tenant vindos do cliente; um
  parâmetro de busca não é um deles.
- Ordenar pela variação de 24 h, como o canvas mostra, pediria um valor novo no enum `sort`; o
  `GuestOpenApiContractTest` hoje exige que o enum não tenha `CHANGE`.

### Campos que o canvas mostra e a API não devolve (conferidos)

- **"Conta criada em"** (`WebConta`): o esquema `Account` de `/api/v1/account` não tem data de criação.
- **Coluna "Decisão"** nos tokens do último ciclo (`WebBot`): a rota `GET /bots/{id}/selection/last-cycle` não traz
  decisão por token; as decisões vêm de `/bots/{id}/decisions`, sem `cycleId` no último ciclo.
- **"Criar bot PAPER com este token"**: nenhuma rota nova; o assistente já recebe `?chain=&mint=`.

## Superfícies do `apps/web` para a fidelidade ao canvas (2026-12-16)

Este intent não muda nenhuma rota da API nem o contrato `openapi-guest.yaml` (C-01); a releitura do `apps/web` confirmou
que as telas só consomem o que já existe. As superfícies que o trabalho alcança são internas ao app:

- **Rota própria do app**: `GET /api/health` (`src/app/api/health/route.ts`), usada pelo `HEALTHCHECK` da imagem;
  não muda.
- **Cabeçalhos do middleware** (`src/middleware.ts`): `Content-Security-Policy` com `style-src 'self' 'nonce-…'`,
  `script-src 'nonce-…' 'strict-dynamic'`, `font-src 'self'`, `img-src 'self' data:`; `x-nonce` repassado ao layout;
  `Cache-Control: no-store` em `/convite`, `/conta` e `/novo-aceite`. O visual novo não pode pedir estilo inline nem
  fonte de outro site.
- **Contratos internos do visual** (código que outras telas consomem e que os testes fixam):
  - `buttonVariants({ variant, size })` — variantes `default`, `secondary`, `outline`, `ghost`, `destructive`, `link`;
    tamanhos `default` (44 px), `sm` (40 px), `lg` (52 px), `icon`;
  - `badgeVariants({ variant, size })` — `paper`, `real`, `success`, `warning`, `error`, `neutral`; `size` `default` ou
    `highlight`;
  - `cardClasses`, `Card`, `CardSection`, `CardTitle`; `fieldClasses` e `Input`; `nativeControlClasses`; `Table*`;
    `alertVariants`; `NavItem`; `PageHeading` com `pageHeadingClasses`;
  - `screen-classes.ts`: `noticeClasses(tone)`, `mutedText`, `fieldErrorText`, `fieldsetClasses`, `legendClasses`,
    `fieldClasses`, `sectionTitleClasses`, `subTitleClasses`, `pageTitleClasses`, `definitionListClasses`,
    `plainTableClasses`, `optionCardClasses`, `pillRadioClasses`, `pillRailClasses`, `segmentRailClasses`,
    `segmentRadioClasses`, `actionsClasses`, `dialogActionsClasses`, `dividedListClasses`, `unknownBadgeClasses`,
    `signColorClasses`;
  - `real-classes.ts`: `realMainClasses`, `realNarrowMainClasses`, `realTitleClasses`, `realPanelClasses`,
    `realPanelCompactClasses`, `realGridClasses`, `realInsetClasses`, `realOptionCardClasses`,
    `realSegmentRailClasses`, `realSegmentTabClasses` e afins;
  - `AppShell` (`current`, `titleId`, `title`, `titleTag`, `titleTestId`, `focusTitleKey`, `titleFocusable`,
    `className`) e `BotsShell` (`title`, `testId`, `tag`).
- **Variáveis do tema** que as classes leem (`bg-…`, `text-…`, `border-…`): ver
  [technology-stack.md](technology-stack.md) e [architecture.md](architecture.md). O tema não declara sombra nenhuma.
- **Superfície da suíte `e2e-captures/`**: variáveis `WEB_BASE_URL`, `ADMIN_BASE_URL`, `SMOKE_WALLET_FILE`,
  `SMOKE_ADMIN_WALLET_FILE`, `CAPTURES_RECORD_DIR` e `CAPTURES_RUN_ID`; não existe variável nem opção para escolher só
  algumas telas.

## Superfícies dos textos legais e da privacidade (2026-12-20)

Seção da varredura do intent `261221-textos-legais`. As regras de ativação e de novo aceite estão em
[architecture.md](architecture.md#textos-legais-aceite-e-dados-pessoais-2026-12-20).

### Rotas públicas dos documentos (sem sessão)

| Método e caminho | O que devolve |
|---|---|
| `GET /api/v1/legal/current` | A versão vigente efetiva: termos, política, aviso de risco, resumos, tabela de retenção, campos de implantação, `publishable` e o histórico |
| `GET /api/v1/legal/versions` | O histórico de versões ativáveis (a vigente e as anteriores) |
| `GET /api/v1/legal/versions/{version}` | Uma versão do histórico; versão ignorada, futura ou inexistente responde 404 |

Respostas 200 e 304 levam `Cache-Control: public, max-age=300` e `ETag`; as demais, `no-store`. Limite de 60 pedidos
por IP e minuto (`LegalDocumentsRateLimitFilter`), com as redes internas dos apps isentas. Os textos chegam como seções
de texto puro (id da âncora, título, parágrafos), nunca HTML.

### Aceite

- `POST /api/v1/terms/acceptances`: corpo `{version}`; pessoa e tenant vêm do token; `Idempotency-Key` obrigatório;
  versão desatualizada responde `409 TERMS_VERSION_OUTDATED` com `currentVersion`.
- A situação dos termos da pessoa (`TermsStatus`: versão aceita, versão vigente, instante, `upToDate`) chega pela
  `GET /api/v1/account`.
- Erro da trava: `403 TERMS_REACCEPTANCE_REQUIRED` com `currentVersion`.

### Pedidos de titular

- Convidado: `GET /api/v1/privacy/requests`, `POST /api/v1/privacy/requests`, `GET /api/v1/privacy/requests/{requestId}`
  (tipos `ACCESS`, `CORRECTION`, `DELETION`, `OTHER`; alcançáveis sem o novo aceite).
- Administrador: `GET` e `POST /api/v1/admin/privacy/requests`, `GET /api/v1/admin/privacy/requests/{requestId}` e os
  `POST` `.../transitions`, `.../verification`, `.../verification/confirm`, `.../reply-sent` e `.../anonymization`.

### Configuração que muda o que a página mostra

`MEMETRADE_LEGAL_STORAGE_LOCATION`, `MEMETRADE_LEGAL_INTERNATIONAL_TRANSFER`, `MEMETRADE_LEGAL_DPO_EMAIL` (vazio =
"a definir") e `MEMETRADE_LEGAL_REQUIRE_PUBLISHABLE` (ligado só em produção, pelo Terraform).

## Superfícies públicas, convites e CORS (2026-12-21)

Lido no commit `cbb6f99` para o intent `261221-site-comercial`.

### Rotas públicas de hoje (sem sessão)

| Método e caminho | Como é público | Limite | CORS |
|---|---|---|---|
| `GET`/`HEAD /api/v1/legal/current`, `/legal/versions`, `/legal/versions/{version}` | `AuthenticationFilter.isLegalDocumentRead` | 60 por minuto e IP (`memetrade.legal.rate-limit-per-minute`), `LegalDocumentsRateLimitFilter` | origens do web e do admin, só `GET`/`HEAD`, sem credenciais, cabeçalhos `If-None-Match` e `X-Correlation-Id`, expõe `ETag` |
| `GET /api/v1/invites/{code}` | `AuthenticationFilter.PUBLIC_INVITE_LOOKUP` (um segmento de 1 a 128) | 10 por minuto e IP (`invite-lookup-rate-limit-per-minute`), no controlador | origem do web |
| `POST /api/v1/auth/challenge`, `/verify`, `/refresh` | `PUBLIC_ROUTES` | 10 por minuto e IP (`login-rate-limit-per-minute`) | origem do web; credenciais só em verify, refresh e logout |
| `POST /api/v1/admin/auth/challenge`, `/verify`, `/refresh` | `PUBLIC_ROUTES` e `ADMIN_PUBLIC_ROUTES` | limitador do login do admin | origem do admin |

Todas as respostas levam `Cache-Control: no-store`, `nosniff`, `X-Frame-Options: DENY`, `Referrer-Policy: no-referrer`
e `X-Correlation-Id`. Erros seguem o `ProblemDetail` (RFC 7807) do `ProblemWriter`, com `code` estável
(`RATE_LIMITED` 429 com `Retry-After`, `VALIDATION_FAILED` 400, `UNPROCESSABLE_FIELDS` 422, `NOT_FOUND` 404,
`IDEMPOTENCY_CONFLICT` 409) e `correlationId`.

### Convites do administrador

| Operação | Rota | Corpo e resposta |
|---|---|---|
| `listInvites` | `GET /api/v1/admin/invites?cursor&limit` (1 a 100, padrão 20) | `InvitePage` sem código e sem quem emitiu |
| `issueInvite` | `POST /api/v1/admin/invites` + `Idempotency-Key` UUID | `{tenantId, expiresAt}` (tenant `ACTIVE`; validade de 1 hora a 30 dias); `201 Invite` com `code` (43 caracteres) só na primeira resposta; repetição com a mesma chave devolve o convite sem `code`; `422` em `tenantId` ou `expiresAt`; `409 IDEMPOTENCY_CONFLICT` |
| `revokeInvite` | `POST /api/v1/admin/invites/{inviteId}/revoke` + `Idempotency-Key` | `200 Invite`; `409 INVITE_NOT_REVOCABLE` com `reason` `USED` ou `EXPIRED`; `404` |
| (tenants) | `GET /api/v1/admin/tenants` | `TenantOption[]` ativos, usados pelo diálogo de emissão |

O schema `Invite` tem `inviteId`, `tenantId`, `status` (`PENDING`, `USED`, `EXPIRED`, `REVOKED`), `expiresAt`,
`createdAt`, `usedAt`, `revokedAt`, `codeSuffix` (4) e `code` (opcional). Não há campo de e-mail.

### O que uma rota pública nova precisa cumprir (fatos do código)

- Registro de CORS antes de `/api/v1/**`: hoje esse padrão só aceita a origem do web (`GUEST_APP_ORIGIN`); a origem do
  domínio raiz não está em nenhuma política, e o `RuntimeSettingsGuard` recusa curinga na origem do admin.
- Isenção explícita na `AuthenticationFilter.shouldNotFilter`, por método e caminho normalizado.
- `Idempotency-Key` UUID obrigatório em todo `POST` sob `/api/v1/` (`IdempotencyKeyFilter`), salvo isenção na lista
  `EXEMPT`; o cabeçalho não é "CORS-safelisted", então o navegador faz preflight, e `navigator.sendBeacon` não consegue
  enviá-lo.
- O mecanismo comum de idempotência tem escopos `preLogin(wallet, …)` e `authenticated(principal, …)`
  (`IdempotencyScope`); não há escopo anônimo por e-mail ou por IP.
- Entrada `GLOBAL` (ou `CLIENT` com `negativeTest`) em `tenancy/route-registry.yml` e a operação no
  `openapi-guest.yaml` (ou no `openapi-admin.yaml`, grupo `admin`, para `/api/v1/admin/**`), com os tipos gerados de
  novo e o `check:api` dos apps.

## Entrada por convite, conta e administração de usuários (2026-12-29)

Lido no commit `c468efa` para o intent `261229-cadastro-usuario`. O contrato do convidado tem 75 operações e o do
administrador, 46.

### Entrada e conta (convidado)

| Método e caminho | Corpo ou resposta | Recusas próprias |
|---|---|---|
| `GET /api/v1/invites/{code}` | Estado, validade, versão e textos; nada pessoal | 404 `INVITE_NOT_FOUND`, 429 |
| `POST /api/v1/auth/challenge` | Mensagem com nonce para a carteira assinar | 429 |
| `POST /api/v1/auth/verify` | `walletAddress`, `message`, `signature`, `provider`, `inviteCode` (até 128), `acceptedTermsVersion` (até 32); lista fechada, campo desconhecido responde 400 com o nome | 401, 404 `INVITE_NOT_FOUND`, 422 `INVITE_INVALID`, 422 `TERMS_NOT_ACCEPTED`, 409 `WALLET_ALREADY_LINKED` |
| `GET /api/v1/account` | Carteira mascarada, provedor, sessão, situação dos termos e data de criação; sem nome nem e-mail | 401 |
| `POST /api/v1/terms/acceptances` | `{version}` | 409 `TERMS_VERSION_OUTDATED` |

A resposta do `verify` nunca fica no registro de idempotência. A da emissão do convite fica por 24 horas, sem o código.

### Site comercial (público, desde 2026-12)

| Método e caminho | Uso |
|---|---|
| `POST /api/v1/waitlist/requests` | Pedido de convite: só o e-mail; a resposta não diz se ele já estava na lista |
| `POST /api/v1/site/visits` | Conta uma visita no total do dia; não guarda nada do visitante |

### Lista de espera (administrador)

| Método e caminho | Uso |
|---|---|
| `GET /api/v1/admin/waitlist/requests` | Lista os pedidos: e-mail, quando pediu e quando será apagado |
| `GET /api/v1/admin/waitlist/summary` | Totais da lista e das visitas |
| `POST /api/v1/admin/waitlist/requests/{requestId}/invite` | Emite o convite com `{tenantId, expiresAt}` e apaga o pedido; o convite não guarda o e-mail |
| `POST /api/v1/admin/waitlist/requests/{requestId}/delete` | Apaga o pedido |

### O que não existe

- Campos de cadastro (nome, e-mail, país, data de nascimento, CPF) em qualquer rota.
- E-mail no pedido e na resposta de `/api/v1/admin/invites`, e quem usou cada convite.
- Lista de contas, detalhe de conta e bloqueio. `GET /api/v1/admin/real/users` traz só quem tem carteira do bot.
- Códigos de erro para e-mail divergente, CPF inválido ou repetido, menor de idade, cadastro pendente e conta
  bloqueada. O erro de vários campos já existe: 422 com `code` `VALIDATION_FAILED` e a lista `fields`, sem o valor.
