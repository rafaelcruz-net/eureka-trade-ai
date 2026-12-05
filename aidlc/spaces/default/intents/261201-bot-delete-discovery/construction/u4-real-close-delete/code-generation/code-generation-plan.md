# Plano de geração de código — U4 `u4-real-close-delete`

## Summary

- Builds: encerramento das posições de um bot REAL parado, com uma venda `CLOSE_REQUEST` por token, que passa com o kill switch e tem idempotência, espera limitada e concessão por item; exclusão de bot REAL sem posição, sem pedido aberto e sem ordem em andamento; telas M5 e M6 REAL; flag nova desligada por padrão
- Touches: `apps/api` (módulos `bots`, `realexecution`, `riskcontrol`, `botwallet`, `pnl`, migração 0034, `RuntimeSettingsGuard`, ArchUnit), `openapi-guest.yaml`, `apps/web/src/features/bots/`, `apps/web/e2e/zz-real-close-delete/`, `infra/terraform/` (flag, pools, `db.t4g.small`, testes), `docker-compose.yml`, `infra/docker-compose.real.yml`, `scripts/load/real*.mjs`, `docs/runbooks/real-close-request.md`
- Tests: cerca de 100 testes; unidade e integração no backend (JUnit, Testcontainers, ArchUnit), Jest nas telas, 1 spec Playwright, testes do Terraform e `node:test` do cenário `real`; testes antes do código nos estados e na idempotência das ordens `CLOSE_REQUEST`, nas travas e nos cancelamentos e nas regras de exclusão REAL

Conversa: português (Brasil). Data: 2026-12-04. Estratégia `Standard`, escopo `feature` (piso de 80% de linhas), projeto brownfield.

## Testing Contract

```json
{
  "version": 1,
  "methodology": "custom",
  "source": "team",
  "ordering": "No núcleo financeiro (limites de risco, ledger, P&L e deduplicação), na lógica de dados pessoais (anonimização, exclusão, novo aceite dos termos e expurgos) e na lógica da carteira do bot, do saque e da política de assinatura do TxSigner (inclusive os estados e a idempotência das ordens REAL), na seleção de tokens da descoberta automática e nas regras de exclusão do bot (REAL só parado e sem posição aberta, recusa com fechamento pendente e apagamento de verdade só do rascunho que nunca operou) escrevemos os testes antes do código a partir da regra de negócio, e em todas as demais camadas implementamos cada camada testável e, em seguida, escrevemos e executamos os testes dessa camada.",
  "scope": "feature",
  "test_strategy": "standard",
  "project_type": "brownfield",
  "applicable_notes": [
    {
      "layer": "org",
      "text": "We treat tests as a first-class deliverable in every Bolt. The specific\nmethodology (TDD, BDD, ATDD, or classic test-after) is affirmed at\npractices-discovery and recorded in `team.md` under this heading with explicit\n`Methodology` and `Ordering` fields; Code Generation resolves those fields\nindependently from coverage, tooling, and scope notes.\n\nWhen no posture has been affirmed, our default per scope is:\n- **Methodology**: test-after\n- **Ordering**: implement each applicable testable layer, then write and run\n  that layer's tests.\n- `mvp`, `enterprise`, `feature`, `infra`, `classic` add an 80% line-coverage\n  floor and CI execution before merge.\n- `bugfix`, `security-patch` add a targeted regression for the specific\n  bug/vulnerability and require the existing suite to remain green.\n- `express` uses the Minimal strategy: requirement-driven unit tests (one per\n  requirement, with a happy-path floor per component); existing tests remain\n  green.\n- `poc`, `refactor`, `workshop` add no extra new-test floor and require the\n  existing suite to remain green.\n\nThe active `Test Strategy` still applies in every scope and determines test\nvolume/types. Scope floors are additive; they never reduce or replace the\nselected strategy.\n\nBuild and Test verifies defined coverage floors and affirmed quality targets;\nthey may not be weakened to make a step pass.\n\nAffirm a stricter posture in `team.md` if the team commits to one."
    },
    {
      "layer": "team",
      "text": "- **Methodology**: custom\n- **Ordering**: No núcleo financeiro (limites de risco, ledger, P&L e deduplicação), na lógica de dados pessoais (anonimização, exclusão, novo aceite dos termos e expurgos) e na lógica da carteira do bot, do saque e da política de assinatura do TxSigner (inclusive os estados e a idempotência das ordens REAL), na seleção de tokens da descoberta automática e nas regras de exclusão do bot (REAL só parado e sem posição aberta, recusa com fechamento pendente e apagamento de verdade só do rascunho que nunca operou) escrevemos os testes antes do código a partir da regra de negócio, e em todas as demais camadas implementamos cada camada testável e, em seguida, escrevemos e executamos os testes dessa camada.\n- **Methodology evidence**: decisão do responsável do projeto na entrevista\n  (Q10, opção A). TDD no núcleo financeiro porque código gerado com IA tende a\n  passar em testes escritos depois sobre o próprio código; com o teste escrito\n  antes, ele valida o requisito e não a implementação. Test-after no restante\n  (UI, adaptadores, configuração) mantém o ritmo de um desenvolvedor solo. No\n  intent `261109-termos-lgpd` (Q5, opção A), a ordem de testes antes do código\n  foi estendida à lógica de dados pessoais. No intent `261113-trading-real-bot`,\n  o NFR8 estendeu a ordem à lógica de carteira e saque, e o plano de Bolts pediu\n  os testes de ataque da política do TxSigner (B1) e os de estados e\n  idempotência da execução REAL (B4) antes do código. No intent\n  `261121-paper-real-unico`, o P&L REAL por bot (custo médio por bot e rateio\n  das vendas sem bot) já está dentro de \"P&L\" no núcleo financeiro, e os\n  cenários são escritos antes do código (CT-15 do registro de restrições). O\n  intent `261201-mainnet-beta-launch` (escopo `infra`) não muda a metodologia: a\n  decisão de não ter devnet muda onde a implantação é provada, não como os\n  testes são escritos. No intent `261201-bot-delete-discovery` (Q2, opção A), a\n  ordem de testes antes do código foi estendida à seleção de tokens da descoberta\n  automática, porque ela decide sozinha o que um bot REAL compra (risco R1,\n  aceito pelo fundador), e às regras de exclusão do bot, que protegem o\n  histórico financeiro.\n- **Volume de testes**: o volume do projeto continua `Comprehensive`; cada intent\n  segue a Test Strategy que o próprio estado registra (o intent\n  `261121-paper-real-unico` registra `Standard`; o `261201-mainnet-beta-launch`\n  e o `261201-bot-delete-discovery` também registram `Standard`) [Q8]. O piso\n  de cobertura abaixo é somado à estratégia e nunca a substitui.\n- **Piso de cobertura**: 80% de cobertura de linhas, medido separadamente no\n  backend (JaCoCo, unitários e integração mesclados), no TxSigner (JaCoCo) e em\n  cada app web (Jest, `coverageThreshold.global.lines = 80`). As exclusões ficam\n  listadas na configuração da ferramenta, nunca decididas na hora. A ferramenta\n  falha o build abaixo do piso. O piso não pode ser reduzido para fazer uma etapa\n  passar.\n- **Testes obrigatórios por risco**: toda mudança que toque essas áreas inclui ou\n  mantém verdes os testes de:\n  - isolamento entre contas (tenants), inclusive acesso a recurso de outra conta\n    por ID (devolve 403 ou 404 e nunca o dado) e tarefas em segundo plano que\n    também validam o tenant;\n  - separação entre REAL e PAPER (saldo, ordens, ledger, posições e P&L),\n    inclusive na visão única: cada bloco e cada total por modo mostram só o\n    próprio modo, e os modos nunca são somados [Q8];\n  - deduplicação por chave de idempotência;\n  - violação de limites autorizados e controles de risco;\n  - dado de mercado ausente vira `unknown`, nunca zero;\n  - pausa do bot impede novas operações;\n  - ledger sem edição: UPDATE ou DELETE em lançamento falha e a correção só\n    acontece por lançamento compensatório;\n  - P&L com cenários determinísticos de resultado conhecido, em aritmética\n    decimal e unidades de token;\n  - REAL desligado por padrão: com a configuração padrão (API, worker e\n    TxSigner), nenhuma carteira do bot é criada, nenhum caminho assina ou envia\n    transação e nenhuma assinatura é pedida ao KMS;\n  - login sem reutilização de assinatura: nonce reutilizado ou assinatura\n    expirada são rejeitados, e a assinatura de login não serve para autorizar\n    trading;\n  - a anonimização não deixa o endereço da carteira em nenhuma tabela nem log\n    consultável;\n  - a versão nova dos termos exige novo aceite antes de qualquer outra rota,\n    **exceto** a leitura da carteira do bot (`GET /api/v1/real/bot-wallet`) e as\n    rotas de saque (`/api/v1/real/bot-wallet/withdrawals` e\n    `/api/v1/real/bot-wallet/withdrawals/{withdrawalId}`), que continuam\n    disponíveis sem o novo aceite para o usuário sempre poder tirar o próprio\n    dinheiro; o teste cobre as duas metades: as rotas da exceção respondem sem o\n    novo aceite e todas as demais respondem `403 TERMS_REACCEPTANCE_REQUIRED`;\n  - saque só para a carteira principal registrada: qualquer outro destino é\n    recusado pela API e pelo TxSigner, e o saque continua disponível com o kill\n    switch acionado, com o REAL desligado e sem a liberação vigente;\n  - a política de conteúdo do TxSigner (ADR-004) recusa toda transação fora da\n    lista: programa fora da lista, assinante ou pagador diferente da carteira do\n    bot, destino fora da carteira do bot ou da carteira principal, saída mínima\n    abaixo da cotação menos a derrapagem, troca de autoridade, fechamento de\n    conta para terceiros e valor acima do teto autorizado; cada recusa registra o\n    motivo;\n  - uma única transação por ordem REAL: repetir a ordem com a mesma\n    `Idempotency-Key`, reprocessar a decisão da fila ou repetir depois de uma\n    ordem ambígua nunca gera segunda transação;\n  - excluir um bot nunca altera nem apaga lançamento do ledger PAPER ou REAL, e o\n    bot excluído continua nas linhas de P&L do próprio modo\n    [Q3, 261201-bot-delete-discovery];\n  - só o rascunho que nunca operou é apagado de verdade; qualquer outro bot é só\n    marcado como excluído;\n  - bot REAL só é excluído parado e sem posição aberta; nos demais estados a\n    exclusão é recusada com erro de domínio auditado;\n  - bot excluído não roda ciclo nem gera ordem;\n  - excluir, desfazer ou listar um bot de outra conta responde 404 e nunca o\n    dado;\n  - a descoberta automática nunca escolhe token com campo do filtro `unknown` e\n    nunca passa de 10 tokens por ciclo, no PAPER e no REAL;\n  - a mudança do filtro padrão é auditada e só o papel ADMIN consegue fazê-la.\n- **Defeitos**: todo defeito corrigido ganha um teste de regressão que o\n  reproduz.\n- **Acessibilidade**: sem portão automático de acessibilidade na CI por enquanto.\n  Os critérios básicos de acessibilidade do beta definidos em `project.md`\n  continuam valendo.\n- **Determinismo**: relógio injetável (sem `now()` direto no domínio), seeds\n  fixas e nenhum acesso de rede real nos testes; adaptadores de mercado usam\n  fixtures gravadas. Testes de integração usam as mesmas migrações da aplicação\n  sobre PostgreSQL real em contêiner (Testcontainers) e não dependem de estado\n  compartilhado nem da ordem de execução. Fixtures nunca usam carteira, mint ou\n  dados pessoais reais. No REAL, a rede é o validador Solana local (com contas\n  clonadas para os swaps), o KMS é simulado no ambiente local e as respostas da\n  Jupiter e do RPC usadas em testes de unidade são gravadas; nenhum teste da CI\n  usa devnet, mainnet, KMS real ou chave real.\n- **Ambientes de teste**: a CI roda em Linux; o desenvolvimento local é no\n  Windows. O fim de linha é padronizado em LF por `.gitattributes` e\n  `.editorconfig` para que os testes deem o mesmo resultado nos dois ambientes.\n  **Sem devnet** [Q3, 261201]: a pré-produção é o ambiente local (Docker Compose\n  com o validador Solana local e o KMS simulado), a CI e o workflow `load-test`;\n  não existe ambiente de teste na nuvem além da própria mainnet, usada antes dos\n  convites como descrito em `## Deployment`.\n- **Frequência**: em toda mudança e no push para `main` rodam os testes de\n  unidade e de integração de todas as partes (backend, TxSigner, `apps/web` e\n  `apps/admin`), com o piso de cobertura, e mais o `scripts/verify.sh`. O\n  `verify.sh` com todos os specs de ponta a ponta é a suíte completa; no push\n  para `main` o job `e2e` roda a mesma suíte uma segunda vez, depois dos demais\n  jobs verdes.\n- **Testes da IaC**: os testes do Terraform (`infra/terraform/tests/`), o\n  `terraform validate` e o Checkov existem e rodam à mão; levá-los para a CI é\n  pendência do responsável [Q5]. Antes do primeiro `apply` da mainnet, os testes\n  do Terraform rodam com as raízes já sem a conta devnet e passam\n  [Q1, 261201].\n- **Testes instáveis**: teste instável é tratado como defeito e nunca é ignorado\n  em silêncio.\n- **Ferramentas**: JUnit 5, Testcontainers, ArchUnit e JaCoCo no backend e no\n  TxSigner; Jest com Testing Library nos dois apps; Playwright para ponta a ponta;\n  `node:test` nos cenários de carga.\n- **Desempenho**: nenhum portão de desempenho ou carga até que os requisitos não\n  funcionais definam metas numéricas; o workflow `load-test` é manual. Sem a\n  devnet, uma implantação na mainnet que mude código do REAL, do TxSigner ou de\n  uma leitura pesada (P&L, posições) só sai com um run verde do `load-test`\n  (cenário `real` ou o cenário da área) do mesmo SHA [Q4, 261201]."
    },
    {
      "layer": "project",
      "text": "- Um spec de ponta a ponta que muda a conta do smoke (por exemplo, com uma operação PAPER) roda por último no verify.sh, com o prefixo `zz-` na pasta, porque o Playwright roda os arquivos em ordem alfabética e os specs anteriores esperam a conta sem essas operações. (learned 2026-11-22) \n\n- Todo cenário de carga da API registra no relatório, sem portão, as pausas do GC e o heap usado; num contêiner de 1 GB a JVM escolhe o GC serial, e uma pausa da JVM inteira derruba todas as leituras ao mesmo tempo. (learned 2026-12-01)"
    }
  ],
  "obligations": {
    "strategy": "standard",
    "strategy_volume": [
      "Five to eight tests per component.",
      "Unit tests plus integration tests for key boundaries.",
      "Add E2E, performance, or security tests when requirements demand them."
    ],
    "scope_floor": [
      "Meet an 80% line-coverage floor.",
      "Run the selected tests in CI before merge."
    ],
    "combination_rule": "Apply every selected-strategy obligation and every scope-floor obligation; neither replaces the other, and a targeted scope regression may add the narrowest necessary test type beyond the strategy default."
  },
  "plan_profile": {
    "methodology": "custom",
    "runner_step": "Verify the existing test runner/configuration and record the exact unit-scoped command.",
    "runner_ready_before_first_test": true,
    "testable_layers": [
      "Data model / database behavior",
      "Repository / data access",
      "Business logic",
      "API / endpoint",
      "Frontend behavior"
    ],
    "steps": [
      "Project structure and production configuration skeleton.",
      "Verify the existing test runner/configuration and record the exact unit-scoped command.",
      "Custom ordering - No núcleo financeiro (limites de risco, ledger, P&L e deduplicação), na lógica de dados pessoais (anonimização, exclusão, novo aceite dos termos e expurgos) e na lógica da carteira do bot, do saque e da política de assinatura do TxSigner (inclusive os estados e a idempotência das ordens REAL), na seleção de tokens da descoberta automática e nas regras de exclusão do bot (REAL só parado e sem posição aberta, recusa com fechamento pendente e apagamento de verdade só do rascunho que nunca operou) escrevemos os testes antes do código a partir da regra de negócio, e em todas as demais camadas implementamos cada camada testável e, em seguida, escrevemos e executamos os testes dessa camada.",
      "Implementation and tests - preserve that exact ordering; do not convert it to layer-local TDD.",
      "Environment/build configuration.",
      "Documentation and traceability."
    ]
  },
  "input_sha256": "sha256:5fd933df1d61d1d27512f72e32a409fcb56da720fb28f7c1a19c6d8f17cf54f0",
  "contract_sha256": "sha256:a5a77179ba1121e9ea3d4b029bec5f6a27e523dfd39352cee7f68841307aca4e"
}
```

## Ordem e regra de testes

### Testes antes do código (ordem do contrato)

- **Ordens REAL `CLOSE_REQUEST`:** estados e idempotência. Uma ordem por item, nenhuma segunda transação, todo item termina e a quantidade fica limitada ao próprio bot.
- **Travas do REAL:** o ramo do kill switch na barreira e no recheck, e cada caminho de cancelamento.
- **Regras de exclusão do bot REAL:** estados, posição aberta, pedido aberto, ordem em andamento e as disputas.
- **Testes obrigatórios do time:** REAL desligado por padrão e o ledger sem mudança na exclusão.

### Demais camadas

Rotas, telas, métricas, ArchUnit, configuração, Terraform, carga e runbook: implementar e testar em seguida.

### Marcação

Cada passo marca a sua caixa ao terminar.

## Passos

### Estrutura e testes prontos para rodar

- [x] **Step 1 — Comandos de teste.** Conferir os comandos e registrá-los em `unit-test-instructions.md`:
  - **Maven, um teste isolado:** em `apps/api`, `./mvnw -q -Dtest=RealRiskPolicyTest -Dsurefire.failIfNoSpecifiedTests=false test`.
  - **Jest, um arquivo:** `corepack pnpm@10.18.3 --dir apps/web exec jest src/features/bots/EditSelectionDialog.test.tsx`.
  - **Terraform:** `terraform -chdir=infra/terraform test`, se o Terraform estiver instalado. Se não estiver, o passo diz isso.
- [x] **Step 2 — Migração.** `db/changelog/changes/0034-real-close-request.sql` entra no `db.changelog-master.yaml`, com rollback em cada changeset (RD-5). A forma atual das restrições é lida da 0018 e da 0019 antes de escrever.
  - **Tabelas novas:**
    - `bot_position_close_request`, append-only, com gatilhos e privilégios no padrão da 0018;
    - `real_close_item`, com as colunas de espera, de fim e de concessão, o `CHECK` das listas fechadas e o índice parcial;
    - `real_close_outcome`.
  - **Colunas e restrições de `real_order` e de `real_risk_evaluation`:**
    - coluna nova `real_order.close_request_id`, com índice parcial;
    - as quatro restrições de origem trocadas pelo texto do RD-5.

  **Testes:**
  - `Migration0034IT`:
    - changesets aplicados;
    - UPDATE recusado no pedido;
    - forma de cada origem aceita e recusada;
    - `CLOSE_REQUEST` sem `close_request_id` recusado;
    - linhas antigas válidas.
  - Os testes de migração existentes ganham os changesets novos nas contagens.

  (NFR10.1)

### Travas e cancelamentos (testes antes do código)

- [x] **Step 3 — Testes da barreira e do recheck.** Escritos antes do código, a partir de BR3.1 e de SD-3.
  - **`RealRiskPolicyTest`** (casos novos):
    - `CLOSE_REQUEST` passa com o kill switch;
    - passa sem a liberação, sem `NOT_RELEASED`;
    - é recusado com `DIVERGENCE`, `RESTORE` e `RESTORE_CHECK_PENDING`;
    - passa com `USER`, `DAILY_LOSS` e `UPSTREAM`;
    - `BOT` continua parado pelo kill switch.
  - **`RealExecutionWalletServiceRecheckTest`:** os mesmos casos no `recheckBeforeSend` com `OrderOrigin`.
  - **`OrderIntentTest`:**
    - `closeRequestSell` aceita só venda;
    - o `decision_id` é determinístico por `requestId:mint`.
- [x] **Step 4 — Implementar a barreira e o recheck.**
  - `OrderOrigin.CLOSE_REQUEST` e `OrderIntent.closeRequestSell`.
  - `STOP_CLOSE_REQUEST` no `RealRiskPolicy`.
  - `recheckBeforeSend(tenantId, userId, orderMode, OrderOrigin)` no lugar do `boolean`, com os chamadores atuais passando `BOT` ou `USER_LIQUIDATION`.
  - `decision_id` = `UUID.nameUUIDFromBytes("CLOSE_REQUEST:" + requestId + ":" + mint)`.

  Rodar o Step 3 até ficar verde, e os testes atuais da barreira e do recheck também verdes. (BR3.1; NFR3.6)
- [x] **Step 5 — Testes dos cancelamentos.** Escritos antes do código, a partir de BR3.2.
  - Com uma ordem `CLOSE_REQUEST` em `PROPOSED` e uma `BOT`:
    - o acionamento do kill switch e o job de cada minuto cancelam só a `BOT`;
    - a revogação da liberação poupa a `CLOSE_REQUEST`;
    - a liquidação cancela as duas, com `LIQUIDATION`;
    - o rebaixamento do modo cancela as duas, com `MODE_LOWERED`.
  - O item da ordem cancelada termina `FAILED`, com o código (RD-3).
- [x] **Step 6 — Implementar os cancelamentos.** O filtro de origem `excludeOrigins` entra no `cancelUnsent` e em cada chamador, como na tabela do SD-3. Rodar o Step 5. (BR3.2; NFR3.6)

### Encerramento no `realexecution` (testes antes do código)

- [x] **Step 7 — Testes do pedido, dos itens e do job.** Escritos antes do código, a partir de BR1.6 a BR1.9 e de RD-1 e RD-2.
  - **`CloseRequestStatusTest`** (unidade), cálculo da situação:
    - `CLOSED`, `NO_ROUTE`, `FAILED` e `CLOSING`;
    - `NOTHING_TO_SELL` conta como vendido;
    - `AMBIGUOUS` continua `CLOSING`;
    - pedido `OPEN`, `COMPLETED` e `PARTIALLY_FAILED`.
  - **`CloseRequestJobIT`**, com o relógio injetável, o `CloseQuantitySource` falso e o TxSigner simulado:
    - uma ordem por item, com a chave `requestId:mint`;
    - reprocessar o job ou repetir depois de `AMBIGUOUS` não gera segunda ordem;
    - quantidade igual a `min(planejada, disponível)`;
    - dois bots da mesma pessoa com o mesmo mint: o encerramento de um não vende tokens do outro;
    - quantidade zero termina em `NOTHING_TO_SELL`;
    - cada motivo de espera termina em 10 minutos com o motivo: outra venda, ordem do bot, `REAL_DISABLED` pelas duas flags, guard `WAIT` e leitura indisponível;
    - guard `NOTHING_TO_SELL`;
    - vendas uma de cada vez, por mint crescente.
  - **`CloseRequestJobConcurrencyIT`:**
    - duas instâncias sobre o mesmo pedido: uma ordem por item e um único evento de fim;
    - uma concessão vencida é retomada;
    - o `CloseQuantitySource` falso falha se encontrar transação ativa.
  - **`CloseRequestJobTenantIT`:** um item cujo bot é de outra conta, ou já não é REAL parado, não gera leitura nem ordem.
- [x] **Step 8 — Implementar o encerramento no `realexecution`.**
  - **Interfaces e repositórios:**
    - `realexecution.api.PositionClose`: `requestClose`, `status` e `hasOpen`;
    - `realexecution.api.CloseQuantitySource`;
    - `CloseItemStore` (`JdbcCloseItemRepository`, com `TenantScope`).
  - **Job e efeitos:**
    - `CloseRequestJob`, um `@Scheduled` a cada 5 s, com a concessão de 30 s e os dois passos curtos;
    - recibo de fim em `real_close_outcome`;
    - eventos `REAL_CLOSE_FINISHED`;
    - `RealExecutionPort.hasOrderInProgress`, se ainda não for público.

  Rodar o Step 7. (BR1.6 a BR1.9; NFR3.4, NFR3.5, NFR3.11, NFR4.13 a NFR4.15)

### Pedido e exclusão no `bots` (testes antes do código)

- [x] **Step 9 — Testes do pedido e da exclusão REAL.** Escritos antes do código, a partir de BR1.1 a BR1.5, BR1.10, BR4.1 a BR4.4 e RD-4.
  - **`PositionCloseRequestIT`** (rotas):
    - REAL `STOPPED` responde 202, com o pedido, os itens e a versão nova;
    - PAPER ou estado diferente de `STOPPED`: 409 `BOT_STATE_FORBIDS_CLOSE`;
    - qualquer uma das duas flags desligada: 409 `REAL_DISABLED`;
    - pedido aberto: 409 `CLOSE_REQUEST_ALREADY_OPEN`;
    - ordem em andamento ou posição em venda: 409 `ORDER_IN_PROGRESS`;
    - sem posição: 409 `NO_OPEN_POSITIONS`;
    - leitura indisponível: 503 `POSITIONS_UNAVAILABLE`, sem gravação;
    - a mesma chave devolve a mesma resposta;
    - bot de outra conta: 404 auditado;
    - `GET` do pedido de outra conta ou de outro bot: 404;
    - "Tentar de novo" depois de `PARTIALLY_FAILED` cria um pedido só com o que sobrou.
  - **`RealBotDeletionIT`:**
    - cada `reason` da U2 e os novos `CLOSE_PENDING` e `ORDER_IN_PROGRESS`;
    - `OPEN_POSITION`;
    - 503 na leitura indisponível;
    - a marca gravada sem posição;
    - o rascunho REAL sem limites apagado de verdade;
    - `REAL_DELETE_NOT_AVAILABLE` nunca devolvido.
  - **`RealBotDeletionRaceIT`**, com `CyclicBarrier`, duas threads e duas conexões:
    - exclusão contra pedido;
    - exclusão contra ativação;
    - exclusão contra uma compra `BOT` em andamento;
    - exclusão contra uma compra que confirma entre a primeira pergunta e a trava;
    - os mesmos casos para o pedido.
  - **`ClosePendingBlocksCommandsIT`:** ativar, retomar e editar com pedido aberto respondem 409 `BOT_CONFLICT`, com o motivo `CLOSE_PENDING`.
- [x] **Step 10 — Implementar o `bots`.**
  - **Dono e leitura:**
    - `RealBotOwnership.stoppedRealBotOf`;
    - `BotHoldingsAdapter`, que implementa `CloseQuantitySource` e lê o pedido por `pnl.api.RealBotHoldings`.
  - **Pedido:**
    - `PositionCloseService` e `JdbcPositionCloseRequestRepository`;
    - rotas no `BotController`.
  - **Exclusão:**
    - extensão da `BotDeletionPolicy` e do `BotDeletionService`, com a recusa REAL da U2 removida;
    - os novos `DeletionRefusal.Reason`.
  - **Erros e auditoria:**
    - `ErrorCode`: `REAL_DISABLED`, `NO_OPEN_POSITIONS`, `ORDER_IN_PROGRESS`, `CLOSE_REQUEST_ALREADY_OPEN`, `BOT_STATE_FORBIDS_CLOSE` e `POSITIONS_UNAVAILABLE`;
    - recusas ao `BotRefusalAuditExecutor`, com a operação `CLOSE_REQUEST`;
    - evento `REAL_CLOSE_REQUESTED`;
    - conferência de `hasOpen` em ativar, retomar e editar.
  - **Flag:** `memetrade.real.close-requests.enabled`, desligada por padrão.

  Rodar o Step 9. (US2.3, US4.3; BR1.1 a BR1.5, BR1.10, BR4.1 a BR4.4; NFR3.1, NFR3.2, NFR3.10, NFR4.16)
- [x] **Step 11 — Leitura das posições na API.**
  - Tirar o `@ProcessRole(WORKER)` do `RealBotHoldingsReader`.
  - Conferir `RealLedger`, `RealStateQuery` e `RealCostMethod` no processo da API.
  - Configurar o orçamento `memetrade.real.close.holdings-budget=1s` na API.

  **Testes:**
  - `ProcessRoleContextIT` com o leitor nos dois contextos;
  - teste do orçamento estourado, que dá 503 sem gravação.

  (BR2.1; NFR4.3, NFR4.7)

### Testes obrigatórios e fronteiras

- [x] **Step 12 — REAL desligado por padrão.** O teste obrigatório ganha um bot REAL parado com posição, com a configuração padrão (as duas flags desligadas): o pedido dá 409, o job não cria ordem, e não há assinatura nem pedido ao KMS. (NFR3.7)
- [x] **Step 13 — Ledger, separação e P&L.**
  - **`RealBotDeletionLedgerIT`:** o ledger REAL fica igual byte a byte antes e depois da exclusão.
  - **PAPER:** o pedido de um bot PAPER não lê nenhuma posição.
  - **P&L REAL:** o bot REAL excluído aparece com `deletedAt` e `linkable: false`, em SOL, separado do PAPER.

  (BR4.5; NFR1.1, NFR2.1; AC4.3.3)
- [x] **Step 14 — ArchUnit.** Cada regra tem uma amostra que viola, e as regras atuais continuam verdes:
  - `REALEXECUTION_DOES_NOT_DEPEND_ON_PNL`;
  - `ONLY_BOTS_IMPLEMENTS_CLOSE_QUANTITY_SOURCE`;
  - `ONLY_BOTS_CALLS_POSITION_CLOSE`;
  - tenant nos dois repositórios novos;
  - nenhum módulo lê a tabela do outro.

  (NFR3.3)

### Configuração e infraestrutura

- [x] **Step 15 — Pools, flag e Terraform** (SC-2, `infrastructure-specification.md`).
  - **`RuntimeSettingsGuard`:**
    - agendador do worker de 31 a 33;
    - `MIN_WORKER_POOL` 39;
    - `RuntimeSettingsGuardWorkerCountTest` atualizado.
  - **Composições:**
    - `docker-compose.yml`: worker com 31 e 39;
    - `infra/docker-compose.real.yml`: 32 e 40, com `MEMETRADE_REAL_CLOSE_REQUESTS_ENABLED=true`.
  - **Terraform:**
    - `main.tf`: variável `real_close_requests_enabled`, com padrão `false`, em `api_environment` e `worker_environment`, e o worker com 31 e 39;
    - `modules/data/main.tf`: `instance_class = "db.t4g.small"`;
    - `tests/services_secrets.tftest.hcl` com 39, mais o teste novo da flag desligada por padrão.
  - **Validação:** `terraform fmt` e `terraform test`, se o Terraform estiver instalado.

  (NFR4.6, NFR4.12, NFR10.2)

### Medidas sem portão

- [x] **Step 16 — Tempos e planos.** Nenhum dos três tem portão de tempo:
  - `RealCloseRequestTimingIT`: p95 do pedido e da exclusão, depois de esperar o pool de blocos do P&L ficar livre;
  - `RealCloseTenTokensIT`: tempo de um pedido com 10 tokens, com o relógio do job;
  - `RealCloseRequestPlanIT`: plano das consultas com 10.000 pedidos.

  (NFR4.1, NFR4.2, NFR4.4, NFR4.8)

### Observabilidade e contrato

- [x] **Step 17 — Métricas e logs** (OD-1, OD-2).
  - **`CloseRequestMetrics`**, com as séries pré-registradas;
  - a operação `CLOSE_REQUEST` e os motivos novos nas métricas de recusa da U2;
  - as linhas de log.

  **Testes:**
  - `CloseRequestMetricsTest`;
  - `RealCloseLogTest`: sem mint, quantidade, endereço, assinatura, chave nem nome do bot;
  - um teste de que a métrica de ordem ambígua conta uma ordem `CLOSE_REQUEST`.

  (NFR5.1 a NFR5.6)
- [x] **Step 18 — Contrato.**
  - **`openapi-guest.yaml`:**
    - `POST` e `GET` de `position-close-requests` com o `CloseRequest` e os códigos novos;
    - `DELETE` com os `reason` novos e o 503;
    - `REAL_DELETE_NOT_AVAILABLE` marcado como não mais devolvido.
  - **Tipos do `apps/web`:** `schema.d.ts` regenerado.

  **Testes:** `GuestOpenApiContractTest` e o `check:api`. (NFR9; C4)

### Telas (implementar e testar)

- [x] **Step 19 — Diálogo M5 do bot REAL.** O diálogo de exclusão mostra a mensagem de cada `reason`:
  - `STATE_*`: o texto da U2;
  - `OPEN_POSITION`: o botão "Encerrar posições", que abre a M6;
  - `CLOSE_PENDING`: "Ver encerramento";
  - `ORDER_IN_PROGRESS`: a mensagem de espera.

  **Testes no Jest do diálogo:** um por motivo, mais o PAPER sem "Encerrar posições". (BR5.1; AC2.3.2, AC4.3.2)
- [x] **Step 20 — Tela M6 REAL.**
  - **Antes de pedir:** lista de tokens com a quantidade disponível, o aviso e o botão "Encerrar posições".
  - **Depois de pedir:**
    - consulta o pedido enquanto ele está `OPEN`;
    - mostra cada situação com texto e o motivo traduzido;
    - "Tentar de novo" quando o pedido é `PARTIALLY_FAILED`;
    - mensagem do saque com `REAL_DISABLED`;
    - "Excluir bot" quando o pedido é `COMPLETED`.
  - **360 px:** a tabela rola em `TableScroll`, sem rolagem lateral da página.

  **Testes no Jest:**
  - cada situação;
  - "Tentar de novo";
  - `REAL_DISABLED`;
  - fim da consulta;
  - `data-testid` nos botões.

  (BR5.2; AC2.3.3)
- [x] **Step 21 — Spec de ponta a ponta.** `apps/web/e2e/zz-real-close-delete/real-close-delete.spec.ts`, no validador local, com a flag ligada pelo overlay do REAL:
  1. um bot REAL compra e é parado;
  2. "Encerrar posições", e o spec espera "Vendida";
  3. "Excluir bot";
  4. confere o P&L REAL com "Excluído", em SOL;
  5. confere 360 px.

  O responsável acrescenta o spec ao `verify.sh` depois de `e2e/zz-real-discovery`. (US2.3, US4.3)

### Carga, documentação e rastreabilidade

- [x] **Step 22 — Cenário `real`.**
  - **`scripts/load/real.mjs`:** o bot 3 de cada carteira é parado depois de comprar, pede o encerramento e é excluído quando o pedido termina `COMPLETED`. O relatório traz o tempo por pedido e a contagem por situação.
  - **`scripts/load/real-stats.mjs`:** o portão é nenhum pedido preso em `OPEN`, nenhuma segunda transação por chave e nenhuma diferença no ledger.
  - **Testes:** `node:test` em `load-test-real.test.mjs`.

  (NFR4.4, NFR4.9)
- [x] **Step 23 — Runbook.** `docs/runbooks/real-close-request.md`:
  - **Uso:**
    - primeiro uso na carteira do fundador, com teto baixo;
    - leitura das métricas.
  - **Flag e emergência:**
    - ligar a flag numa implantação separada;
    - parar as vendas desligando a flag e o REAL, com a duração esperada de 10 a 15 minutos;
    - o que o fundador faz enquanto a implantação corre.
  - **Rollback:**
    - as três consultas do piso de rollback;
    - o roteiro do ensaio.
  - **Antes da primeira implantação:** a troca para `db.t4g.small` com a conferência do `max_connections`.
- [x] **Step 24 — Registros.** `code-summary.md`, `traceability.json` (uma linha por AC, BR e NFR da Unit, no formato do verificador) e `source-manifest.json` desta Unit.

## Rastreabilidade das histórias

| História | Passos |
|---|---|
| US2.3 — saber por que não posso excluir e como resolver (parte REAL) | 3 a 12, 17 a 21 |
| US4.3 — excluir bot REAL só quando é seguro | 2, 9, 10, 12 a 14, 18, 19, 21 |
| Operação (configuração, flag, rollback, primeiro uso) | 15, 22, 23 |

## Assumptions & Open Questions

1. [assumption] Os nomes dos arquivos de teste das telas (diálogo de exclusão e M6) são lidos do `apps/web` nos Steps 19 e 20. A U2 criou o diálogo e o caminho PAPER.
2. [assumption] O Terraform pode não estar instalado nesta máquina. Nesse caso, o Step 15 registra que `terraform test` não rodou, e o responsável o roda antes do próximo `apply`, como a `team.md` manda.
