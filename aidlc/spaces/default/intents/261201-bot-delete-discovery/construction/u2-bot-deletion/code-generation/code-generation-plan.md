# Plano de geração de código — U2 `u2-bot-deletion`

## Summary

- Builds: exclusão de bot com desfazer (marca em `bot_deletion`, apagamento do rascunho que nunca operou, recusas auditadas, 404 de outra conta com tempo igual, leituras e P&L sem ou com a marca, ciclo pulado) e as telas M5, M7, M8 e M11
- Touches: `apps/api` (módulos `bots`, `pnl`, `audit`, migração 0032, ArchUnit), `apps/api/openapi/openapi-guest.yaml`, `apps/web/src/features/bots/` e `features/pnl/`, `apps/web/e2e/zz-bot-deletion/`, `scripts/load/`, `docs/runbooks/bot-deletion.md`
- Tests: cerca de 110 testes; unidade e integração no backend (JUnit, Testcontainers, ArchUnit), Jest nas telas, 1 spec Playwright e os testes do `node:test` dos cenários de carga; os das regras de exclusão e do P&L do bot excluído são escritos antes do código

Conversa: português (Brasil). Data: 2026-12-03. Estratégia `Standard`, escopo `feature` (piso de 80% de linhas), projeto brownfield.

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

- **Testes antes do código** (ordem do contrato): as regras de exclusão (quem e quando exclui, apagamento só do rascunho sem limites e sem ordem, REAL recusado, janela do desfazer, idempotência), a privacidade (fluxo de privacidade enxerga os bots marcados) e o P&L do bot excluído (núcleo financeiro).
- **Demais camadas:** implementar e testar em seguida (web, telas, métricas, ArchUnit e carga).
- **Cada passo** marca a sua caixa ao terminar.

## Passos

### Estrutura e testes prontos para rodar

- [x] **Step 1 — Configuração.** Propriedade `memetrade.bots.deletion.undo-window` (`PT15S`) em `BotProperties` e no `application.yml`. O `RuntimeSettingsGuard` exige de 10 s a 30 s. Testes: `RuntimeSettingsGuard*` com a faixa nova (padrão, 9 s recusado, 31 s recusado). (US2.4; NFR10.4)
- [x] **Step 2 — Comando de teste.** Conferir que o Maven roda um teste isolado (`./mvnw -q -Dtest=BotDeletionPolicyTest -Dsurefire.failIfNoSpecifiedTests=false test` em `apps/api`) e que o Jest roda um arquivo (`corepack pnpm@10.18.3 --dir apps/web exec jest src/features/bots/DeleteBotDialog.test.tsx`). Os comandos ficam em `unit-test-instructions.md`.

### Regras de exclusão (testes antes do código)

- [x] **Step 3 — Testes da política.** `bots/domain/BotDeletionPolicyTest`, escrito antes do código, a partir de BR1.2 a BR1.5, BR2.3 e BR3.1:
  - estados permitidos e recusados, com o `reason`;
  - posição aberta e `CLOSE_PENDING`;
  - REAL recusado em qualquer estado;
  - apagamento só de `DRAFT` sem limites e sem ordem;
  - `DRAFT` com limites é marcado;
  - prazo de 15 s com aceite no limite e recusa em +1 ms;
  - bot já marcado responde `MARKED` com o prazo existente.
  - Deve falhar (vermelho). (US2.1, US2.2, US2.3, US2.4)
- [x] **Step 4 — Política.** `bots/domain/BotDeletionPolicy` (pura, sem infraestrutura, relógio recebido como `Instant`), `DeletionOutcome`, `DeletionRefusal` e `DeletionKind`. Rodar o Step 3 até ficar verde.
- [x] **Step 5 — Migração.** `db/changelog/changes/0032-bot-deletion.sql` e a inclusão no `db.changelog-master.yaml`, com rollback em cada changeset:
  - tabela `bot_deletion` com PK `bot_id` `REFERENCES bot ON DELETE CASCADE`, `CHECK` dos enums e índice por `tenant_id`;
  - `GRANT SELECT, INSERT, DELETE` ao papel da aplicação.
  - Testes:
    - `Migration0032IT` (aplica, desfaz e aplica de novo numa base com bots e ordens; nenhuma linha de `bot` muda; o papel da aplicação não tem `UPDATE`);
    - contagens de changesets atualizadas em `AnonymizationMigrationIT` e `Migration0026IT`. (NFR10.5)
- [x] **Step 6 — Testes de integração das regras.** `bots/application/BotDeletionServiceIT`, escrito antes do serviço:
  - marcar `VALIDATED` e `STOPPED`, apagar o rascunho (cascata do registro da criação), `DRAFT` com limites marcado;
  - recusas com `ACTIVE`, `PAUSED` e `CLOSING_PENDING`, e posição PAPER aberta (inclusive o bot parado pela anonimização);
  - REAL recusado;
  - repetição com a mesma chave e com chave nova; rascunho apagado repetido dá 404;
  - desfazer dentro e fora da janela (relógio mutável); desfazer sem marca; nome repetido;
  - só o sucesso guardado sob a chave;
  - recusa auditada depois do rollback;
  - `BotDeletionPrivacyIT`: resumo de acesso conta os marcados e a anonimização os renomeia. (US2.1 a US2.6; BR1.x a BR3.x; NFR3.10)
- [x] **Step 7 — Serviço e repositório.**
  - `bots/infra/JdbcBotDeletionRepository` (inserir, apagar e ler a marca; existência de ordem PAPER e REAL; apagar o bot).
  - `LockOrder.lockBotNoWait` (`for update nowait`, passo `BOT`; `55P03` vira `BotRuleViolation(CONFLICT)`).
  - `bots/application/BotDeletionService` (ordem RD-1: resposta guardada, busca, trava, `If-Match`, reserva da chave, regras, gravação, eventos `BOT_DELETED`, `BOT_HARD_DELETED` e `BOT_DELETION_UNDONE` no outbox, métrica depois do commit).
  - Novas ações em `AuditActions`.
  - Posições PAPER lidas por `LedgerReadModel`; uma falha da leitura dá 503 `BOT_TECHNICAL_FAILURE`.
  - Rodar o Step 6 até ficar verde.

### Auditoria limitada e consulta de dono

- [x] **Step 8 — Raias da auditoria.**
  - `audit.api.RateLimitedAuditPublisher` ganha `enum Lane { RECONCILIATION, REFUSAL }` e `publishOncePerHour(command, fingerprint, deadline, lane)`. O método de 3 argumentos fica como `default`, delegando com `RECONCILIATION`.
  - `MismatchAuditWriter` toma um `Semaphore(1)` na raia `REFUSAL` dentro do prazo. Sem o semáforo, lança `DeadlinePassed`.
  - `ReadRefusalAudit` passa a usar `REFUSAL`.
  - Javadoc atualizado.
  - Testes: `MismatchAuditWriterLaneTest` (semáforo, prazo) e `AuditLanesIT` (satura as duas filas de recusa; a divergência REAL é gravada; nunca mais de 1 conexão da raia `REFUSAL`). (NFR4.8)
- [x] **Step 9 — Executor da auditoria da exclusão.** `bots/infra/DeletionAuditExecutor` (`@ProcessRole(API)`, 1 thread, fila de 64, descarte da tarefa com mais de 1 s de espera, prazo de 200 ms, MDC, raia `REFUSAL`) e as impressões digitais de `TENANT_MISMATCH`, `BOT_DELETE_REFUSED` e `BOT_UNDO_REFUSED`. Testes: `DeletionAuditExecutorTest` (fila cheia, tarefa velha, falha da escrita contada, MDC) e `BotDeletionAuditLimitIT` (10 tentativas = 1 evento; dois bots = 2 eventos; recusa do P&L não esconde a da exclusão). (NFR3.7, NFR3.8)
- [x] **Step 10 — Consulta de dono.**
  - `bots.api.BotOwnership` implementado por `BotDirectoryImpl`; `ownedByAnotherTenant` sai de `pnl.api.BotDirectory`; `PnlController` passa a usar `BotOwnership`.
  - ArchUnit: `ONLY_THE_404_PATH_ASKS_OTHER_TENANTS` com os três chamadores; nova `PNL_SEES_ONLY_BOT_OWNERSHIP`.
  - Amostras `AskingOtherTenantsSample` e `AskingThroughTheImplementationSample` migradas.
  - Testes ArchUnit verdes e o P&L do 404 sem regressão (`PnlController*IT`). (US2.5; NFR3.3)

### Rotas, leituras, comandos e ciclo

- [x] **Step 11 — Rotas.**
  - `BotController`: `DELETE /api/v1/bots/{botId}` (`Idempotency-Key`, `If-Match` opcional) e `POST /api/v1/bots/{botId}/deletion/undo`.
  - 404 de tempo igual (consulta de dono nos dois casos; escrita entregue ao executor).
  - `BotDtos.DeletionResult`.
  - `BotWebErrors` com `BOT_DELETE_NOT_ALLOWED`, `REAL_DELETE_NOT_AVAILABLE` e `UNDO_WINDOW_EXPIRED` e as extensões `reason`, `state` e `openPositions` no `ProblemDetail`.
  - Novos códigos em `ErrorCode`.
  - Testes: `BotDeletionControllerIT` (401, 400 sem chave, 404 de outra conta com corpo igual ao do id aleatório, 409s, 200s) e `BotDeletionNotFoundTimingIT` (p95 com tolerância de 20 ms). (US2.1, US2.4, US2.5; NFR3.1, NFR3.2, NFR3.4)
- [x] **Step 12 — Leituras de produto e comandos.**
  - Anti-junção com `bot_deletion` na lista, nas contagens (ativos, total, filtrados), no `SlotDispatcher` e na leitura de quem usa o filtro padrão.
  - `GET /api/v1/bots/{botId}` e as leituras do bot respondem 404 sem auditoria para o bot marcado.
  - `PUT /draft`, `POST /commands/{command}`, `POST /limits` e `PUT /selection` respondem 409 `BOT_CONFLICT` sob a trava.
  - Campo `deletionKind` na lista e no detalhe.
  - Testes: `BotDeletionReadsIT`, `BotDeletionCommandsIT` e `BotDeletionPlanIT` (semente de 10.000 bots, `EXPLAIN` gravado). (US3.2; BR4.1 a BR4.3; NFR4.5)
- [x] **Step 13 — Ciclo.** O `CycleRunner` lê a marca ao travar o bot e pula o ciclo (sem decisão, ordem ou linha de `bot_cycle`), com log `CYCLE_SKIPPED_DELETED` e a métrica do worker. Testes: `CycleSkipsDeletedBotTest` e `BotDeletionRaceIT` (50 rodadas: exclusão contra ativação e contra ciclo). (US2.6; BR4.4; NFR10.3)
- [x] **Step 14 — Trava sem espera e atomicidade.** `BotDeletionLockIT` (409 em menos de 500 ms com outra conexão segurando a trava), `BotDeletionAtomicityIT` (falha injetada depois da marca não deixa nada) e `BotDeletionTimingIT` (p95 registrado, sem portão). (NFR4.3, NFR4.4, NFR10.1)

### P&L e integridade (testes antes do código)

- [x] **Step 15 — Testes do P&L com bot excluído.** `pnl/BotDeletionPnlIT`, escrito antes da mudança, com cenários de resultado conhecido em decimal, nos dois modos:
  - bot excluído com ordens aparece com `deletedAt` e `linkable=false`;
  - excluído sem ordem é omitido;
  - totais por modo iguais aos do ledger;
  - PAPER e REAL nunca somados;
  - desfazer tira a marca. (US3.1; BR6.1 a BR6.3)
- [x] **Step 16 — Diretório e linhas do P&L.** `BotEntry.deletedAt` (opcional) em `pnl.api`; `BotDirectoryImpl` com `left join bot_deletion`; linhas por bot de `/api/v1/pnl/by-mode` e `/bots/{botId}/pnl/lines` com `deletedAt` e `linkable`, e omissão do excluído sem ordem. Rodar o Step 15 até ficar verde.
- [x] **Step 17 — Integridade do ledger.** `BotDeletionLedgerIntegrityIT`: `md5` das tabelas de lançamentos, ordens e posições, PAPER e REAL, antes e depois de excluir 3 bots com histórico, desfazer 1 e apagar 1 rascunho. (AC2.1.3; NFR1.1)

### Observabilidade e contrato

- [x] **Step 18 — Métricas e logs.** `bots/infra/BotDeletionMetrics` (`bot_deletions`, `bot_deletion_undos`, `bot_deletion_refusals`, `bot_deletion_audit_failures`, pré-registradas) e o contador do worker `bot_cycles_skipped_deleted`, com as linhas de log do OD-2. Testes: `BotDeletionMetricsTest` e um teste do log capturado sem nome do bot, chave de idempotência ou cabeçalhos. (NFR5.1 a NFR5.7; NFR3.9)
- [x] **Step 19 — Contrato.**
  - `apps/api/openapi/openapi-guest.yaml` ganha:
    - as duas rotas;
    - `DeletionResult`;
    - `deletionKind` nas respostas da lista e do detalhe;
    - `deletedAt` e `linkable` nas linhas por bot do P&L;
    - os códigos de erro novos.
  - Regenerar os tipos do `apps/web` (`check:api`).
  - Os testes de contrato existentes cobrem as rotas novas. (NFR9)

### Telas (implementar e testar)

- [x] **Step 20 — Cliente da API e diálogo (M5).**
  - Funções `deleteBot` e `undoBotDeletion` (com `Idempotency-Key` gerada por pedido e mantida no "tentar de novo").
  - `DeleteBotDialog` com as variantes:
    - excluir;
    - apagar rascunho;
    - "Ainda não dá para excluir", com `ACTIVE`/`PAUSED` → "Parar o bot", `CLOSING_PENDING` com N posições, `STOPPED` com posição, e REAL.
  - Foco inicial, Esc bloqueado durante "Excluindo…", 409 de conflito, 404 depois de sucesso tratado como "já excluído".
  - "Excluir" no menu da lista e na tela do bot.
  - Testes Jest: `DeleteBotDialog.test.tsx` (8 casos). (US2.1, US2.2, US2.3; BR7.1, BR7.3)
- [x] **Step 21 — Aviso "Desfazer" (M7).**
  - `UndoToast` na lista de bots: 10 s, pausa com foco ou mouse, `role="status"`, foco em "Desfazer", uma exclusão nova substitui o aviso, sair da lista encerra.
  - Desfazer tarde mostra "Não foi possível desfazer: o tempo acabou.".
  - A tela do bot navega para a lista com o aviso.
  - Testes Jest: `UndoToast.test.tsx` e `BotList.test.tsx` ampliado. (US2.4; BR7.2)
- [x] **Step 22 — P&L e "Bot não encontrado".**
  - Linha "Excluído <data>" sem link e com nome acessível "<nome>, excluído" nas listas por bot do P&L (M8).
  - Tela `BotNotFound` para todo 404 da tela do bot (M11).
  - A largura de 360 px é conferida no spec (`project.md`).
  - Testes Jest: `PnlDeletedRow.test.tsx` e `BotNotFound.test.tsx`. (US3.1, US3.2; BR6.1, BR7.4)
- [x] **Step 23 — Spec de ponta a ponta.** `apps/web/e2e/zz-bot-deletion/`:
  - cria um bot PAPER, valida e exclui pela lista;
  - confere que ele some e que o aviso aparece;
  - desfaz e confere que ele volta;
  - exclui de novo pela tela do bot;
  - apaga um rascunho novo;
  - abre o link do bot excluído e vê "Bot não encontrado";
  - confere a largura de 360 px.
  - O responsável acrescenta a pasta ao `verify.sh` depois de `e2e/zz-discovery-paper`. (US2.1, US2.2, US2.4, US3.2)

### Carga, documentação e rastreabilidade

- [x] **Step 24 — Cenários de carga.**
  - `DELETED_SHARE = 0.3` em `scripts/load/pnl-by-mode.mjs` e no cenário `u5` (`scripts/load/load-test.mjs`).
  - A semente marca 30% dos bots de cada pessoa pela rota `DELETE`, metade com ordens.
  - Testes do `node:test` (`load-test-pnl-by-mode.test.mjs` e `load-test-u5-slices.test.mjs`) conferem a fração. (NFR4.1, NFR4.2)
- [x] **Step 25 — Runbook.** `docs/runbooks/bot-deletion.md`:
  - métricas e logs;
  - rollback das imagens, com os bots marcados reaparecendo parados na versão anterior;
  - consulta só de leitura, obrigatória no smoke depois de voltar a U2, com resultado esperado de zero linhas: bot marcado fora de `DRAFT`/`VALIDATED`/`STOPPED` ou com posição PAPER aberta;
  - roteiro do ensaio;
  - portão de implantação com dois runs do `load-test` (`pnl-by-mode` e `u5`) do mesmo SHA.
- [x] **Step 26 — Registros.** `code-summary.md`, `traceability.json` (uma linha por AC, BR e NFR, no formato do verificador) e `source-manifest.json` desta Unit.

### Correção do registro de rastreabilidade (CI Pipeline, Q3)

- [x] **Passo final — Alvo de `NFR3.8` e `NFR5.7` no `traceability.json`.** Trocar, só no `traceability.json` desta Unit, o alvo de `NFR3.8` e de `NFR5.7` de `apps/api/src/main/java/com/memetrade/bots/infra/DeletionAuditExecutor.java`, que a U3 renomeou, para `apps/api/src/main/java/com/memetrade/bots/infra/BotRefusalAuditExecutor.java`, que existe e faz o mesmo papel. Rodar `aidlc engine sensor-traceability --stage build-and-test` e conferir que `NFR3` e `NFR5` deixam de aparecer descobertos. Sem mudança de código nem de teste; o `code-summary.md` ganha uma linha com a correção. (`construction/ci-pipeline/ci-pipeline-questions.md`, Q3; `construction/build-and-test/cross-unit-traceability.md`)

## Rastreabilidade das histórias

| História | Passos |
|---|---|
| US2.1 | 3, 4, 6, 7, 11, 12, 17, 20, 23 |
| US2.2 | 3, 4, 6, 7, 20, 23 |
| US2.3 (parte PAPER) | 3, 4, 6, 7, 20 |
| US2.4 | 1, 3, 6, 7, 11, 21, 23 |
| US2.5 | 9, 10, 11 |
| US2.6 | 6, 13, 14 |
| US3.1 | 15, 16, 22 |
| US3.2 | 12, 22, 23 |

## Assumptions & Open Questions

- A ordem dos dois specs `zz-` no `verify.sh` é `zz-discovery-paper` e depois `zz-bot-deletion`. O nome em ordem alfabética já põe `zz-bot-deletion` antes, mas o spec novo exclui só bots que ele mesmo cria e não muda o que `zz-discovery-paper` espera. [assumption]
