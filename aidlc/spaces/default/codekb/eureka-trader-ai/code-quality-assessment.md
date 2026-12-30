# Avaliação de qualidade do código — eureka-trader-ai

Avaliação feita só por leitura (nenhum teste ou build executado nesta varredura). Componentes em
[component-inventory.md](component-inventory.md); ferramentas e versões em [technology-stack.md](technology-stack.md).

As seções "Resumo" a "Riscos para o Trading REAL" são de 2026-11-13. A avaliação da varredura focada de 2026-11-21
(módulos `bots`, `pnl`, `ledger`, `realexecution`, `realexits` e features `bots`, `real` e `dashboard` do app web)
está em [Área de P&L e REAL](#área-de-pl-e-real-2026-11-21) e em
[Riscos para o intent 261121-paper-real-unico](#riscos-para-o-intent-261121-paper-real-unico). A de 2026-12-06 (os dois
frontends) está em [Área dos frontends](#área-dos-frontends-2026-12-06) e em
[Riscos para o intent 261206-frontend-redesign](#riscos-para-o-intent-261206-frontend-redesign).
A de 2026-12-10 (os dois frontends depois do redesenho) está em
[Área dos frontends (2026-12-10)](#área-dos-frontends-2026-12-10) e em
[Riscos para o intent 261210-restyle-v2](#riscos-para-o-intent-261210-restyle-v2).

## Resumo

| Critério | Nota | Evidência |
|---|---|---|
| Clareza de nomes | boa | Nomes em inglês idiomático, ligados ao vocabulário do domínio (`OrderGate`, `PaperExecution`, `FillCalculator`, `KillSwitchApplier`); textos de interface em pt-BR |
| Tamanho das funções | boa | Domínio em funções curtas e puras; maiores arquivos de produção abaixo de 600 linhas (`JdbcLedgerRepository` 595) |
| Tratamento de erros | boa | Recusa de domínio como resultado selado; falhas técnicas relançadas com causa; nenhum `catch` vazio encontrado nas classes lidas; RFC 7807 com código e `correlationId` |
| Presença de testes | boa | 339 classes de teste no backend, 60 arquivos Jest e 15 specs Playwright; cenários por regra de negócio e por risco |
| Duplicação | razoável | Política de simulação copiada em `SlippageEstimate.V1`; padrões de job e expurgo repetidos entre `identity`, `audit`, `feedback`, `riskcontrol` e `privacy` (intencional, cada um com seu pool) |
| Código morto | boa | Nenhum `TODO`/`FIXME`; um `@SuppressWarnings("checkstyle:ParameterNumber")` sem Checkstyle configurado |

## Testes

| Parte | Quantidade | Tipo | Observações |
|---|---|---|---|
| `apps/api` | 169 `*Test` | Unitários (Surefire) | Domínio puro, cenários de catálogo, propriedades (`LedgerPropertyTest`, `RiskGatePropertyTest`), configuração por processo, contratos |
| `apps/api` | 170 `*IT` | Integração (Failsafe, Testcontainers) | PostgreSQL real com as migrações; privilégios e gatilhos (`LedgerPrivilegesIT`, `RiskPrivilegesIT`, `DatabaseRolesIT`); idempotência e atomicidade (`PaperExecutionIdempotencyIT`, `PaperExecutionAtomicityIT`); barreira que falha fechada (`RiskGateFailClosedIT`); ciclo (`CycleIT`, `CycleFailureIT`, `LockOrderIT`); compatibilidade de migração |
| `apps/api` | 9 classes | Arquitetura (ArchUnit) | Fronteiras, pureza, relógio, ponto flutuante, rede, chaves e SDKs |
| `apps/api` | — | Transversais | `tenancy/RouteRegistryTest` (teste negativo obrigatório por rota), `infra/ComposeFilesTest`, `WorkflowsTest`, `SecurityExceptionsTest`, `ops/LogScanIT` |
| `apps/web` | 43 | Jest + Testing Library | Telas, estado do painel, cliente de API, renovação, reaceite, termos proibidos |
| `apps/admin` | 17 | Jest + Testing Library | Telas administrativas, kill switch, pedidos e anonimização |
| `apps/web/e2e` | 15 | Playwright | Um smoke por Unit (sem U6) e pelos fluxos de termos e privacidade |
| `scripts/load` | 6 | `node:test` | Validação dos cenários de carga |

Cobertura: JaCoCo com regra `check` de 80% de linhas sobre unitários e integração mesclados (exclusões declaradas no
`pom.xml`); Jest com `coverageThreshold.global.lines = 80` nos dois apps. Os testes obrigatórios por risco do
`team.md` (isolamento de tenant, REAL e PAPER separados, idempotência, limites, `unknown`, pausa, ledger sem edição,
P&L determinístico, REAL desligado por padrão, login sem reutilização, anonimização, novo aceite) têm testes nomeados
correspondentes nos pacotes lidos.

As contagens dos frontends acima são de 2026-11-13; as de 2026-12-06 estão em
[Área dos frontends](#área-dos-frontends-2026-12-06).

## Lint, formatação e CI

- **Backend**: Spotless com palantir-java-format no `verify`; enforcer de versões e dependências banidas; sem
  Checkstyle.
- **Frontends**: ESLint, Prettier (`format:check`), `tsc --noEmit`, `check:api` (tipos iguais ao OpenAPI); o app web
  tem também `check:bundle` (`guest-bundle-test.mjs`).
- **CI** (`ci.yml`, em PR, push para `main` e manual): `backend` (`mvnw verify`), `frontend` (lint, formatação, tipos,
  Jest com cobertura), `admin` (lint, formatação, tipos, Jest com cobertura, `check:api`), `contract` (testes de
  contrato e `check:api` do web), `smoke` (`scripts/verify.sh`), `e2e` (suíte Playwright completa, só em push para
  `main`, depois dos demais). A lacuna da CI do `apps/admin` citada no `team.md` está fechada no código atual.
- **Segurança** (`security.yml`): Gitleaks, CodeQL, OWASP Dependency-Check com exceções versionadas, `pnpm audit
  --audit-level high` nos dois apps.
- **Integridade**: ações fixadas por SHA, `permissions: contents: read`, nenhum segredo nos workflows.

## Documentação

- `README.md` em pt-BR com pré-requisitos, primeira configuração, execução local, testes por Unit, trilha de
  auditoria, fontes simuladas, `verify.sh` e segurança.
- 5 ADRs (`docs/adr/`), anexos de contrato por Unit (`docs/api/`, 11 arquivos), retenção e auditoria
  (`docs/privacy/`).
- Javadoc de abertura em quase todas as classes, citando a regra de negócio (BRx.y), o NFR ou o contrato; comentários
  explicam o porquê em configurações e migrações.

## Dívida técnica

| Item | Onde | Impacto |
|---|---|---|
| 13 exceções de segurança vencendo em 2027-02-09 | `security/exceptions.yml` | Migração para Spring Boot 4 / Spring 7.0.9+ precisa acontecer antes; exceção vencida volta a bloquear |
| Quatro sobreposições de versão por CVE | `apps/api/pom.xml` | Remover quando o BOM alcançar |
| Política de simulação duplicada | `riskcontrol/domain/SlippageEstimate.V1` | Uma nova versão da política exige mudar código e banco juntos (`SlippageConformanceIT` protege) |
| Dois limites de frescor do preço | `memetrade.riskcontrol.freshness-max-age` (60 s) e `FillCalculator.MAX_PRICE_AGE` (5 min) | A barreira é mais exigente que o preenchimento; precisa ser uma regra única antes do REAL |
| `RiskWeightAdministration` sem rota nem tela | `riskassessment/api` | Pesos só mudam por migração ou código |
| `decision` sem pacote `api` | `bots` → `decision.domain`/`decision.infra` | Reuso por outro módulo exigiria publicar uma interface |
| 56 `@SuppressWarnings("unchecked")` | `apps/api` | Baixo; concentrados em leituras genéricas |
| Fontes de mercado fixas | `MarketDataProperties.KNOWN_SOURCES` | Um adaptador real exige mudar código e a regra ArchUnit de rede |

## Riscos para o Trading REAL

Fatos do código que o intent `261113-trading-real-bot` precisa tratar explicitamente (nenhum deles é um defeito: são
proteções do beta PAPER).

1. **Bloqueio em camadas**: `CHECK (mode = 'PAPER')` em 13 tabelas, `ModeGuardFilter`, `PaperEnums.MODE`, REAL
   `UNAVAILABLE` na conta e nos termos v1/v2 (detalhe em [architecture.md](architecture.md#estado-atual-do-modo-real)).
   Abrir o REAL é uma migração expand-contract nova, um filtro novo, uma versão nova dos termos com reaceite e testes
   que hoje garantem o contrário (por exemplo, `AccountScreen.test.tsx` exige que não haja controle de REAL).
2. **Chave do bot em produção**: as regras ArchUnit e o enforcer proíbem `KeyPairGenerator`, `PrivateKey`,
   `PKCS8EncodedKeySpec`, `*Mnemonic*` e os SDKs Solana em produção, alinhadas às regras Forbidden do `project.md`. Uma
   carteira do bot gerada pelo sistema conflita com essas regras; a decisão (por exemplo, geração e assinatura só dentro
   do KMS, sem material de chave no processo) precisa ser tomada e registrada antes do desenho.
3. **Transação longa**: o ciclo inteiro é uma transação com `lock_timeout` 2 s e `statement_timeout` 5 s, e
   `OrderGate`/`PaperExecution` exigem essa transação. Chamadas à Jupiter e ao RPC não podem acontecer dentro dela; o
   REAL precisa de um fluxo assíncrono com estados persistidos e tratamento de transação ambígua (PRD §8).
4. **Auditoria de assinaturas**: `AuditEventValidator` recusa assinaturas de transação e trata endereços on-chain de
   32 bytes como carteira; `Base58AddressValueMasker` mascara nos logs qualquer palavra Base58 de 32 a 44 caracteres
   (mints e contas incluídos).
5. **Dados de risco virtuais**: saldo, exposição, perda do dia e drawdown vêm do ledger PAPER; slippage pela política
   simulada; motivo `INSUFFICIENT_PAPER_BALANCE`.
6. **Kill switch limitado aos bots**: não alcança transações enviadas nem ordens condicionais mantidas pela Jupiter.
7. **Anonimização**: anula o endereço da carteira e para os bots, sem regra para fundos reais ou saque pendente.
8. **Rede de saída**: o processo e a regra ArchUnit não preveem chamadas HTTP; o worker não tem limite de egress nem
   segredos além do banco e da chave HMAC da trilha.
9. **Cadeia fixa**: `memetrade.auth.chain: solana:mainnet` na configuração; devnet antes da mainnet exige parâmetro
   por ambiente.
10. **Governança**: `project.md` Mandated exige G2 e G3 cumpridos antes do REAL automático, e `team.md` diz que a
    autoaprovação do responsável não satisfaz G2/G3; o pedido do intent ("sem G3", "fundador solo é o único revisor")
    precisa de decisão registrada que concilie as regras.

## Área de P&L e REAL (2026-11-21)

| Critério | Nota | Evidência |
|---|---|---|
| Clareza de nomes | boa | Vocabulário do domínio REAL explícito (`RealOrderStateMachine`, `PositionExitGuard`, `FillPosting`, `RealPnlCalculator`); Javadoc de abertura cita BR, NFR e Unit de origem |
| Tamanho das funções | boa | Cálculos puros curtos (`RealPnlCalculator.of`, `RealPositions.of`, `RealLedgerEntries.of`); maiores arquivos: `JdbcRealExecutionStore` (762 linhas), `BotCommandService` (521), `ConditionalService` (514), `OrderDriver` (488) |
| Tratamento de erros | boa | Recusas como resultado (`Outcome`, `GateDecision`, `ExitRelease`), `RealGateUnavailable` com indicação de transação utilizável, aritmética com `*Exact`; preço ausente nunca vira zero |
| Presença de testes | boa, com uma lacuna | `bots` 12 Test e 20 IT, `pnl` 3 e 6, `realexecution` 12 e 18, `ledger` 7 e 13, `realexits` 14 e 9; `RealPnlCalculatorTest` cobre o cálculo; nenhum teste encontrado confere o P&L REAL contra o ledger REAL nem com uma venda condicional |
| Duplicação | razoável | Custo médio REAL em duas versões (`RealPositions` e `RealPnlCalculator`) com regras diferentes; conversão de preço do SOL embrulhado repetida em `RealCycle` e `RealPnlService` (constante `WRAPPED_SOL` nas duas) |
| Código morto | boa | Nenhum `TODO`/`FIXME` nos cinco módulos; 2 `@SuppressWarnings` |

Frontend: `features/real` tem 17 arquivos de teste para 50 arquivos, `features/dashboard` 7 para 28 e `features/bots`
3 para 16; `real-lint.test.ts` e `lint-rules.test.ts` fixam proibições como teste (aritmética de número e
`parseFloat` fora de `money.ts`, `EventSource`, SDK Solana, `NEXT_PUBLIC_*`, envio de transação pelo código REAL), e
`DashboardRealPnl.test.tsx` garante que o cartão REAL e o PAPER mostram só os próprios valores.

### Dívida técnica da área

| Item | Onde | Impacto |
|---|---|---|
| P&L REAL sem as vendas condicionais | `pnl/application/RealPnlService` lê só `real_order`; `realexits/application/FillPosting` lança só no ledger | O P&L REAL mostra como aberta uma posição já vendida pela condicional e não realiza o resultado; o Javadoc de `FillPosting` afirma o contrário |
| Dois custos médios REAL | `ledger/domain/RealPositions` e `pnl/real/RealPnlCalculator` | Custo da posição e P&L divergem (taxa e aluguel fora ou dentro; arredondamento para baixo ou para cima) |
| `mode` e `market` no bot | `bot.mode` fixo `PAPER` (0010) e `bot.market` (0019); `BotSummary.mode` sempre `"PAPER"` | Dois campos com nomes parecidos; um consumidor que leia `mode` classifica todo bot como PAPER |
| Criação de bot REAL sem interface | `features/bots/BotCreate.tsx`, textos "Bots PAPER" | Hoje só a API (e o spec `e2e/real-swap`) cria bot REAL |
| `bot_holding` aberto na decisão REAL | `bots/worker/CycleRunner` (`REAL_RECORDED` de BUY) | A posse do token pelo bot começa antes da confirmação na rede; não foi encontrado onde ela fecha para um bot REAL |
| Importação de `riskcontrol.infra` | `RealExecutionPurgeJob`, `RealExitsPurgeJob` | Fonte de retenção compartilhada fora de um pacote `api` |

## Riscos para o intent 261121-paper-real-unico

Fatos do código que o intent precisa tratar explicitamente:

1. **Nada por bot no REAL além de `real_order.bot_id`**: `real_ledger_entry`, `RealPosition`, `real_conditional_order`
   e `real_liquidation` são por carteira do bot (pessoa). O P&L REAL por bot só pode partir das ordens `BOT` e ratear o
   resto.
2. **Vendas sem bot**: a liquidação gera `real_order` `USER_LIQUIDATION` sem `bot_id` (entra no P&L REAL de hoje); a
   condicional não gera `real_order` (não entra). O rateio pedido precisa das duas, então o P&L REAL precisa ler também
   o ledger REAL (referências `conditional:<id>`) ou passar a registrar a venda condicional de outro jeito.
3. **Venda de um bot leva a quantidade de outro**: `RealCycle.order` (SELL) vende a posição inteira do mint na carteira;
   até o ciclo mudar, uma venda de bot pode vender mais do que o bot comprou (o excedente previsto na suposição A8 do
   escopo).
4. **Ordem dos fatos**: `settledOrders` ordena por `updated_at, real_order_id`; o ledger por criação; o custo médio por
   bot e o rateio dependem de uma ordem única e determinística.
5. **Unidades e totais**: PAPER em USDC (`BigDecimal`, 6 casas) e REAL em lamports (`long`); o total por modo não pode
   ser somado nem convertido implicitamente; o painel já mostra cartões separados e o teste
   `DashboardRealPnl.test.tsx` protege isso.
6. **Período**: o P&L PAPER tem período (até 366 dias, dias UTC); o REAL não tem. Um filtro por período comum exige
   período no REAL.
7. **Testes antes do código**: P&L e execução REAL (estados e idempotência) estão na ordem de testes antes do código do
   `team.md`; a regra de custo médio por bot e o rateio precisam de cenários determinísticos com resultado conhecido em
   lamports.
8. **Contrato gerado**: mudanças em `RealPnl` ou `BotSummary` mudam o `openapi-guest.yaml` e os tipos gerados do app
   web (`check:api` na CI).

Nota de 2026-12-01: o intent `261121-paper-real-unico` foi construído depois desta lista; os itens 1 a 6 descrevem o
código antes dele.

## Área de bots, seleção e administração (2026-12-01)

| Critério | Nota | Evidência |
|---|---|---|
| Clareza de nomes | boa | Vocabulário do domínio (`BotStateMachine`, `TokenSelectionResolver`, `BotDirectory`, `RealRiskGate`); Javadoc de abertura cita BR, NFR, Unit e intent |
| Tamanho das funções | razoável | Domínio puro curto; arquivos grandes: `RealPnlEngine` (1.225 linhas), `JdbcRealLedger` (1.023), `RealBotPnl` (763), `CycleRunner` (678), `JdbcBotRepository` (656), `CoinGeckoAdapter` (634), `BotCommandService` (630) |
| Tratamento de erros | boa | Recusas como `BotRuleViolation`/`BotValidationException` (4xx), falhas técnicas como `BotTechnicalFailure`; recusa REAL auditada depois do rollback; o 503 da elegibilidade falha fechado |
| Presença de testes | boa | `bots` 23 Test e 50 IT; `pnl` 35 e 42; `riskcontrol` 21 e 27; `marketdata` 22 e 9; `scanner` 5 e 4; `decision` 6 e 0; `administration` 2 e 10; 21 classes ArchUnit; `features/bots` 9 arquivos Jest; admin 16 |
| Duplicação | razoável | BR1.3 em três lugares (validador, `validate`, tela); filtros do scanner e regras do bot com campos parecidos e formatos diferentes |
| Código morto | boa | Nenhum `TODO`/`FIXME` nos caminhos focados; 3 `@SuppressWarnings` |

### Dívida técnica da área

| Item | Onde | Impacto |
|---|---|---|
| 404 de bot sem auditoria fora do P&L | `bots/web/BotWebErrors.notFound` | A tentativa de acessar bot de outra conta só é auditada nas leituras do P&L; a regra ArchUnit restringe quem pode perguntar a outro tenant |
| `bot.mode` fixo `PAPER` no banco e `BotSummary.mode` = `market` | `0010-bots-decision.sql`, `BotSummaryView` | Dois campos para o modo; o contrato marca `mode` como obsoleto |
| Leitura da listagem só com regras | `CycleMarketReader.listed` | Uma seleção vazia nunca lê o scanner; a página fixa de 100 por liquidez limita o universo de descoberta |
| Lista de bloqueio só na compra REAL | `RealRiskPolicy` | A seleção e o scanner não sabem do bloqueio; um bot REAL de descoberta gastaria decisões em tokens que a barreira recusa |
| Sem configuração de negócio ajustável | — | Não há tabela nem padrão de "configuração do administrador com versão" além do kill switch e do REAL |

## Riscos para o intent 261201-bot-delete-discovery

Fatos do código que o intent precisa tratar explicitamente:

1. **Ledger append-only e histórico**: `ledger_entry`, `fill` (0008) e `real_ledger_entry` (0016) recusam UPDATE e
   DELETE por gatilho; `paper_account` e filhas, `order_evaluation`, `order_rejection`, `real_order` guardam `bot_id`
   sem FK. Um bot que operou não pode ser apagado de verdade; a exclusão lógica precisa deixar todas essas linhas e o
   P&L por bot intactos.
2. **Apagar de verdade só o que nunca operou**: um DRAFT só tem a linha de `bot`; um VALIDATED PAPER já tem
   `bot_limits_version`, imutável por gatilho (inclusive DELETE). "Nunca operou" precisa de definição (por exemplo,
   `funded_at` e `activated_at` vazios) e o caso VALIDATED precisa de decisão.
3. **Desfazer em segundos**: não existe estado intermediário nem job de expiração; o desfazer exige um estado ou coluna
   com instante e uma rota própria, idempotentes pelo mecanismo comum (nova entrada no enum `IdempotentOperation`).
4. **Lista, contagens e limite de ativos**: `list`, `count` e `countActive` não conhecem exclusão; o `totalCount` e o
   limite de 3 ativos mudam de sentido se um bot excluído continuar contado.
5. **P&L por bot e por modo**: o diretório C8 mostra STOPPED como `REMOVED`; um bot excluído precisa continuar lá (ou
   num estado novo mapeado em `BotDirectoryImpl.status`, que hoje lança para estados desconhecidos), senão o total por
   modo deixa de reconciliar com as linhas.
6. **REAL**: `stop` não vende; "sem posição aberta" precisa da quantidade própria do bot (`RealBotHoldings`, fora de
   transação, com falha `Unavailable`) e de ordens em andamento (`uq_real_order_bot_in_progress`); a carteira do bot é
   compartilhada entre os bots REAL da pessoa.
7. **404 e auditoria**: o 404 de outra conta já existe em todas as rotas de bots; auditar `TENANT_MISMATCH` na exclusão
   exige um novo chamador de `ownedByAnotherTenant`, o que muda a regra ArchUnit e a exceção registrada no `team.md`.
8. **BR1.3**: remover a recusa da seleção vazia em três lugares (validador, `validate`, tela) e fazer o ciclo ler a
   listagem quando a seleção for vazia; os testes atuais de BR1.3 (por exemplo `rules.test.ts` e os de
   `BotConfigValidator`) passam a falhar.
9. **Filtro padrão ajustável**: precisa de tabela com versão e motivo, rota administrativa idempotente, contrato
   admin, tela no `apps/admin` e auditoria; deve manter limites inclusivos, `unknown` fora e no máximo 10 tokens por
   ciclo, e considerar a lista de bloqueio REAL para os bots REAL.
10. **Testes antes do código**: limites de risco e ledger seguem a ordem de testes antes do código do `team.md`;
    mudanças no ciclo REAL que tocam idempotência e estados das ordens também.

## Área dos frontends (2026-12-06)

Varredura focada de `apps/web/` e `apps/admin/` (commit `182af9b`).

| Critério | Nota | Evidência |
|---|---|---|
| Clareza de nomes | boa | Componentes com nomes do domínio (`PnlModeBlock`, `MarketValueCell`, `DeleteBotDialog`, `KillSwitchBanner`); TSDoc de abertura cita BR, NFR, Unit e intent; `data-testid` estáveis em kebab-case |
| Tamanho dos arquivos | razoável | Maioria pequena; grandes: `guest-api.ts` (979 linhas), `globals.css` do web (897), `PnlModeBlock.tsx` (894), `BotDetail.tsx` (851), `BotWizard.tsx` (584), `BotList.tsx` (551), `dashboard-reducer.ts` (547), `ComparisonView.tsx` (490), `InviteScreen.tsx` (464), `DefaultFilterPage.tsx` do admin (464) |
| Tratamento de erros | boa | `ApiError` com o `Problem` RFC 7807, carregando, erro e `unknown` como estados visíveis distintos, `RequestCancelled` separado |
| Presença de testes | boa | web: 96 arquivos Jest para 294 em `src/`; admin: 22 para 108; 27 specs Playwright; testes que leem o código (`lib/shell.test.tsx`, `features/dashboard/lint-rules.test.ts`, `features/real/real-lint.test.ts` nos dois apps, `content/prohibited-terms.test.ts`) |
| Duplicação | razoável | Tema em `tokens.ts` e em `globals.css` em cada app; cópias entre os apps (`TableScroll`, `SiteFooter`, diálogo, feature `legal`, `money.ts`, `base58.ts`, CSS base); três diálogos no web e dois no admin |
| Código morto | boa | Nenhum `TODO`, `FIXME` ou `HACK`; seis `eslint-disable-next-line react-hooks/exhaustive-deps` no web (`BotDetail`, `BotList`, `BotModeFilter`, `ComparisonView` duas vezes, `PeriodSelector`) |
| Acessibilidade | boa | `:focus-visible` de 3 px, link de pular, `main` rotulado pelo h1, `aria-current` na navegação do web, região `aria-live` de avisos, tabelas largas em região rolável com nome, cor sempre com texto ou ícone, contraste testado; a navegação do admin não marca o item atual |

### Dívida técnica da área

| Item | Onde | Impacto |
|---|---|---|
| Tema em dois lugares por app | `src/lib/theme/tokens.ts` e `:root` de `src/app/globals.css` | Uma mudança de cor precisa ser feita duas vezes; o teste de contraste olha só `tokens.ts` |
| Comentário aponta teste que não existe | `apps/web/src/lib/theme/tokens.ts` e `apps/web/src/app/globals.css` citam `tokens.test.ts` | O teste de contraste do web está em `lib/shell.test.tsx`; quem procura pelo nome não acha |
| CSS global plano | `apps/web/src/app/globals.css` (cerca de 90 classes), `apps/admin/src/app/globals.css` (cerca de 40) | Classes de uma feature usadas em outra; difícil saber o que pode sair |
| Três diálogos diferentes | `features/bots/Dialog.tsx`, `features/real/components/ModalDialog.tsx`, `features/feedback/FeedbackDialog.tsx`; no admin `components/Dialog.tsx` e `AdminActionDialog.tsx` | Comportamentos de foco parecidos com marcação diferente; o `jest.setup.ts` do web cria `showModal`/`close` para o jsdom |
| Aviso "só computador" | `components/DesktopOnlyNotice.tsx` (abaixo de 1280 px) | Convive com a exigência de 360 px sem rolagem lateral |
| Navegação do admin sem item atual | `features/layout/AdminLayout.tsx` | Sem `aria-current`, ao contrário do web |
| Moldura depende de features | `components/shell/AppShell.tsx` e `PrimaryNav.tsx` importam `features/dashboard/messages` e `features/real/*` | A moldura não é independente das telas |

## Riscos para o intent 261206-frontend-redesign

Fatos do código que o redesenho com Tailwind CSS v4 e shadcn/ui precisa tratar explicitamente:

1. **CSP estrita do web** (`apps/web/src/middleware.ts`, `buildCsp`): `style-src 'self' 'nonce-…'` sem
   `'unsafe-inline'`. Uma folha de estilo do próprio app passa; um atributo `style="…"` no HTML vindo do servidor é
   bloqueado. Hoje nenhum componente usa `style={…}`. Componentes do Radix que posicionam (popover, tooltip, select,
   menu) ou travam a rolagem do corpo por estilo precisam ser provados no navegador com essa CSP; o `apps/admin` já tem
   `'unsafe-inline'` (R-07) e não sente esse risco.
2. **Lista fechada de dependências de produção**: `src/features/real/real-lint.test.ts` nos dois apps exige que
   `dependencies` seja exatamente `@solana/wallet-standard-features`, `@wallet-standard/app`, `@wallet-standard/base`,
   `@wallet-standard/features`, `next`, `react`, `react-dom`. Pacotes que o shadcn/ui usa em tempo de execução (Radix,
   `lucide-react`, `clsx`, `tailwind-merge`, `class-variance-authority`) fazem o teste falhar; mudar a lista é mudar um
   teste de segurança (U6-NFR1.3) e precisa de decisão registrada. Tailwind e o plugin do PostCSS cabem em
   `devDependencies`.
3. **Sem PostCSS configurado**: não há `postcss.config.*`; Tailwind v4 precisa do `@tailwindcss/postcss`. O `postcss`
   está fixado em 8.5.28 por `pnpm.overrides` nos dois apps, e o `Dockerfile` instala só do lockfile.
4. **Specs que leem a estrutura**: além dos 559 `getByTestId`, os specs usam `tbody tr` e `td`
   (`zz-paper-real-unico/paper-real-unico.spec.ts:414-417`), `th[title=…]` (`zz-real-discovery/real-discovery.spec.ts:229`),
   `#invite-terms-heading` (`u3-identity-access/smoke.spec.ts:59`), `[id=…]` focado (`legal-documents/smoke.spec.ts:114`),
   `[data-status]`, `[data-deleted]`, cabeçalhos h1 por nome, diálogos por nome, `columnheader` e `listitem`. Trocar uma
   tabela por cartões, um título de nível ou a marcação de um diálogo quebra esses specs.
5. **Dica dentro da célula**: `features/scanner/MarketValueCell.tsx` mantém o `role="tooltip"` como filho da célula,
   sempre no DOM e escondido por `hidden`; `u1-walking-skeleton/smoke.spec.ts:34` percorre essas dicas e
   `keyboard.spec.ts:56` espera a dica visível dentro da primeira célula de preço. O Tooltip do Radix monta o conteúdo
   em portal e só quando aberto.
6. **`<select>` nativo**: 6 `selectOption` nos specs (`data-request-type`, `admin-real-network`,
   `issue-invite-tenant`, `compare-paper-select`, `compare-real-select`) e 12 `selectOptions` nos testes Jest só
   funcionam com `<select>`; o `Select` do Radix não é um `<select>`.
7. **Colisão de `data-state`**: o Radix escreve `data-state` (`open`, `closed`, `checked`, ...) nos seus elementos;
   `apps/admin/src/features/status/SystemStatusPage.tsx:145` usa `data-state="known|unknown"`, conferido por
   `u8-admin-feedback/smoke.spec.ts:53`.
8. **Rótulos e opções do modo REAL**: `getByLabel('Assinada', { exact: true })`, `'Automática total'` e `'Automática nas
   saídas'` (`real-ui`, `real-v2-exits`) e `aria-disabled` em `mode-REAL` dependem de rádios com rótulo; `check()`
   aparece 25 vezes.
9. **Largura**: specs medem `scrollWidth - clientWidth` em 320 px (legais, REAL) e 360 px (bots, descoberta, filtro
   padrão do admin); toda tabela larga já passa pelo `TableScroll`.
10. **Contraste e tema**: o tema novo substitui `tokens.ts` e o `:root` do CSS; os testes de contraste
    (`lib/shell.test.tsx`, `features/real/components/base.test.tsx`, `apps/admin/src/lib/theme/tokens.test.ts`) leem
    `colors` e `textPairs`, inclusive `real` e, no admin, `bannerBackground`.
11. **Cobertura**: os componentes copiados para `src/components/ui` entram no `collectCoverageFrom` (`src/**/*.{ts,tsx}`)
    e contam para o piso de 80%; as exclusões são fixas na configuração.
12. **Regras de ESLint por pasta**: os blocos de decimal, `bigint` e REAL valem por caminho; um componente de
    `src/components/ui` usado dentro das telas do REAL não herda as proibições do bloco REAL, e um componente novo dentro
    de `src/features/real/` herda todas (sem `Math.round`, sem `localStorage`, sem `console`).
13. **Fontes e ícones**: `font-src 'self'` e `img-src 'self' data:` no web; uma fonte nova precisa ser servida pelo
    próprio app, e os ícones de hoje são caracteres Unicode com `aria-hidden`.
14. **Textos**: todo texto vem do catálogo `lib/i18n/messages.ts` e dos `messages.ts` por feature;
    `prohibited-terms.test.ts` varre o catálogo; mudar a origem de um texto (por exemplo, um rótulo dentro de um
    componente copiado) tira o texto dessa varredura.

## Área dos frontends (2026-12-10)

Varredura focada de `apps/web/` e `apps/admin/` (commit `6dab7e7`), depois da construção do intent
`261206-frontend-redesign`. Avaliação só por leitura.

| Critério | Nota | Evidência |
|---|---|---|
| Clareza de nomes | boa | Kit com os nomes do shadcn/ui; módulos de classes com nomes do papel (`noticeClasses`, `pageTitleClasses`, `realCardClasses`); TSDoc cita contrato, BR, NFR e intent |
| Tamanho dos arquivos | razoável | Cresceram com as classes: `BotDetail.tsx` (996 linhas), `guest-api.ts` (979), `PnlModeBlock.tsx` (941), `BotWizard.tsx` (666), `BotList.tsx` (637), `dashboard-reducer.ts` (547), `ComparisonView.tsx` (522); no admin `DefaultFilterPage.tsx` (529) |
| Tratamento de erros | boa | Sem mudança desde 2026-12-06; `NonceProvider` não falha sem nonce |
| Presença de testes | boa | web: 115 arquivos Jest para 336 em `src/`; admin: 34 para 140; 5 testes do kit em cada app; guards que leem o código (estilos, durações, streaming, contraste, paridade do tema, dependências, termos proibidos); 31 specs Playwright e as capturas em três motores |
| Duplicação | razoável | Kit, `theme.css`, `utils.ts` e `contrast.ts` copiados iguais nos dois apps (decisão C-02/C-04 do intent anterior; a paridade do tema é testada, a do kit não); invólucros de diálogo sobre o kit |
| Código morto | boa | Nenhum `TODO`, `FIXME` ou `HACK`; os mesmos seis `eslint-disable-next-line react-hooks/exhaustive-deps` no web; classes `app-nav` e `app-name` sem regra CSS |
| Acessibilidade | boa | Foco visível na camada `base` e no kit, `aria-current` na navegação dos dois apps, `Sheet` com foco no primeiro item e retorno ao botão, contraste 4,5:1 e 3:1 testado, movimento reduzido, cor sempre com texto ou símbolo |

### Dívida técnica da área

| Item | Onde | Impacto |
|---|---|---|
| Leitor do tema só olha o primeiro `:root` | `lib/theme/contrast.ts` (`themeColors`) nos dois apps | Uma segunda paleta passa sem teste de contraste |
| Tema escuro fixo | `src/app/theme.css` (`color-scheme: dark`), `src/app/icon.svg` | Campos nativos, barras de rolagem e o ícone da aba seguem o escuro em qualquer paleta |
| Cor fora do tema | `bg-black/60` em `components/ui/dialog.tsx` e `sheet.tsx` | Não muda com o tema |
| Paridade do kit não testada | `src/components/ui` dos dois apps | Hoje iguais (conferido por `diff`); só o `theme.css` tem teste de paridade |
| Mock de fontes preso aos nomes | `jest.setup.ts` dos dois apps | Uma fonte nova sem mock quebra os testes que renderizam o leiaute |
| Classes antigas sem regra | `components/shell/PrimaryNav.tsx` (`app-nav`), `Logo.tsx` (`app-name`) | Ruído; não estão na lista do guard |
| Selo do estado do bot é texto | `features/bots/states.ts` (`stateText`) em `BotList`, `BotDetail`, `BotRow` | Um selo novo precisa manter o texto e o `data-testid` (`bots-state-<id>`) |

## Riscos para o intent 261210-restyle-v2

Fatos do código que a reestilização v2 precisa tratar explicitamente:

1. **Script de tema antes da primeira pintura**: `react/no-danger` vale em todo `src/**` nos dois apps (web, bloco do
   redesenho em `eslint.config.mjs`; admin, linhas 101 e 113), então um `<script>` com `dangerouslySetInnerHTML` falha o
   lint; nenhum app tem pasta `public/` para um arquivo de script estático. No web, a CSP aceita script só com o nonce
   (`script-src 'nonce-…' 'strict-dynamic'`); o `layout.tsx` do web já lê `x-nonce`, o do admin não. O `layout.tsx` fica
   fora da cobertura do Jest, e nenhum spec lê a paleta, o atributo de tema ou `prefers-color-scheme`.
2. **Lista fechada de dependências**: `features/real/real-lint.test.ts` (web 17 nomes, admin 16) recusa `next-themes`
   ou qualquer pacote novo de produção sem mudar o teste, o que exige decisão registrada do fundador.
3. **`localStorage` proibido nas pastas do REAL**: o bloco REAL do ESLint proíbe `localStorage`, `sessionStorage` e
   `document.cookie` em `src/features/real/**` e `src/app/real/**`; o código do tema precisa ficar fora delas.
4. **Contraste das duas paletas**: `themeColors` lê só o primeiro `:root`; `TEXT_PAIRS` e `UI_PAIRS` são as listas que
   os testes de contraste usam (`app/theme.test.ts` dos dois apps, `lib/shell.test.tsx`, `base.test.tsx`,
   `real-admin.test.tsx`); `theme.test.ts` exige hoje `--input: #66728a`, `--radius: 0.5rem`,
   `--font-sans: var(--font-inter)` e a paridade byte a byte com o admin.
5. **Fontes**: Plus Jakarta Sans entra pelo `next/font/google` dos dois `layout.tsx`; o mock dos dois `jest.setup.ts`
   devolve só `Inter` e `JetBrains_Mono`; a fonte é baixada no build da imagem (o `Dockerfile` precisa de rede no
   build, como hoje).
6. **Selos**: o `Badge` tem 4 variantes usadas em 15 lugares (`state` 7, `simulated` 4, `unknown` 3, `real` 1); os
   símbolos (`◇`, `◆`, `○` a `⊘`, `•`) ficam dentro do selo como `aria-hidden`. Os specs leem `SIMULADO`, `REAL` e
   `MODO PAPER (simulado)` por `toContainText`, que inclui o texto `aria-hidden`, então tirar o símbolo não quebra essas
   asserções; os testes Jest dos selos (`SimulatedBadge`, `RealBadge`, `OrderStateBadge` e os das telas) precisam ser
   conferidos um a um.
7. **Guard de estilos**: `app/styles-guard.test.ts` (web) e `app/styles.test.ts` (admin) só aceitam no `globals.css` a
   ordem das camadas, as importações e regras `@apply` na camada `base`; regras do tema escuro escritas à mão ficam no
   `theme.css` ou viram classes. `app/durations.test.ts` limita as transições a 200 ms (o canvas não pode pedir mais).
8. **O que os specs leem continua igual**: 608 `getByTestId`, 179 asserções de texto, 39 `getByRole`, 6 `selectOption`
   em `<select>` nativo, 27 `check()` em rádios e caixas nativos, 14 medições de `scrollWidth` em 320 e 360 px, a dica
   `role="tooltip"` dentro da célula (`MarketValueCell`, `RiskCell`), `data-state="known|unknown"` no estado do admin e
   o `<style>` com nonce no spec `csp-radix`.
9. **Duas cópias**: kit, tema, `utils.ts` e `contrast.ts` são cópias iguais nos dois apps; só o tema tem teste de
   paridade, então uma mudança no kit do web precisa ser repetida no admin sem rede de segurança.
10. **Cores fora do tema**: `icon.svg` do web e `bg-black/60` da sobreposição não seguem a paleta escolhida;
    `color-scheme: dark` faz os controles nativos (`<select>`, rádio, caixa, barras de rolagem) ficarem escuros no tema
    claro se não mudar com a paleta.

## Área das séries (2026-12-11)

Releitura do intent `261211-canvas-charts` no commit `c4b3d80`, só por leitura (nenhum teste executado).

- **Testes existentes da área**: `EquityPeakConcurrencyIT` (pico sob concorrência), `LedgerPrivilegesIT`,
  `MigrationsIT`; testes de arquitetura do `pnl` (`NeverSumModesArchitectureTest`, `PnlViewsArchitectureTest`,
  `ModeBoundaryArchitectureTest`); testes Jest do painel (10 arquivos) e do scanner (5); cenário de carga com testes
  próprios (`load-test-pnl-by-mode.test.mjs`).
- **Documentação**: cada classe da área cita a regra (BR, NFR, ADR) que implementa; o comportamento de lacuna
  (`unknown` vira NULL, nunca zero) está escrito no Javadoc e no SQL.

### Dívida técnica da área

- `EquityMarkingJob` escuta `MarketCollectionCompleted` na API, mas a coleta da CoinGecko publica o evento no worker;
  com a fonte real, a marcação só acontece pelo fallback de 60 s. O comportamento é correto, mas o disparo por evento
  não funciona na mainnet.
- O pool de agendamento é contado à mão por método `@Scheduled` e conferido pela `RuntimeSettingsGuard`; todo job novo
  muda o número, a guarda e os testes de configuração.
- `MarketDataQuery.window` está limitado pela retenção de 24 h das amostras; qualquer janela maior precisa de dado
  guardado em outro lugar.
- `PnlModeBlock.tsx` (951 linhas) continua o maior componente do web; o gráfico do painel entra perto dele.

## Riscos para o intent 261211-canvas-charts

1. **Série por conta é série por bot**: a conta PAPER é por bot; a série da pessoa é a soma dos bots PAPER, e uma hora
   em que um bot tem patrimônio desconhecido deixa a soma desconhecida (nunca zero, nunca a soma parcial como total).
2. **Patrimônio não é P&L**: o painel mostra resultado (realizado + não realizado − taxas); o patrimônio inclui o valor
   financiado. A série precisa definir qual dos dois desenha e manter a mesma conta da tela.
3. **Separação dos modos**: a série é só PAPER; um tipo novo em `pnl.api` ou em `ModePnlDtos` entra nas listas
   fechadas do `NeverSumModesArchitectureTest`, e nenhuma classe fora do `modeview` pode ver os dois modos.
4. **Tenant**: a rota e o job da série do patrimônio filtram por tenant e pessoa; a rota entra no registro de rotas
   com teste de outro tenant; o job valida o tenant da própria linha.
5. **Retenção e expurgo**: 31 dias de patrimônio por bot e 7 dias de preço por token pedem dois expurgos no modelo de
   `MarketHistoryCleanup`; volume estimado de preço: 24 × 7 × tokens do scanner (cerca de 8 400 linhas com 50 tokens
   da CoinGecko, mais com as fontes simuladas, 200 por fonte).
6. **Fornecedor**: a tabela horária de preço deve vir das amostras já coletadas; uma chamada de histórico à CoinGecko
   gastaria o orçamento de 250 por minuto e 450 000 por mês.
7. **Carga**: as rotas novas são leitura do servidor no P&L; uma implantação com elas pede um run verde do
   `load-test` do mesmo SHA, e acrescentar leituras ao `pnl-by-mode` muda os portões do cenário. Mudar
   `.github/workflows/load-test.yml` é com o fundador.
8. **Visual sob a CSP**: sem biblioteca de gráfico permitida e sem `style`, o gráfico é SVG próprio com classes do tema
   nos dois temas, com texto ao lado (cor nunca é o único sinal) e sem rolagem lateral em 360 px; os specs atuais leem
   `scanner-row-*`, `scanner-coverage-*`, `dashboard-mode-cards` e a estrutura das tabelas, que não podem mudar.

## Área dos frontends e da lista do scanner (2026-12-13)

Leitura do intent `261213-canvas-fidelity` no commit `200ed21`, só por leitura (nenhum teste executado). Os números de
testes são contagens de arquivos e de chamadas, não resultados.

### Testes

- **Jest**: 139 arquivos de teste no `apps/web/src` e 42 no `apps/admin/src`, com o piso de 80% de linhas em cada app.
  A maioria das telas é testada pelo catálogo (`messages.*`), então uma troca de texto no catálogo passa sozinha nesses
  testes; quebram os que escrevem o literal.
- **Ponta a ponta**: 29 pastas no `scripts/verify.sh`, 110 casos em 31 arquivos no commit de partida (medida da
  viabilidade, `playwright test --list`); o `team.md` registra 125 casos em 29 arquivos no `6dab7e7`, diferença não
  investigada nesta varredura. `zz-admin-default-filter` fica fora do `verify.sh`.
- **Capturas**: `apps/web/e2e-captures/captures.spec.ts` (W01 a W20 do web nos dois temas, A01 a A17 do admin só no
  tema claro), em 1280 e 360 px, nos três motores; confere que a página não rola para o lado em 360 px e o contorno de
  foco de um botão.
- **Backend da lista**: testes de unidade do parser, do cursor, do serviço e do controlador; testes de integração com
  Testcontainers (`ScannerListQueryIT`, `ScannerIT`, `ScannerListChange24hIT`, `ScannerRoutesIT`, `ScannerRateLimitIT`);
  contrato em `GuestOpenApiContractTest`; o cenário de carga `charts`.

### O que os specs de ponta a ponta leem e o canvas muda

| Spec | O que lê | O que muda com o canvas |
|---|---|---|
| `u1-walking-skeleton/smoke.spec.ts` | `scanner-holders-*` com "unknown" (l. 38); cabeçalhos da tabela com "24h" logo depois de "Price" e "Tendência" (l. 46-51); "unknown" na variação (l. 54) e na tendência (l. 65); dica `role="tooltip"` com "Horário:" | Holders sai da tabela; "Price" vira "Preço"; "unknown" vira "desconhecido" |
| `u1-walking-skeleton/keyboard.spec.ts` | h1 "Entrar" focado; `login-connect-phantom` em até 10 Tabs; primeiro `scanner-price-*[data-status]` em até 30 Tabs, com a dica visível e contorno de foco | painel do login, ícones do menu, busca e "Mais filtros" mudam a ordem e a contagem de Tabs |
| `u4-discovery/smoke.spec.ts` | `scanner-filter-minHolders` à vista (l. 72) e `minHolders=1` no endereço; `assessment-panel` aberto pela linha; título "Avaliação de X"; grupo "Intervalo" com `1h`, `4h`, `1D` e `aria-pressed` | o filtro vai para "Mais filtros"; o detalhe fica fixo; o canvas tem também 5m (a decisão do `261211-canvas-charts` mantém 1h/4h/1D) |
| `u5-bots-decision/smoke.spec.ts` | `bots-title` com "Meus bots"; `wizard-step` "Etapa 2 de 5: Estratégia e tokens" … "Etapa 5 de 5: Início" | título "Bots PAPER"; etapas do canvas (1 Estratégia, 2 Seleção de tokens, 3 Saldo virtual, 4 Limites, 5 Revisão) |
| `zz-discovery-paper/discovery-paper.spec.ts` | "Etapa 2/3 de 5 …"; tabela do último ciclo sem "unknown" e com os cabeçalhos "Token", "Liquidez (US$)", "Volume 24 h (US$)", "Holders (holders)", "Idade (minutos)", "Risco (de 0 a 100)" | etapas; colunas do canvas (Token, Liquidez, Holders, Decisão) |
| `zz-paper-real-unico/paper-real-unico.spec.ts` (20 casos) | "Meus bots" (2×), "Resultados por modo · desde o início", `bot-create-step` "Etapa 1 de 5: Modo e nome", `bot-create-submit` "Criar rascunho simulado", "Etapa 2 de 5: Estratégia e tokens", coluna "Origem" | título, cartões do painel, etapas e botão |
| `zz-pnl-chart/pnl-chart.spec.ts` (4) | o cartão abre com `1D` em `aria-pressed="true"` e o nome "Gráfico do P&L PAPER simulado, 1 dia, …" | o canvas abre em 7D |
| `u3-identity-access/smoke.spec.ts` | `invite-connect-reason` com "Marque os dois aceites"; `account-real-mode` "Modo REAL: indisponível no beta" | caixas do convite (se mudarem); Conta do canvas sem essa linha |
| `zz-u2-screen-width` (9) | `/novo-aceite` com o resumo e as duas caixas; largura de 360 px de cada tela | só se as caixas mudarem; toda tela nova continua sem rolagem lateral |
| `u9-dashboard/smoke.spec.ts` | `dashboard-title` "Painel"; `dashboard-bots-card` com "MODO PAPER (simulado)"; `dashboard-mode-cards` com "Resultado simulado"; `app-wallet-badge` | o h1 sobe ao topo (o texto continua); o cartão de bots vira "Seus bots" |
| `u7-ledger-pnl/smoke.spec.ts` | `pnl-title` "Resultado"; `pnl-paper-section` "Ver por token"; "MODO PAPER (simulado)" no ledger | layout do P&L do canvas |
| Admin: `u4-admin-width`, `u8-admin-feedback`, `zz-admin-default-filter` | link "Estado" focado no Sheet; "REVOGADO"; "Kill switch ACIONADO"; região "Histórico das versões do filtro padrão" | não mudam com o canvas |

### O que os testes Jest leem e o canvas muda (literais, não pelo catálogo)

- "MemeTrade Analytics": `components/shell/TopBar.test.tsx`, `features/legal/LegalPage.test.tsx`,
  `features/reacceptance/ReacceptanceScreen.test.tsx`.
- "◆": `components/shell/AppShell.test.tsx`, `components/ui/badge-alert.test.tsx`, `features/real/components/base.test.tsx`,
  `features/real/real-look.test.tsx`; no admin, `components/ui/badge-alert.test.tsx` e `features/real/real-admin.test.tsx`.
- "Bots PAPER": `AppShell.test.tsx`, `TopBar.test.tsx`, `components/ui/layout-parts.test.tsx`,
  `features/dashboard/DashboardScreen.test.tsx`, `PnlChartCard.test.tsx`, `features/scanner/ScannerScreen.test.tsx` e o
  `layout-parts.test.tsx` do admin.
- "Holders": `AppShell.test.tsx`, `features/auth/origin.test.ts`, `features/bots/BotFilterPanel.test.tsx`,
  `LastCycleTokens.test.tsx`, `SelectionStep.test.tsx`, `features/scanner/filters.test.ts`, `ScannerScreen.test.tsx`.
- "unknown" numa asserção de texto: `features/scanner/AssessmentPanel.test.tsx`, `cells.test.tsx`,
  `token-price-detail.test.tsx`, entre outros (a viabilidade contou 10 arquivos do web e 2 do admin, contando
  expressões regulares); no admin, `components/screen-classes.test.ts` confere a classe `text-unknown italic`.
- `'1D'`: 8 arquivos do web (`PeriodToggle`, `pnl-chart-view`, `PnlChartCard`, `price-chart-view`,
  `token-price-detail`, `useTokenPriceHistory`, `pnl-routes`, `token-price-history-routes`); só o do painel muda se o
  gráfico abrir em 7D.
- "Meus bots", "Modo e nome", "Estratégia e tokens": 2 arquivos cada; "Lista de tokens": `layout-parts.test.tsx` dos
  dois apps; "Conectar Phantom" e o Tab do h1 ao botão: `features/auth/LoginScreen.test.tsx` (l. 155-160);
  "Modo REAL: indisponível no beta": 1 arquivo; "Ativa" (liberação do REAL): 1 arquivo do admin.
- Pesos das fontes: `app/layout.test.tsx` dos dois apps confere Plus Jakarta Sans 400/600/700 e JetBrains Mono 400/600;
  `app/font-guard.test.ts` do web confere a lista fechada dos 5 WOFF2 e a cópia do admin.

### Testes de guarda que o intent alcança

- `content/prohibited-terms.test.ts`: varre `messages` (o catálogo principal e os três catálogos que ele importa) e o
  texto dos termos da API. Não varre `features/real/messages.ts`, `legal`, `reacceptance`, `bots/mode-messages.ts`,
  `close-messages.ts`, `deletion-messages.ts`, `pnl/mode-messages.ts` nem o catálogo do admin.
- `features/real/real-lint.test.ts` (dos dois apps): lista fechada das dependências de produção, `style` proibido em
  todo `src`, `dangerouslySetInnerHTML` proibido na moldura e no kit, nenhuma `NEXT_PUBLIC_*`.
- `features/dashboard/lint-rules.test.ts`: proíbe `Number(`, `parseFloat(` e mais unário no painel e no P&L, e
  `EventSource` em todo o app; um cartão "Do scanner" no painel cai nessa regra.
- `scripts/guest-bundle-test.mjs`: nada do admin no bundle do convidado (roda depois do `next build`).
- `app/theme.test.ts` (web) e `lib/theme/parity.test.ts` (admin): o tema dos dois apps só difere nas linhas `admin_*`;
  o kit do admin existe no web; uma variável nova de tema entra nos dois arquivos.
- `app/styles-guard.test.ts`: `globals.css` só com as importações e o `@apply` da camada `base`; nenhuma classe antiga
  do `legacy.css`.
- `lib/theme/theme-script-guard.test.ts`: só o script do tema usa `dangerouslySetInnerHTML`.

### Dívida técnica da área

- **Catálogos fora da varredura de termos proibidos**: sete catálogos do web e todo o admin ficam fora do
  `prohibited-terms.test.ts`; um texto novo do canvas escrito neles não é conferido.
- **Textos fora de catálogo**: `aria-label="Paginação"` (`ScannerScreen.tsx:443`) e `aria-label="Carteiras
  disponíveis"` (`LoginScreen.tsx:101`).
- **Tipo da lista escrito à mão**: `ScannerFilters` e `listQuery` (`guest-api.ts`) não vêm do `schema.d.ts`; um
  parâmetro novo precisa ser escrito nos dois lados.
- **Classes de título duplicadas**: o h1 do scanner tem as classes na própria tela (peso 700) e as outras telas usam
  `pageTitleClasses` (peso 600); um h1 único no topo resolveria a diferença.
- **Capturas do admin só no claro**: o comentário de `captures.spec.ts` diz que o admin ganharia o script do tema na U4;
  ele já tem, mas `themesOf` ainda devolve só o tema claro para o admin.
- **Diferença na base de casos do `verify.sh`**: 110 casos medidos contra 125 registrados no `team.md`.

### Riscos para o intent `261213-canvas-fidelity`

- **Volume de testes ajustados**: cerca de 9 a 11 arquivos de spec e 25 a 35 arquivos Jest com literais ou estrutura
  que mudam (estimativa da viabilidade, confirmada pelas listas acima); cada ajuste precisa conferir o mesmo
  comportamento.
- **Ordem do Tab**: o `keyboard.spec.ts` e o `LoginScreen.test.tsx` medem caminhos de teclado que a moldura e o login
  novos mudam.
- **Busca no servidor**: muda a rota da lista (parser, contrato gerado, tipos do web, testes de contrato e de rota) e
  aciona o portão do `load-test` para publicar; o cenário `charts` não mede uma lista com busca. Uma busca por tecla
  gastaria o limite de 60 leituras por minuto do grupo `scanner`.
- **Cursor**: um termo de busca fora do `filtersDigest` deixaria um cursor de uma busca continuar outra.
- **Captura do detalhe**: nenhuma captura mostra o painel de detalhe aberto nem a entrada do admin.
- **Caixas de aceite**: o convite e o novo aceite do canvas mudam o que a pessoa declara (decisão jurídica), e o
  `u3-identity-access` e o `zz-u2-screen-width` leem as caixas de hoje.

## Área do `apps/web` e a fidelidade ao canvas (2026-12-16)

Releitura no commit `6d0ecfc`, só por leitura (nenhum teste rodado). Os valores do canvas vêm do mapa de telas do
intent (`ideation/rough-mockups/wireframes.md`).

### Testes

- Jest: 150 arquivos de teste ao lado do código (30.315 linhas) para 244 arquivos de produção (34.046 linhas); piso de
  80% de linhas (`coverageThreshold.global.lines`), com exclusões fixas (`schema.d.ts`, `*.config.*`, `app/layout.tsx`,
  `*.d.ts`). 39 arquivos conferem classes com `toHaveClass`.
- Playwright: 34 specs em 32 pastas, 113 casos; `verify.sh` roda 31 pastas (fica fora `e2e/runner`). Os specs leem
  `data-testid`, papéis, nomes acessíveis e textos (cerca de 250 linhas com asserção ou busca por texto); de estilo
  calculado só leem `outlineStyle`, `overflow` do `body`, `display` e `color-scheme`, mais a largura de rolagem em 320 e
  360 px. Nenhuma comparação de imagem.
- Capturas: `e2e-captures/` (854 linhas no spec) fotografa cada tela do web nos dois temas, em 1280 e 360 px, nos três
  motores; confere tela pronta, largura e contorno de foco; fica fora do `verify.sh`.

### Diferenças entre o código e os valores comuns do canvas

| Item | Código hoje | Canvas (mapa de telas) |
|---|---|---|
| Link de texto | Regra base `a`: `text-primary underline underline-offset-4` (`#3b5bfd` / `#6f86ff`); `text-link` só em 3 links | Cor própria de link (`#3047D9` / `#A9B8FF`), sublinhado, mais escuro no hover |
| Link com aparência de botão | `buttonVariants` sem `no-underline`: sai sublinhado pela regra base | Nunca sublinhado |
| Botão principal | 600 em todas as variantes | Principal 700; secundário 600 |
| Parágrafos, listas e tabelas | `my-4`; listas com `pl-10` e marcadores; `dd` com `ml-10` | Sem margens nem recuos de navegador |
| Negrito | `strong`, `b` e `th` em 700 | Peso da prancheta |
| `fieldset` | Borda, raio e `px-4 py-3`; `fieldset label` com `ml-2` | Grupos em cartões de opção, sem a moldura do navegador |
| h1 fora da moldura | `pageTitleClasses` 24/600 | 700 (Entrar 28, Termos 36, demais 24) |
| h2 de cartão | `sectionTitleClasses` e `CardTitle` 18/600 | 17/700 |
| Rótulo de campo | `Label` 14/500 (cai no 400, sem arquivo 500) | 13/600 |
| Campo | 44 px, raio 12, `text-sm` (14 px) | 44 px, raio 12, 15 px |
| Cabeçalho de tabela | 12/600 sem maiúsculas (`plainTableClasses`: 500) | 12/600 em maiúsculas com 0,04em (scanner sem maiúsculas) |
| Cartão | Raio 20, borda 1 px, `p-5 md:p-6`, sem sombra | Raio 20 (24 na entrada e no convite), 24 px (28 nos formulários); sombra só na entrada e nos diálogos |
| Aviso | `noticeClasses`/`Alert`: raio 20 com faixa lateral de 4 px | Raio 14 |
| Sombra | Nenhuma variável; `shadow-lg` do Tailwind no `Dialog`/`Sheet` | Entrada `0 12px 32px` a 6%; diálogos `0 24px 48px` a 14% |
| Conteúdo | `max-w-[75rem]` (1200 px), `px-8 py-8` | 1180 px, 28/32/48 (880 nos formulários, 960 na conta) |
| Topo | `min-h-16` (64 px) | 73 px |
| Fonte dos textos | Plus Jakarta Sans 400, 600, 700 | 400, 500, 600, 700 |

### Testes de guarda que o intent alcança

- `app/styles-guard.test.ts`: exige que a camada `base` tenha os seletores `h2`, `h3`, `a`, `fieldset` e
  `fieldset label`; tirar essas regras muda o teste (decisão registrada).
- `app/theme.test.ts`: paridade linha a linha com o tema do admin (5 linhas aceitas), cores soltas proibidas (inclusive
  `shadow-black` e `shadow-[…]`), valores fixos do canvas e contraste nas duas paletas.
- `app/font-guard.test.ts` e `app/layout.test.tsx`: lista fechada de seis WOFF2, teto de 107.520 bytes (hoje 101.108),
  pasta de fontes do admin igual, pesos esperados no layout.
- `apps/admin/src/lib/theme/parity.test.ts`: kit do admin igual ao do web, byte a byte.
- Testes do kit (`layout-parts`, `button`, `fields`, `badge-alert`, `page-heading`, `nav-item`, `overlays`) e da
  moldura (`AppShell`, `TopBar`, `SiteFooter`, `h1-guard`).
- Segurança e textos: `real-lint.test.ts` (lista fechada de dependências), `prohibited-terms.test.ts`,
  `lint-rules.test.ts`, `theme-script-guard.test.ts`, `guest-bundle-test.mjs`.

### Dívida técnica da área

- A camada `base` do `globals.css` dá visual a elementos sem classe, e o kit conta com ela (o `buttonVariants` não
  desliga o sublinhado). É a causa 3 da declaração do intent.
- Duas famílias de classes de cartão e de largura (kit e `real-classes.ts`) e dois jeitos de título (o `PageHeading`
  da moldura e o `pageTitleClasses` das telas sem sessão).
- `font-medium` em 29 lugares sem o arquivo 500 da fonte dos textos.
- 6 `eslint-disable-next-line react-hooks/exhaustive-deps`; nenhum TODO, FIXME ou HACK.
- Componentes grandes: `BotDetail.tsx` (1.118 linhas), `PnlModeBlock.tsx` (1.000), `BotWizard.tsx` (771),
  `BotList.tsx` (697), `ScannerScreen.tsx` (587).

### Riscos para o intent `261216-web-canvas-fidelity`

- **Mudança em cascata**: tirar as regras de base muda todas as 20 rotas de uma vez (cerca de 500 linhas com elementos `p`, `ul`, `dl`,
  `table`, `strong` e `fieldset` no código de produção dependem delas em algum grau).
- **Paridade com o admin**: variável nova no `theme.css`, arquivo de fonte novo ou mudança num arquivo do kit também
  muda arquivos do `apps/admin` (sem mudar o visual dele) ou exige mudar os testes de paridade; variante só do app cabe
  num arquivo novo só do web em `components/ui`.
- **Teto das fontes**: a Plus Jakarta Sans 500 (cerca de 12 KB) passa do teto de 107.520 bytes do `font-guard`.
- **Testes de classe**: 39 arquivos Jest conferem classes; a troca do kit muda esses testes, sem apagar caso.
- **Textos**: as trocas de texto do canvas alcançam os specs que leem texto; a contagem de casos é feita contra o
  commit de partida.
- **Capturas por parte**: a suíte não tem filtro por tela; o filtro é código novo na suíte, e o `captures.yml` é do
  fundador.
- **Estruturas novas**: o cartão "Seus bots" do painel é uma lista com links de texto, e a prancheta Main pede uma
  tabela com o botão "Novo bot"; os `data-testid` `dashboard-bots-*` e `dashboard-*-link` precisam ficar.

## Área dos textos legais e da privacidade (2026-12-20)

### Testes

- O catálogo tem testes que leem as pastas reais e valem para toda versão nova: âncoras obrigatórias da política
  (`dados-que-tratamos-e-finalidade`, `base-legal`, `retencao`, `compartilhamento`, `seus-direitos-e-como-pedir`,
  `encarregado-de-dados`, `local-de-armazenamento-e-transferencia-internacional`, `nao-usamos-rastreamento`), as
  palavras "paper" e "simulad" na política e "paper" no resumo dela, resumos de 5 a 7 tópicos, os prazos "12 meses",
  "180 dias", "30 dias" e "24 horas" na tabela, termos proibidos em todos os textos (`LegalTextContentTest`,
  `TermsProhibitedTermsTest`) e a tabela igual ao `RetentionCatalog` (`RetentionConformanceTest`).
- Testes de ativação, novo aceite e rotas do REAL citam a v3 pelo nome e usam relógio fixo.
- Os apps têm testes Jest das páginas legais e do novo aceite com dados de exemplo (`fixtures.ts`), sem o texto real.

### Dívida técnica da área

- A faixa `paperNotice` ("todas as operações do beta são simuladas e nenhuma usa dinheiro real") aparece sempre nas
  páginas legais dos dois apps, também com a v3, que descreve o REAL.
- A marca dos textos e das páginas legais é "MemeTrade Analytics"; a moldura do app usa "MemeTrade".
- A v1, vigente de reserva quando a v3 não é publicável, ainda diz "Versão provisória, pendente de revisão jurídica".
- A revisão da v3 está registrada de forma genérica ("Assessoria jurídica do projeto"), por escolha do responsável.

### Riscos para o intent `261221-textos-legais`

- **Volta à v1 em produção**: com `MEMETRADE_LEGAL_REQUIRE_PUBLISHABLE=true` e algum campo de implantação vazio, a v3
  ou a v4 é ignorada e a API serve a v1 provisória. Os três campos precisam estar no Terraform antes da publicação.
- **Ativação**: a v4 só vale com `legalReviewedAt`, `legalReviewedBy` e `effectiveAt` já vencido; antes da data, a v3
  continua vigente.
- **Tabela de retenção**: copiar as 22 linhas do catálogo sem mudar o texto, ou mudar código e texto juntos.
- **Títulos obrigatórios**: renomear um título da política muda a âncora e quebra o `LegalTextContentTest`.
- **Novo aceite**: publicar a v4 bloqueia todo convidado até o novo aceite (menos carteira do bot, saque, Conta,
  pedidos de titular e documentos legais); antes dos convites, só a conta do fundador e a do smoke são afetadas (o
  `SmokeAccountSeeder` aceita a versão vigente sozinho).
- **Verdade dos textos**: a v3 não cita o `localStorage` do tema nem o `sessionStorage` do convite, não diz que o
  feedback é apagado na hora da anonimização, não nomeia os operadores, não traz controlador, foro, idade mínima nem a
  lista completa de direitos, e não há tipo de pedido de portabilidade.

## Área da superfície pública, dos convites e da borda (2026-12-21)

### Avaliação rápida

| Critério | Nota | Evidência |
|---|---|---|
| Clareza dos nomes | boa | `LegalDocumentsRateLimitFilter`, `ClientIpResolver`, `InviteCodes`, `ADMIN_NAV_ITEMS` |
| Tamanho das funções | boa | filtros com `shouldNotFilter` e `doFilterInternal` curtos; `AdminInviteController` é longo só pelas anotações do OpenAPI |
| Tratamento de erros | boa | `ProblemWriter` em todo filtro; a trava de novo aceite falha fechada com 503; logs sem IP nem corpo |
| Presença de testes | boa | `GuestCorsPolicyTest`, `LegalDocumentsRateLimiterTest`/`IT`, `AdminInviteRouteIT`, `InvitesPage.test.tsx`, `middleware.test.ts` dos dois apps, guardas de tema e paridade |
| Duplicação | razoável | o runtime do tema, `utils.ts` e o kit são cópias entre os apps, de propósito, travadas por `parity.test.ts` |
| Código morto | boa | nenhum bloco comentado na área |

### Testes de guarda que o intent alcança

- `RouteRegistryTest`: toda rota dos dois OpenAPI precisa estar em `tenancy/route-registry.yml`; `ADMIN` e `CLIENT`
  exigem `negativeTest`.
- `RetentionConformanceTest` e `PrivacyRetentionConformanceTest`: catálogo, declarações dos expurgos, lista pendente e
  `retention.tsv` de v2, v3 e v4 iguais linha a linha.
- `RetentionEnforcerDeclarationTest` e os `RuntimeSettingsGuard*Test` (o pool de agendamento conta cada `@Scheduled`
  da API).
- `MigrationNNNNIT`: contagem de changesets por arquivo.
- `GuestCorsPolicyTest`: as políticas de CORS e a ordem dos padrões.
- `theme-script-guard.test.ts`, `parity.test.ts`, `theme.test.ts`, `font-guard.test.ts`, `styles-guard.test.ts`:
  qualquer arquivo copiado entre os apps ou para um terceiro lugar.
- `prohibited-terms.test.ts` dos dois apps: só varre os catálogos dos dois apps; um terceiro app não entra sozinho.
- `WorkflowsTest`: permissões mínimas e ações por SHA em todo workflow; um job novo do site é do responsável.

### Dívida técnica da área

- `IdempotencyKeyFilter` compara a URI crua com a lista de isentos, enquanto os outros filtros usam
  `RequestPaths.normalized`.
- Os limitadores por IP guardam os contadores na memória de cada tarefa da API; com mais de uma tarefa, o limite real
  por IP é o limite vezes o número de tarefas.
- O admin mantém `style-src 'unsafe-inline'` (R-07 aceito).
- `infra/terraform/environments/devnet.tfvars.example` continua no repositório, embora não exista devnet.
- O certificado e o DNS ficam fora do Terraform (variável `certificate_arn`), então nada no código prova que o
  certificado cobre um host novo.

### Riscos para o intent `261221-site-comercial`

- **Imutabilidade dos textos**: `terms/v4/version.properties` diz que um texto novo é uma pasta nova, e a memória do
  projeto registra o v4 aprovado na íntegra pelo advogado em 2026-12-21. Pôr a finalidade "pedido de convite" e o
  prazo de 90 dias no v4 contradiz essa regra e reabre a aprovação; um v5 exige novo aceite de todos. E a linha nova
  do `RetentionCatalog` precisa aparecer também no `retention.tsv` de v2 e v3, que são não legacy.
- **"Não usamos rastreamento"**: a seção do v4 diz que não há ferramentas de análise; a contagem própria de visitas,
  mesmo sem cookie e sem IP gravado, precisa ser descrita no texto para não contradizê-lo.
- **Chave de idempotência**: um `POST` público hoje exige `Idempotency-Key`; um beacon por `navigator.sendBeacon` não
  manda cabeçalho próprio, e o mecanismo comum não tem escopo anônimo.
- **Convite sem e-mail e sem envio**: emitir um convite a partir da lista de espera exige escolher um tenant ativo e
  enviar o link à mão; o convite não guarda o e-mail do pedido, então "apagar o pedido quando o convite é emitido"
  depende de um vínculo novo.
- **Formulário do canvas**: só o campo de e-mail, sem aviso de privacidade nem link para a política ao lado; os links
  "Entrar" e legais estão em aberto.
- **Tema em outra origem**: a escolha de tema do app (`localStorage`, chave `memetrade.theme`) não vale no domínio
  raiz, e vice-versa.
- **CI e Dependabot**: não há job nem diretório do Dependabot para um terceiro app web; os arquivos de
  `.github/workflows/` são só do responsável.
- **Nome da tela**: `/pedidos` do admin já são os pedidos de titular; a lista de espera precisa de rota e rótulo
  próprios.

Em 2026-12-29 esse intent está construído: os textos ganharam uma v5, a lista de espera tem a tela `/lista-de-espera` e
o convite continua sem guardar o e-mail.

## Área da entrada, da conta e do cadastro (2026-12-29)

### Avaliação rápida

| Critério | Nota | Evidência |
|---|---|---|
| Clareza dos nomes | boa | `InviteAccountCreation`, `TermsReacceptanceFilter`, `PersonDataPort`, `RealTermsRoutes` |
| Tamanho das funções | razoável | `InviteScreen.tsx` tem 552 linhas e sete estados; `AnonymizationService` concentra a ordem inteira da exclusão |
| Tratamento de erros | boa | uma recusa auditada por tentativa de login; corrida da carteira vira recusa própria; erro de campo sem o valor |
| Presença de testes | boa | `InviteVerificationIT`, `InviteConcurrencyIT`, `AuthVerifyIT`, `TermsReacceptanceRoutesIT`, `AnonymizationNoWalletLeftIT`, `InviteScreen.test.tsx` |
| Duplicação | razoável | a resposta fixa de exclusão está na API e no catálogo do admin |
| Código morto | razoável | o estado `DISABLED` é lido em todo lugar e nunca gravado |

### Dívida técnica da área

- **Bloqueio pela metade**: `DISABLED` existe no banco, no login e na sessão, mas nenhuma rota o grava, e os dados da
  pessoa o mostram como conta ativa.
- **Máscara e auditoria só para carteiras**: a máscara de log procura só Base58, e `AuditEventValidator` recusa segredos e
  carteiras inteiras. Um CPF, um e-mail ou um nome passaria pelos dois.
- **Normalização de e-mail num módulo só**: `EmailAddress` pertence à `waitlist`.
- **Contas de teste em três lugares**: semeadores do perfil `test`, ajudantes dos testes da API e SQL solto nos specs e
  nos cenários de carga. Um campo obrigatório novo na conta precisa mudar todos.

### Riscos para o intent `261229-cadastro-usuario`

- **Bloqueio contra saque**: usar `DISABLED` para bloquear corta a sessão e, com ela, o saque do REAL, que o projeto exige
  sempre disponível.
- **E-mail do convite**: não há de onde tirar o e-mail, os convites já emitidos não o têm, e guardá-lo muda a política,
  que hoje promete apagar o pedido quando ele vira convite.
- **CPF único e cifrado**: a cifra não permite índice único; é preciso um HMAC do CPF com chave própria. Um hash sem chave
  se quebra por tentativa. Trocar essas chaves exige recifrar os dados, ao contrário dos segredos de hoje.
- **Cópias do dado**: resumo de acesso em JSON puro por 12 meses, registro de idempotência por 24 horas e backups do RDS
  por 7 dias.
- **Mensagem que revela**: "CPF já cadastrado" confirma a terceiros que a pessoa usa o produto.
- **Novo aceite e cadastro juntos**: são duas travas na mesma entrada; a ordem entre elas e as rotas liberadas de cada
  uma precisam ser uma decisão só.
- **Testes de ponta a ponta**: quase todos entram com a conta do smoke. Sem cadastro no semeador, todos param na trava
  nova.
- **Dados perdidos no formulário**: como o CPF não pode ficar no navegador, recarregar a página ou sair para instalar a
  carteira apaga o que foi digitado.
- **Sem prancheta**: o canvas não tem o formulário, o "completar cadastro" nem a tela de usuários do admin. O título
  "Seus dados" já é usado na Conta com outro conteúdo.
