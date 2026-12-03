# Plano de geração de código — U1 `u1-discovery-paper`

## Summary

- Builds: descoberta automática no PAPER (seleção `DISCOVERY` com o filtro padrão v1, seleção do ciclo no banco pelo modelo resolvido, registro do ciclo, rotas da seleção, telas e métricas)
- Touches: `apps/api` (módulos `bots`, `decision`, `marketdata`, `privacy`, nova pasta `discovery`, migrações 0028 a 0031, ArchUnit), `apps/api/openapi/openapi-guest.yaml`, `apps/web/src/features/bots/`, `infra/observability/`, `scripts/load/`, `e2e/zz-discovery-paper/`
- Tests: cerca de 140 testes; unidade e integração no backend (JUnit, Testcontainers, ArchUnit), Jest nas telas, 1 spec Playwright, testes das regras de alerta e do cenário de carga; os da seleção e do validador são escritos antes do código

Conversa: português (Brasil). Data: 2026-12-02. Estratégia `Standard`, escopo `feature` (piso de 80% de linhas), projeto brownfield.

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

## Como ler a ordem

Pelo contrato acima (`custom`), estas partes têm o teste escrito **antes** do código, a partir da regra de negócio:

- a **seleção de tokens da descoberta**: BR2.1, BR2.2, BR2.3, BR2.7, BR2.9 e a conferência de NFR5.6 e NFR5.8;
- o **validador da seleção**, que decide se um bot REAL pode entrar em descoberta (BR1.2, BR1.3, BR4.1);
- a **exclusão de dados pessoais** na exclusão de conta (NFR3.9), que é "lógica de dados pessoais" no contrato.

Cada uma tem um passo "Red" (os testes falhando, com a saída registrada) antes do passo "Green". O resto das camadas segue implementar e depois testar.

## Passos

### Base

- [x] **Step 1 — Estrutura e configuração.** Criar o pacote `com.memetrade.discovery` (`api`, `domain`, `infra`) e `com.memetrade.decision.api`. Acrescentar a `BotProperties`/`application.yml`: `memetrade.discovery.refresh-interval=60s`, `sweep-interval=15m`, `starvation-interval=5m`, `selection-read-timeout=1s`, `memetrade.web.selection-body-limit=16384`. Histórias: todas da U1.
- [x] **Step 2 — Executor de testes.** Conferir que rodam, sem mudar nada, os comandos escopados de `unit-test-instructions.md`: `mvnw test -Dtest=...`, `mvnw verify -Dit.test=...` e `pnpm --dir apps/web exec jest <arquivo>`, usando como prova os testes atuais `BotConfigValidatorTest` e `BotCreate.test.tsx`. Registrar a saída. Histórias: —.

### Banco (implementar e depois testar)

- [x] **Step 3 — Migrações.** Criar 0028 a 0031, só acrescentando, cada uma com o `--rollback`:
  - **0028-discovery:** `default_filter_version` com a v1 (50000, 100000, 200, 60, 69, pesos v1, `createdBy=migration`).
  - **0029-bot-selection:** coluna `bot.active_since`, preenchida com `activated_at` nos bots `ACTIVE`; tabela `bot_creation_fact`. A migração não toca o `kind` no jsonb: ele é derivado na leitura (BR4.4).
  - **0030-cycle-selection:** `cycle_selection_record` com os índices `(bot_id, cycle_at DESC)`, o parcial `WHERE selected_count > 0` e `(cycle_at)`.
  - **0031-market-resolved:** `market_token_resolved` com o índice de liquidez, `market_resolved_refresh_state` e `market_observation.recorded_at` com padrão `clock_timestamp()`.
  
  Histórias: US1.1, US1.3. Requisitos: NFR10.1, NFR4.12.
- [x] **Step 4 — Testes das migrações.** `DiscoveryMigrationIT`:
  - a v1 do filtro com os valores certos;
  - `active_since` preenchido;
  - `recorded_at` com valor padrão no `INSERT` antigo;
  - nenhuma coluna removida;
  - os três casos de bots existentes lidos com o `kind` derivado sem perder regra (só mints, mints com regras, só regras com campo repetido).
  
  Histórias: US1.4.

### Seleção da descoberta (testes antes do código)

- [x] **Step 5 — Red: seleção no `decision`.** Escrever `DiscoverySelectionTest` (unidade, fixtures gravadas) a partir das regras:
  - todas as regras com fronteira inclusiva (BR2.1);
  - no máximo 10, por liquidez decrescente e mint (BR2.2);
  - campo `unknown`, velho ou sem avaliação fica de fora (BR2.3);
  - posições abertas fora da seleção entram como `EXIT_ONLY` (BR2.7);
  - `BUY` para `EXIT_ONLY` é descartado e contado (NFR5.8);
  - recusa do domínio sobre candidato do banco é contada como divergência (NFR5.6);
  - `SelectionSnapshot.Unavailable` e `SELECTION_CHANGED` geram só saídas (NFR5.7);
  - lista vazia não gera compra (BR2.8).
  
  Rodar e registrar a falha. Histórias: US1.3, US1.5.
- [x] **Step 6 — Green: seleção no `decision`.** Implementar:
  - `decision.api.SelectionInput`, `SelectionResult`, `CycleSelectionHistory` e `SelectionRecordErasure`;
  - a seleção no domínio, com `TokenSelectionResolver` estendido sem mudar o comportamento de `TOKENS`;
  - a marca `SELECTED`/`EXIT_ONLY` no pedido ao `DecisionEngine`;
  - o gravador de `cycle_selection_record` na transação do ciclo.
  
  Rodar até verde. Histórias: US1.3, US1.5.
- [x] **Step 7 — Red: validador da seleção.** Escrever `SelectionValidatorTest` a partir de BR1.2, BR1.3 e BR4.1:
  - `DISCOVERY` vazio aceito no PAPER e recusado no REAL;
  - `DISCOVERY` com tokens ou regras recusado;
  - `CUSTOM_RULES` com 0 ou mais de 5 regras, campo repetido ou valor negativo recusado;
  - `TOKENS` com mais de 10 mints ou mint repetido recusado;
  - bot existente com regra repetida continua lido;
  - `422 BOT_SELECTION_INVALID` com o campo em `errors[]`.
  
  Rodar e registrar a falha. Histórias: US1.1, US1.4.
- [x] **Step 8 — Green: validador e `kind`.** Implementar:
  - `TokenSelection.kind`, com derivação ao ler (BR4.4);
  - `SelectionValidator`;
  - `BotConfigValidator.selection` delegando a ele;
  - `BotJson` gravando e lendo `kind`, mas lendo também o jsonb sem `kind`.
  
  Rodar até verde. Histórias: US1.1, US1.4.

### Dados pessoais (testes antes do código)

- [x] **Step 9 — Red: exclusão de conta.** Escrever `DiscoveryErasureIT`: depois da anonimização de uma conta com bots em descoberta, `cycle_selection_record` e `bot_creation_fact` ficam com 0 linhas do tenant, e as do outro tenant continuam. Rodar e registrar a falha. Requisitos: NFR3.9.
- [x] **Step 10 — Green: portas de exclusão.** Implementar `decision.api.SelectionRecordErasure` e `bots.api.CreationFactErasure` (`MANDATORY`) e chamá-las em `AnonymizationService`, no padrão de `RealAnonymization`. Rodar até verde. Requisitos: NFR3.9.

### `marketdata` e filtro padrão (implementar e depois testar)

- [x] **Step 11 — Modelo resolvido.** Implementar:
  - `recorded_at = clock_timestamp()` no `UPSERT_OBSERVATION`;
  - `MarketTokenResolvedRefresher`, com marca d'água com margem de 5 min, estado em `market_resolved_refresh_state`, mudança de fontes ativas, campos que ficaram velhos e varredura a cada 15 min;
  - `MarketListingQuery.select(SelectionRequest)`;
  - `Filters` estendido (idade mínima, operadores nos cinco campos);
  - a transação da gravação da coleta limitada a 2 min.
  
  Histórias: US1.3. Requisitos: NFR4.3, NFR4.7.
- [x] **Step 12 — Testes do modelo resolvido.** `MarketTokenResolvedRefresherIT` com os cinco casos de PD-1 e `MarketSelectionQueryIT`:
  - regras GTE e LTE;
  - campo `NULL`, velho ou sem avaliação fica de fora;
  - no máximo 11 linhas;
  - o `list` da tela do Scanner não muda.
  
  Também `DiscoveryListingMeasurementIT`: semente de PD-4, plano e p95 só no log.
- [x] **Step 13 — Filtro padrão.** Implementar `discovery.api.DefaultFilterQuery.current()` e o repositório, e `GET /api/v1/discovery/default-filter` (com sessão). Escrever os testes: `DefaultFilterQueryIT` e `DefaultFilterControllerTest` (401 sem sessão, 200 com as cinco regras e as versões).

### Ciclo do worker (implementar e depois testar)

- [x] **Step 14 — Leitura prévia e ciclo.** Implementar:
  - `DiscoverySelectionReader`: transação `readOnly` com `statement_timeout` de 1 s e `SelectionFingerprint`;
  - a passagem do `SelectionSnapshot` ao `CycleRunner` antes da transação;
  - dentro da transação, a comparação da impressão depois do `lockBot`;
  - `CycleMarketReader.listed` sem `Filters.none()` para regras.
  
  Histórias: US1.3, US1.5. Requisitos: NFR4.5, NFR4.6, NFR4.8, NFR5.7.
- [x] **Step 15 — Testes do ciclo.**
  - `DiscoverySelectionReaderTest`: os contadores de PD-5 e o tempo esgotado.
  - `DiscoveryCycleIT`: o ciclo PAPER em descoberta compra pela barreira com a chave de idempotência atual; ciclo vazio; `pg_sleep` na seleção dá `LISTING_UNAVAILABLE` sem abortar a escrita; troca de seleção dá `SELECTION_CHANGED`; falha da transação não deixa registro.
  - `DiscoveryRealRulesIT`: bot REAL com regras pelo caminho novo, `EXIT_ONLY` e 0 chamadas ao TxSigner e ao KMS.
  - `DiscoveryTenantIT`: o registro vai para o tenant certo.

### API da seleção (implementar e depois testar)

- [x] **Step 15a — Rotas.** Implementar:
  - `PUT /api/v1/bots/{botId}/selection`, com `IdempotentOperation.BOT_SELECTION_CHANGE` e atualização condicional na versão (409);
  - `GET /api/v1/bots/{botId}/selection/last-cycle`;
  - a seleção com `kind` no `PUT /draft`;
  - o `BotCreationFact` no `POST /bots`;
  - o evento `BOT_SELECTION_CHANGED` só quando a seleção muda;
  - os códigos `BOT_SELECTION_INVALID`, `BOT_STATE_FORBIDS_EDIT` e `BOT_CONFLICT`;
  - `SelectionBodyLimitFilter` e o caso `PAYLOAD_TOO_LARGE` no advice.
  
  Histórias: US1.1, US1.2, US1.4.
- [x] **Step 16 — Testes da API.**
  - `SelectionControllerIT`: os estados permitidos e recusados; 409 de versão; replay da `Idempotency-Key`; evento só com mudança, inclusive troca de mints; 404 de outra conta igual a id inexistente; `tenantId` no corpo dá 422.
  - `SelectionBodyLimitIT`: 413 por `Content-Length` e por `chunked`; o maior rascunho válido com menos de 4 KB.
  - `LastCycleControllerIT`.
  - `SelectionLogTest`: só `botId`, `kind` e `correlationId` no log.

### Contrato

- [x] **Step 17 — OpenAPI.** Atualizar `apps/api/openapi/openapi-guest.yaml` (`TokenSelection.kind`, as três rotas novas, os quatro códigos de erro). Regenerar e conferir com `GuestOpenApiContractTest`. Rodar `pnpm --dir apps/web check:api` para gerar os tipos. Requisitos: NFR9.1.

### Métricas e alertas (implementar e depois testar)

- [x] **Step 18 — Métricas e jobs.** Implementar:
  - `DiscoveryMetrics`, com os gauges iniciados em 0 nos dois modos;
  - `DiscoveryStarvationJob` em duas leituras, cada uma no módulo dono;
  - `cycleSelectionPurge` com `RetentionEnforcerDeclaration` e a regra `CYCLE_SELECTION_RECORDS` no `RetentionCatalog`;
  - `bot.active_since` gravado em `start` e `resume`.
  
  Histórias: US1.3. Requisitos: NFR5.1 a NFR5.5, NFR4.10.
- [x] **Step 19 — Testes das métricas e dos jobs.**
  - `DiscoveryMetricsTest`: nomes, tipos e nenhum rótulo de bot, tenant ou mint.
  - `DiscoveryStarvationIT`: os quatro bots de OD-2 e o modo ausente gravado como 0.
  - `DiscoveryStarvationMeasurementIT`: plano e p95 só no log.
  - `CycleSelectionPurgeIT`: só os registros com mais de 30 dias saem.
  - `ActiveSinceTest`.
- [x] **Step 20 — Regras de alerta.** Criar `infra/observability/discovery-alerts.yml` e `infra/observability/tests/discovery-alerts.test.yml` com os quatro alertas de OD-3 (dispara e não dispara). Conferir à mão com `promtool check rules` e `promtool test rules`. Requisitos: NFR5.11 a NFR5.13.

### Arquitetura

- [x] **Step 21 — ArchUnit.** Acrescentar a `BotsArchitectureTest` e `PnlViewsArchitectureTest`:
  - `SYSTEM_TASKS_ONLY_IN_WORKER`;
  - as classes novas da seleção na regra `ONLY_THE_404_PATH_ASKS_OTHER_TENANTS`;
  - o módulo `discovery`: só `api` visto de fora; o domínio sem infraestrutura;
  - `decision.api` como única entrada do `cycle_selection_record`;
  - relógio injetável nas classes novas;
  - nenhum `FOR UPDATE` na leitura prévia.
  
  Rodar a classe. Requisitos: NFR3.3, NFR3.11, NFR7.1, NFR4.8.

### App web (implementar e depois testar)

- [x] **Step 22 — Telas.** Implementar no `apps/web/src/features/bots/`:
  - `SelectionStep`, com "Descoberta automática" marcada e as cinco regras do filtro vigente;
  - `BotFilterPanel` e `LastCycleTokens`, com "Ainda procurando tokens.", "Nenhum token passou no filtro no último ciclo." e `unknown` escrito;
  - `EditSelectionDialog`, desativado em `ACTIVE`/`CLOSING_PENDING` com "Pause o bot para editar a seleção.".
  
  Usar `TableScroll` e `data-testid` nos controles; nenhum texto que prometa lucro. Histórias: US1.1, US1.2, US1.4. Requisitos: NFR6.1, NFR6.2.
- [x] **Step 23 — Testes do Jest.** `SelectionStep.test.tsx`, `BotFilterPanel.test.tsx`, `LastCycleTokens.test.tsx` e `EditSelectionDialog.test.tsx`, cobrindo:
  - os estados de carregando, erro com "Tentar de novo" e `unknown`;
  - o teclado e os rótulos;
  - a ordem fixa dos cinco campos;
  - a lista de textos proibidos.
  
  Ajustar `BotCreate.test.tsx` e `BotDetail.test.tsx` à seleção nova.

### Ponta a ponta e carga

- [x] **Step 24 — Spec `zz-discovery-paper`.** Criar `e2e/zz-discovery-paper/discovery-paper.spec.ts`:
  - cria um bot PAPER em descoberta pelo assistente, sem mint nem regra;
  - ativa o bot e espera o ciclo com o adaptador de mercado simulado;
  - confere na tela os filtros em uso e os tokens do último ciclo, sem `unknown` e no máximo 10;
  - confere a largura de 360 px.
  
  O spec não entra no `verify.sh`: o responsável o acrescenta depois de `zz-paper-real-unico`. Histórias: US1.1, US1.2, US1.3.
- [x] **Step 25 — Cenário `u5`.** Em `scripts/load/load-test.mjs`:
  - 1 bot em descoberta por pessoa;
  - 25 tokens sintéticos que passam no filtro v1;
  - p95 por tipo de seleção, mínimo de 500 ciclos e 80% de ciclos com token;
  - portões (a) e (b) de NFR4.1.
  
  `CycleTimings` e `CycleStopwatch` passam a receber o tipo de seleção. Testes com `node:test` em `scripts/load/load-test-u5-discovery.test.mjs`. Requisitos: NFR4.1, NFR4.2.

### Fechamento

- [x] **Step 26 — Cobertura e suíte da Unit.** Rodar todos os comandos de `unit-test-instructions.md`, `mvnw verify` do backend com JaCoCo e `pnpm --dir apps/web test --coverage`. Confirmar o piso de 80% nos dois, sem mudar nenhum limite. Registrar no resumo o que não rodou, com o motivo.
- [x] **Step 27 — Documentação e rastreabilidade.** Javadoc das interfaces novas e do `docs/runbooks/` (rollback por imagem, seção da U1). Os arquivos `code-summary.md`, `traceability.json` e `source-manifest.json` são escritos pelo orquestrador depois da geração.

## Rastreabilidade das histórias

| História | Passos |
|---|---|
| US1.1 Criar bot PAPER em descoberta | 3, 7, 8, 13, 15a, 16, 22, 23, 24 |
| US1.2 Ver filtros e tokens do último ciclo | 13, 15a, 16, 22, 23, 24 |
| US1.3 Ciclo do bot em descoberta | 3, 5, 6, 11, 12, 14, 15, 18, 19, 24, 25 |
| US1.4 Filtros próprios e voltar ao padrão | 4, 7, 8, 15a, 16, 22, 23 |
| US1.5 Posições abertas só para saída | 5, 6, 14, 15 |

## Assumptions & Open Questions

1. O spec `zz-discovery-paper` e as regras de alerta ficam prontos no repositório, mas entram no `verify.sh` e no `ci.yml` pelas mãos do responsável, que é o único que altera esses arquivos (`team.md`).
2. Os números de migração 0028 a 0031 supõem que nenhuma migração nova entre antes da U1; se entrar, a numeração segue a próxima livre.
