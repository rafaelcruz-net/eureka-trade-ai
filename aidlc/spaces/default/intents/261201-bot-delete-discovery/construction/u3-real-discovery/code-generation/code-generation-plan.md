# Plano de geração de código — U3 `u3-real-discovery`

## Summary

- Builds: descoberta automática no REAL: aceite obrigatório no assistente e na edição da seleção, gravado e auditado; lista de bloqueio aplicada na leitura dos candidatos, com contagem e `BLOCKLIST_UNAVAILABLE` sem compra; telas M3 e M10
- Touches: `apps/api` (módulos `bots`, `marketdata`, `decision`, `riskcontrol.api`, migração 0033, executor de recusas renomeado, ArchUnit), `apps/api/openapi/openapi-guest.yaml`, `apps/web/src/features/bots/`, `apps/web/e2e/zz-real-discovery/`, `scripts/load/real*.mjs`, `docs/runbooks/real-discovery.md`
- Tests: cerca de 80 testes; unidade e integração no backend (JUnit, Testcontainers, ArchUnit), Jest nas telas, 1 spec Playwright e os testes `node:test` do cenário `real`; os da seleção com a lista de bloqueio e das regras do aceite são escritos antes do código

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

- **Testes antes do código** (ordem do contrato):
  - a seleção de tokens da descoberta automática no REAL: a lista de bloqueio, a exclusão antes do corte, a contagem, `BLOCKLIST_UNAVAILABLE` sem compra e a saída de token bloqueado;
  - as regras do aceite, porque decidem o que um bot REAL compra sozinho (risco R1);
  - a idempotência e o "REAL desligado por padrão".
- **Demais camadas** (rotas, telas, métricas, ArchUnit, carga e runbook): implementar e testar em seguida.
- **Cada passo** marca a sua caixa ao terminar.

## Passos

### Estrutura e testes prontos para rodar

- [x] **Step 1 — Comando de teste.** Conferir que o Maven roda um teste isolado e que o Jest roda um arquivo:
  - em `apps/api`: `./mvnw -q -Dtest=RealDiscoveryAcceptancePolicyTest -Dsurefire.failIfNoSpecifiedTests=false test`;
  - `corepack pnpm@10.18.3 --dir apps/web exec jest src/features/bots/BotWizard.test.tsx`.

  Os comandos ficam em `unit-test-instructions.md`.
- [x] **Step 2 — Migração.** `db/changelog/changes/0033-real-discovery-acceptance.sql` e a inclusão no `db.changelog-master.yaml`, com rollback em cada changeset (RD-4, SD-4). Ela cria:
  - a tabela `bot_real_discovery_acceptance`, com chave estrangeira com cascata para `bot`, `CHECK` de `origin` e índices `(bot_id)` e `(tenant_id)`;
  - os gatilhos `BEFORE UPDATE` e `BEFORE TRUNCATE`, com `GRANT SELECT, INSERT` à aplicação e `REVOKE TRUNCATE`, no padrão da 0018;
  - no registro de seleção do ciclo, `blocked_removed integer NOT NULL DEFAULT 0 CHECK (>= 0)` e `unavailable_detail text NULL CHECK (IN ('BLOCKLIST'))`, sem mudar a restrição de `outcome`.

  Os nomes da tabela e da restrição do registro são lidos da migração da U1 antes de escrever. Testes: `Migration0033IT` (changesets, padrões dos registros antigos, UPDATE, DELETE direto e TRUNCATE recusados com o papel da aplicação, cascata do rascunho apagado) e os testes de migração existentes com os changesets novos (`AnonymizationMigrationIT`, `Migration0026IT` e os que contam changesets). (NFR10.1, NFR3.5)

### Regras do aceite (testes antes do código)

- [x] **Step 3 — Testes da política.** `bots/domain/RealDiscoveryAcceptancePolicyTest`, escrito antes do código, a partir de BR1.1, BR1.2, BR1.4, BR1.6, BR1.7 e BR1.9:
  - PAPER em DISCOVERY: `NOT_REQUIRED`, campo normalizado para `false`;
  - REAL em CUSTOM_RULES ou TOKENS: `NOT_REQUIRED`;
  - REAL em DISCOVERY nas etapas 1, 2 e 4: `NOT_REQUIRED`;
  - REAL em DISCOVERY na etapa 3, sem o campo ou com `false`: `MISSING`;
  - REAL em DISCOVERY na etapa 3 com `true`: `ACCEPTED`;
  - edição da seleção para DISCOVERY sem e com o aceite, também quando a seleção não muda;
  - ativação sem nenhum aceite gravado: `MISSING`.
- [x] **Step 4 — Política.** `bots/domain/RealDiscoveryAcceptancePolicy` (pura, sem infraestrutura) e o resultado `AcceptanceDecision`. Rodar o Step 3 até ficar verde.
- [x] **Step 5 — Testes de integração do aceite.** `bots/application/RealDiscoveryAcceptanceIT`, escrito antes da mudança no serviço:
  - a etapa 3 de um rascunho REAL em descoberta sem o aceite responde 422 `REAL_DISCOVERY_ACCEPTANCE_REQUIRED`, o rascunho fica em `DRAFT` e não há linha de aceite;
  - com o aceite, o bot fica `VALIDATED`, com uma linha `WIZARD_VALIDATE` e o evento `REAL_DISCOVERY_ACCEPTED`;
  - a etapa 1 grava a descoberta sem aceite;
  - `PUT /selection` para DISCOVERY sem o aceite responde 422 e o bot não muda;
  - com o aceite, grava a linha `EDIT_SELECTION`;
  - o "Salvar" sem mudança grava só o aceite, sem subir a versão;
  - CUSTOM_RULES e TOKENS não pedem aceite;
  - `start` sem aceite (linha apagada à força com o papel do Liquibase) responde 422;
  - tenant e pessoa vêm do token, nunca do corpo;
  - bot de outra conta responde 404 sem aceite;
  - a mesma `Idempotency-Key` repetida não cria segundo aceite;
  - o campo ignorado não muda a comparação da idempotência.
- [x] **Step 6 — Serviço, repositório e erro.** Fazer o Step 5 ficar verde:
  - `ErrorCode.REAL_DISCOVERY_ACCEPTANCE_REQUIRED` (422);
  - `realDiscoveryAccepted` em `DraftInput` e em `BotConfigValidator.RawSelection`;
  - `SelectionValidator` sem a recusa da U1 para REAL em descoberta, e `validate` do `BotCommandService` sem a violação da U1;
  - `BotCommandService` chamando a política sob a trava, na etapa 3, em `changeSelection` (o atalho de seleção igual não pula o aceite) e em `start`/`resume`;
  - `JdbcRealDiscoveryAcceptanceRepository`, com `TenantScope` em todo método;
  - o evento `AuditActions.REAL_DISCOVERY_ACCEPTED` pelo `AuditEventPublisher` na transação do comando.

  (US4.1; BR1.1 a BR1.10; NFR3.1 a NFR3.4, NFR3.6)
- [x] **Step 7 — Disputa e atomicidade.** `RealDiscoveryAcceptanceRaceIT`: duas edições com `CyclicBarrier` e duas conexões terminam com um 200, um 409 `BOT_CONFLICT` e um aceite novo. Uma falha injetada depois do aceite não deixa linha. (NFR4.13)

### Auditoria das recusas

- [x] **Step 8 — Executor de recusas.** Renomear o `DeletionAuditExecutor` para `BotRefusalAuditExecutor`:
  - thread `bot-refusal-audit-1`;
  - operação recusada nova, `REAL_DISCOVERY_ACCEPTANCE`, com o evento `REAL_DISCOVERY_ACCEPTANCE_MISSING`, entregue depois do rollback, e a impressão digital `SHA-256("REAL_DISCOVERY_ACCEPTANCE_MISSING|<route>|<botId>")`;
  - `bot_deletion_audit_failures` com as etiquetas `cause` e `operation`, todas pré-registradas, e `auditFailed(cause, operation)`.

  Os testes da U2 são renomeados junto (`DeletionAuditExecutorTest` para `BotRefusalAuditExecutorTest`, e as referências em `AuditLanesIT` e `BotDeletionMetricsTest`). Testes novos:
  - 5 recusas em 1 minuto gravam 1 evento e contam 5;
  - outra rota, pessoa ou bot grava de novo;
  - uma fila cheia não muda a resposta 422.

  (NFR3.7, NFR3.8; Q1 do NFR Design)

### Seleção do REAL em descoberta (testes antes do código)

- [x] **Step 9 — Testes da seleção com a lista.** Escritos antes do código, a partir de BR2.1 a BR2.6 e BR2.8:
  - `bots/worker/RealDiscoverySelectionReaderTest`, unidade com dublês:
    - a ordem filtro, lista e candidatos;
    - só REAL em DISCOVERY lê a lista;
    - PAPER e REAL fora da descoberta, nenhuma leitura;
    - falha da lista dá `BLOCKLIST_UNAVAILABLE`;
    - falha do filtro e da lista juntos dá `FILTER_UNAVAILABLE`;
    - os mints vão em `excludedMints`.
  - `marketdata/.../CandidatesExcludedMintsIT`, com PostgreSQL real:
    - 15 tokens que passam no filtro, 6 deles bloqueados, devolvem os 11 melhores por liquidez sem nenhum bloqueado e `excludedCount = 6`;
    - sem exclusão, a consulta é igual à de hoje;
    - nunca um bloqueado com `unknown`.
  - `RealDiscoverySelectionFailuresIT`: cada passo falhando grava o estado certo, sem ordem de compra e com a saída avaliada.
  - `RealDiscoveryBlockedExitIT`: a posição aberta num token bloqueado é avaliada para saída, mesmo com a lista falhando.
  - `CycleSelectionRecordCompatibilityIT`: o registro com a lista indisponível é gravado como `LISTING_UNAVAILABLE` com o detalhe `BLOCKLIST` e é lido de volta como `BLOCKLIST_UNAVAILABLE`. O mapeamento da versão anterior (`SelectionStatus.valueOf` sobre os valores de antes da U3) lê a linha sem erro.
- [x] **Step 10 — Leitura, consulta e registro.** Fazer o Step 9 ficar verde:
  - `RealRiskGate.blockedSolanaMints()` (`MANDATORY`, `readOnly`, só o mint com `chain = 'solana'`) no `TransactionalRealRiskGate`;
  - o passo novo no `DiscoverySelectionReader`, com `REQUIRES_NEW` e `applyTimeout()`;
  - `SelectionSnapshot` com `BLOCKLIST_UNAVAILABLE` e `blockedRemoved`;
  - `MarketListingQuery.SelectionRequest.excludedMints` e o resultado com `excludedCount`, com `<> ALL(:excluded)` e a contagem por janela numa instrução;
  - `CycleMarketReader.candidates(rules, now, excluded)`;
  - `decision.api.SelectionStatus.BLOCKLIST_UNAVAILABLE` tratado como as outras falhas;
  - `CycleSelectionHistory.NewRecord.blockedRemoved`, com o `CycleRunner` levando a contagem da leitura ao registro;
  - o repositório do registro gravando e lendo `unavailable_detail`.

  (US4.2; BR2.1 a BR2.6, BR2.8; NFR3.9, NFR4.5, NFR4.6, NFR4.11, NFR4.12)
- [x] **Step 11 — Controles do REAL e REAL desligado.** `RealDiscoveryBuyThroughBarrierIT`, no validador local com o REAL ligado:
  - um bot REAL em descoberta compra um token descoberto pela barreira, pelo teto, pela deduplicação e pela política do TxSigner;
  - com a lista furada à força, a barreira ainda recusa com `TOKEN_NOT_ELIGIBLE`/`BLOCKED`.

  O teste obrigatório "REAL desligado por padrão" ganha um bot REAL em descoberta: sem carteira, sem assinatura e sem pedido ao KMS. (AC4.2.3, AC4.2.4; BR2.7, BR2.9; NFR3.10)
- [x] **Step 12 — Separação dos modos.** No ciclo PAPER em descoberta, zero chamadas à lista e `blockedRemoved = 0`, por `PaperDiscoveryIgnoresBlockListIT`. (BR2.5; NFR2.1)
- [x] **Step 13 — ArchUnit.**
  - `ONLY_SELECTION_READER_READS_BLOCKED_MINTS`: só o `DiscoverySelectionReader` chama `blockedSolanaMints()`, com uma amostra que viola;
  - a regra de tenant do `bots` cobrindo o repositório novo;
  - as regras atuais verdes.

  (NFR3.3)

### Medidas sem portão

- [x] **Step 14 — Planos e tempos.**
  - `RealDiscoveryCandidatesPlanIT`: `EXPLAIN` com 1.000 e 1.001 mints. Com 1.001, aceita seleção sem bloqueados ou `LISTING_UNAVAILABLE`/`BLOCKLIST_UNAVAILABLE` sem compra.
  - `RealDiscoveryAcceptancePlanIT`: índice com 10.000 aceites.
  - `RealDiscoveryAcceptanceTimingIT`: p95 da etapa 3 e da seleção, depois de esperar o pool de blocos do P&L ficar livre.

  Todos sem portão de tempo. (NFR4.4, NFR4.7, NFR4.8, NFR4.9)

### Observabilidade e contrato

- [x] **Step 15 — Métricas e logs.**
  - `bots/infra/RealDiscoveryAcceptanceMetrics` (`bot_real_discovery_acceptances{origin}` e `bot_real_discovery_acceptance_refusals{route}`, pré-registradas);
  - `discovery_cycle_unavailable` com a razão nova;
  - `discovery_blocked_removed{mode}`;
  - as linhas de log do OD-2.

  Testes: `RealDiscoveryAcceptanceMetricsTest`, o teste das métricas do ciclo REAL em descoberta (`mode=REAL`) e o teste de log sem mint bloqueado, motivo, autor, nome do bot nem chave. (NFR5.1 a NFR5.4; NFR3.8)
- [x] **Step 16 — Contrato.** `openapi-guest.yaml`:
  - `realDiscoveryAccepted` no corpo do rascunho e da seleção;
  - o 422 `REAL_DISCOVERY_ACCEPTANCE_REQUIRED` nas duas rotas e no comando `start`;
  - tipos do `apps/web` regenerados (`schema.d.ts`).

  Testes: `GuestOpenApiContractTest` e o `check:api`. (NFR9)

### Telas (implementar e testar)

- [x] **Step 17 — Confirmação do assistente (M3).** No `BotWizard`, com REAL e "Descoberta automática", a confirmação mostra o aviso fixo e a caixa obrigatória, desmarcada. O botão de concluir fica desativado, com o motivo em `aria-describedby`. A caixa se desmarca ao voltar, trocar o modo ou trocar a seleção. A etapa 3 envia `realDiscoveryAccepted: true`, e o 422 mostra a mensagem. Testes no `BotWizard.test.tsx`:
  - aviso só no REAL em descoberta;
  - botão desativado;
  - desmarcar ao voltar;
  - envio com o campo;
  - mensagem do 422;
  - PAPER sem aviso.

  (US4.1; BR3.1, BR3.3, BR3.4)
- [x] **Step 18 — Edição da seleção (M10).** No editor da seleção, para bot REAL com "Filtro padrão", aparecem o aviso e a caixa desmarcada a cada abertura, com "Salvar" desativado até marcar. O envio leva o campo, e o 422 mostra "Confirme que entende que o bot escolhe sozinho os tokens antes de salvar.". Testes no arquivo de teste do editor:
  - aviso só no REAL;
  - caixa desmarcada a cada abertura;
  - "Salvar" desativado;
  - mensagem do 422;
  - CUSTOM_RULES sem aviso.

  (US4.1; BR3.2 a BR3.4)
- [x] **Step 19 — Spec de ponta a ponta.** `apps/web/e2e/zz-real-discovery/real-discovery.spec.ts`, no validador local:
  - criar um bot REAL em descoberta pela M3: sem a caixa o botão não envia, e com a caixa o bot fica validado;
  - bloquear um mint do filtro pela tela do administrador;
  - conferir que ele não aparece em "Tokens do último ciclo";
  - conferir 360 px sem rolagem lateral;
  - parar o bot no fim.

  O responsável acrescenta a pasta ao `verify.sh` depois de `e2e/zz-bot-deletion`. (US4.1, US4.2; BR3.5)

### Carga, documentação e rastreabilidade

- [x] **Step 20 — Cenário `real`.**
  - `scripts/load/real.mjs`: o bot 2 de cada carteira em descoberta, com o aceite pela etapa 3, e 50 mints bloqueados pela rota do administrador, 20 deles entre os candidatos; o relatório traz as duas contagens.
  - `scripts/load/real-stats.mjs`: grupos por `selection=<kind>` e o portão da razão 1,2 com 500 ciclos, importando a função de `u5-discovery.mjs`.
  - Testes `node:test` em `load-test-real.test.mjs`.

  (NFR4.1, NFR4.2, NFR4.10)
- [x] **Step 21 — Runbook.** `docs/runbooks/real-discovery.md` com:
  - o primeiro uso só na carteira do fundador, com teto baixo;
  - a leitura das métricas;
  - o rollback: desligar o REAL, voltar as imagens, a consulta só de leitura dos bots REAL em descoberta, pausá-los antes de religar o REAL numa versão anterior e o roteiro do ensaio.
- [x] **Step 22 — Registros.** `code-summary.md`, `traceability.json` (uma linha por AC, BR e NFR, no formato do verificador) e `source-manifest.json` desta Unit.

## Rastreabilidade das histórias

| História | Passos |
|---|---|
| US4.1 — criar bot REAL em descoberta com aceite | 2 a 8, 13, 15 a 19 |
| US4.2 — descoberta no REAL com os controles do REAL | 2, 9 a 15, 19, 20 |
| Operação (rollback, primeiro uso) | 21 |

## Assumptions & Open Questions

1. [assumption] O nome exato do arquivo de teste do editor da seleção (M10) é lido do `apps/web` no Step 18. A U1 o criou junto do `EditSelectionButton`.
2. [assumption] O `RealDiscoveryBuyThroughBarrierIT` usa a mesma base dos testes de integração REAL que já sobem o validador local. Se ele só rodar pelo `verify.sh`, a prova da compra fica no spec do Step 19, e o IT testa a barreira com o TxSigner simulado.
