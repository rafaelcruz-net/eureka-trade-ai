# Plano de Geração de Código — U5 `u5-admin-filter`

## Summary

- Builds: versão nova do filtro padrão pelo admin (com mínimos, conflito, confirmação ao afrouxar e auditoria), metas do beta e a amostra da CoinGecko
- Touches: `discovery`, `administration`, leituras novas em `bots`, `identity`, `ledger` e `riskassessment`, regras ArchUnit, `openapi-admin.yaml`, telas M9 e de metas do `apps/admin`, spec `zz-admin-default-filter` e `scripts/record-coingecko-sample.sh`
- Tests: cerca de 60 — unitários (política e metas), integração (rotas, idempotência por recusa, auditoria, concorrência, desempenho), ArchUnit, contrato, Jest das duas telas e um spec de ponta a ponta

Base: `functional-design/` (entities.md, rules.md BR1.1 a BR6.5, functional-spec.md F1 a F7), `nfr-requirements/` (NFR1.1 a NFR11.2), `nfr-design/` (SD-1 a SD-7, PD-1 a PD-3, SC-1 a SC-3, RD-1 a RD-6, OB-1 a OB-3), `infrastructure-design/` (infrastructure-specification.md, monitoring-design.md, cicd-pipeline.md), `inception/units-generation/unit-of-work.md` (U5), `inception/user-stories/stories.md` (US5.1 a US5.4), `inception/requirements-analysis/requirements.md` (FR3, FR10, NFR11) e `inception/contract-design/contract-summary.md` (C5, C6, C8, C10).

## Decisões levadas das revisões e do fundador

Estas decisões corrigem ou completam o texto dos estágios de desenho e valem para o código:

1. **Idempotência:** `IdempotentOperation.ADMIN_DEFAULT_FILTER_VERSION` nova, com escopo por tenant e administrador (`IdempotencyScope.authenticated`). A mesma chave com corpo diferente responde 409 `IDEMPOTENCY_CONFLICT`, e não 422 como a BR1.8 dizia. Toda recusa de domínio é lançada dentro da ação, e o rollback desfaz a chave. A tela gera uma chave nova a cada envio.
2. **Auditoria:** `DEFAULT_FILTER_VERSION_CREATED` é publicada pelo `discovery.infra` na transação do INSERT. As recusas são auditadas por `administration.infra.FilterRefusalAudit`, numa transação própria (`REQUIRES_NEW`) e síncrona. Se essa auditoria falha, a resposta continua sendo o 4xx e a falha vira um log ERROR. As duas ações entram em `AuditActions`.
3. **Exceção estreita no ArchUnit (decisão do fundador):** `U8ArchitectureTest.NO_LEDGER_PNL_OR_PAPER` (AC7.4.2) libera só `com.memetrade.ledger.api.PaperFirstOrder`, que devolve só a data da primeira ordem executada por bot. Todo o resto do `ledger`, do `pnl` e do `decision` continua proibido ao admin, com um teste que prova isso.
4. **Metas:** "bot criado" é o bot que saiu do rascunho (o `bot_creation_fact` é gravado nesse momento). Contas anonimizadas ficam fora. A primeira ordem é a primeira `paper_order` com status `FILLED` ou `PARTIALLY_FILLED`, pelo `created_at` da ordem. Só a parcela em descoberta tem limite (0,5); os outros dois indicadores mostram `NO_THRESHOLD`.
5. **Sem migração:** o índice `paper_order_bot_created_idx` já existe.
6. **Amostra da CoinGecko:** o script e o teste são entregas desta Unit. O teste só entra no repositório junto com a amostra que o fundador grava, para a CI não ficar vermelha nem pular um teste. A pendência bloqueia os convites.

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

Aplicação à U5: nenhuma regra da U5 está na lista de testes antes do código (núcleo financeiro, dados pessoais, carteira, seleção da descoberta, exclusão). Por isso cada camada é implementada e, em seguida, testada. Os testes obrigatórios por risco que tocam a U5 entram: "a mudança do filtro padrão é auditada e só o papel ADMIN consegue fazê-la" (passo 7) e "separação entre REAL e PAPER" (passos 5 e 9).

## Passos

### Preparação

- [x] **Passo 1 — Estrutura e esqueleto de produção.** Criar `IdempotentOperation.ADMIN_DEFAULT_FILTER_VERSION` (`"admin.discovery.default-filter-version"`, `Retention.DEFAULT`). Acrescentar `DEFAULT_FILTER_VERSION_CREATED` e `DEFAULT_FILTER_VERSION_REFUSED` em `audit.api.AuditActions`. Criar as interfaces vazias nos pacotes `api`: `discovery.api.DefaultFilterCommands`, `bots.api.DiscoveryUsage`, `identity.api.FirstLogin`, `ledger.api.PaperFirstOrder` e `riskassessment.api.RiskBandLimits`. (US5.1 a US5.4; C6, C8, C10; SD-3, SD-4, OB-3)
- [x] **Passo 2 — Executores de teste.** Conferir que os comandos de `unit-test-instructions.md` rodam no backend (`./mvnw` com `-Dtest`/`-Dit.test`) e no `apps/admin` (`corepack pnpm@10.18.3 --dir apps/admin exec jest <caminho>`) antes do primeiro teste. (NFR8.2)

### Backend — domínio e leituras (implementar a camada, depois testar)

- [x] **Passo 3 — Política da versão nova (`discovery.domain.DefaultFilterPolicy`).** Função pura `check(draft, current, riskLimit)`, que devolve `Accepted(version, loosened)` ou `Violations`. Ordem das conferências: forma (BR1.2), mínimos (BR1.3), versão base (BR1.5), valores iguais (BR1.6) e afrouxamento (BR2.1). Comparação decimal com `compareTo`. Em seguida, `DefaultFilterPolicyTest`, com 8 casos: cada campo um passo abaixo e exatamente no mínimo; risco acima de `mediumMax`; operador trocado; casas decimais em holders, idade ou risco; base antiga; valores iguais com escala diferente (50000 e 50000.00); afrouxar um campo e apertar outro conta como afrouxamento. (US5.2; BR1.2, BR1.3, BR1.5, BR1.6, BR2.1; NFR3.4; SD-2)
- [x] **Passo 4 — Pesos ativos (`riskassessment.api.RiskBandLimits`).** Implementar `active()` no `riskassessment.infra`, com a versão ativa do conjunto de pesos e o seu `mediumMax`, sem `HttpServletRequest`. Sem versão ativa ou com o banco ilegível, lança a exceção que a API traduz em 503 `RISK_WEIGHTS_UNAVAILABLE`. Em seguida, `RiskBandLimitsIT` com 3 casos: ativa, sem ativa e troca de ativa. (BR1.4; NFR10.2; RD-2)
- [x] **Passo 5 — Contagem de afetados e fatos de criação (`bots.api.DiscoveryUsage`).** `countUsingDefaultFilter()` é uma consulta agregada com `count(*) filter (where market = ...)`, só para bots com seleção DISCOVERY e sem os excluídos, e devolve `{ paper, real }` sem total. `creationFacts(tenants, window)` lê `bot_creation_fact` junto com o modo do bot. Em seguida, `DiscoveryUsageIT` com 6 casos: bots PAPER e REAL contados separados; bot excluído fora; bots de filtros próprios e de tokens fora; rascunho em descoberta conta; nenhum campo de total na resposta; fatos de uma conta anonimizada fora. (US5.2, US5.4; BR2.2, BR4.6; NFR2.1, NFR3.10; PD-2)
- [x] **Passo 6 — Primeiro login e primeira ordem.** `identity.api.FirstLogin.guestFirstLogins()` lê `app_user.created_at` dos usuários `BETA_USER` não anonimizados. `ledger.api.PaperFirstOrder.firstOrderAt(botIds)` faz uma consulta com `bot_id = any(:ids)`, `status in ('FILLED','PARTIALLY_FILLED')` e `min(created_at)` agrupado por bot, só leitura. Em seguida, `FirstLoginIT` com 3 casos (convidado, ADMIN fora, anonimizado fora) e `PaperFirstOrderIT` com 5 casos: um por status de `paper_order` (`FILLED` e `PARTIALLY_FILLED` contam; `NOT_FILLED` e `CLOSE_PENDING` não), mais o `EXPLAIN` mostrando o uso de `paper_order_bot_created_idx` sem `Seq Scan`. (US5.4; BR4.3, BR4.4; NFR3.10, NFR4.10, NFR11.2; SC-2)

### Backend — criação, auditoria e rotas

- [x] **Passo 7 — Criação de versão no `discovery.infra` e orquestração no `administration`.** O `JdbcDefaultFilterRepository` implementa `DefaultFilterCommands.createVersion(baseVersion, rules, actor, confirmedChange)`, só com INSERT, e publica `DEFAULT_FILTER_VERSION_CREATED` na mesma transação. A violação da chave primária vira `FILTER_VERSION_CONFLICT`. `history()` devolve todas as versões. O `administration.application.DefaultFilterAdministration` orquestra: lê a vigente e os pesos, aplica a política, recontagem só ao afrouxar (409 `AFFECTED_COUNT_CHANGED` com `{ paper, real }`) e cria pelo `IdempotencyGuard`. O `administration.infra.FilterRefusalAudit` audita cada recusa em `REQUIRES_NEW`; se essa auditoria falha, mantém o 4xx e escreve um log ERROR. Logs INFO conforme OB-2. Em seguida, `DefaultFilterCreationIT` com 8 casos:
  - criação que aperta (201, com auditoria do anterior, do novo e do autor);
  - criação que afrouxa com a contagem certa;
  - contagem diferente (409, sem versão e com um evento de recusa);
  - contagem ausente;
  - falha da auditoria da criação (503 sem versão);
  - falha da auditoria da recusa (mantém o 4xx);
  - duas criações em paralelo a partir da mesma base (uma 201 e uma 409);
  - o autor vem do token, nunca do corpo.

  (US5.2; BR1.4, BR1.5, BR1.7, BR2.3, BR2.4, BR3.1, BR3.2; NFR3.2, NFR3.5, NFR3.7, NFR3.8, NFR4.12, NFR10.2, NFR10.5; SD-4, SC-3)
- [x] **Passo 8 — Rotas do admin (`AdminDiscoveryController`).** `GET /api/v1/admin/discovery/default-filter/versions`, `POST` da mesma rota (com `Idempotency-Key`) e `GET /api/v1/admin/discovery/affected-bots`. Cada método chama `AdminAccess.requireAdministrator`, e os erros saem em RFC 7807 com `code` e `correlationId`. Em seguida, `AdminDiscoveryControllerIT` com 8 casos:
  - 403 `FORBIDDEN_ROLE` para BETA_USER, com um `REQUEST_FORBIDDEN` auditado, e 401 sem sessão, nas três rotas;
  - o histórico traz a versão 1 e as versões criadas, a vigente marcada e o `riskBandLimit`;
  - a repetição com a mesma chave e o mesmo corpo de um 201 devolve o 201 guardado, sem segunda versão;
  - a mesma chave com corpo diferente responde 409 `IDEMPOTENCY_CONFLICT`;
  - para cada recusa (`FILTER_INVALID`, `FILTER_BELOW_MINIMUM`, `FILTER_UNCHANGED`, `FILTER_VERSION_CONFLICT`, `AFFECTED_COUNT_CHANGED`), a mesma chave e o mesmo corpo, depois de corrigido o estado, executam a ação de novo;
  - o ciclo completo: 409 `AFFECTED_COUNT_CHANGED`, confirmação com os números novos e uma chave nova, 201.

  (US5.1, US5.2; BR1.1, BR1.8; NFR3.1, NFR3.6, NFR3.14; SD-1, SD-3)
- [x] **Passo 9 — Metas do beta (`BetaGoalsCalculator` e `AdminBetaGoalsController`).** O `administration.domain.BetaGoalsCalculator` é uma função pura que recebe os primeiros logins, os fatos de criação, as primeiras ordens e "agora" (o `Clock`). Ela calcula a janela (BR4.1) e os três indicadores (BR4.2 a BR4.4), com parcelas `BigDecimal` de 4 casas `HALF_EVEN`. Só a parcela em descoberta tem limite (0,5); os outros dois indicadores ficam `NO_THRESHOLD`. Ela também monta as linhas por convidado com `accountRef` de 8 caracteres e a nota fixa (BR4.6). A rota `GET /api/v1/admin/beta-goals` faz três leituras. Em seguida:
  - `BetaGoalsCalculatorTest`, com 8 casos: sem convidado (`NO_DATA`); janela de 30 dias; parcela exatamente 0,5 é `MET`; convidado sem bot conta como não cumprido; 5 minutos cumpre e 6 não; 24 horas `YES`, `NO` e `PENDING`; bot REAL fora do indicador de 24 horas; nenhum total que some PAPER e REAL.
  - `AdminBetaGoalsControllerIT`, com 4 casos: 403 para BETA_USER; nenhum endereço de carteira na resposta; contagem fixa de consultas com 5 e com 20 convidados; conta anonimizada fora.

  (US5.4; BR4.1 a BR4.6; NFR2.1, NFR3.9, NFR3.10, NFR4.6, NFR7.1, NFR11.1; PD-2, RD-6)
- [x] **Passo 10 — Desempenho.** `AdminDiscoveryPerformanceIT` semeia o volume de beta (20 convidados, 200 bots, 2.000 ordens PAPER, 50 versões), faz 5 chamadas de aquecimento e 50 medidas, e confere o p95: histórico e afetados até 300 ms, criação até 500 ms, metas até 1 s. (NFR4.2 a NFR4.5; PD-3)

### Backend — arquitetura e contrato

- [x] **Passo 11 — Regras ArchUnit.** Mudanças em `U8ArchitectureTest.NO_LEDGER_PNL_OR_PAPER` e regras novas:
  - **Exceção estreita:** o `administration` pode depender só de `com.memetrade.ledger.api.PaperFirstOrder`. Um teste com uma classe de amostra mostra que outra classe do `ledger.api`, do `pnl` ou do `decision` continua proibida. O comentário da regra cita a decisão do fundador e o AC7.4.2.
  - **Chamadores restritos:** só `administration..` usa `DiscoveryUsage`, `FirstLogin` e `PaperFirstOrder`.
  - **Aresta nova:** o `discovery` pode depender de `audit.api` e de `riskassessment.api`.
  - **Sem UPDATE nem DELETE:** nenhum texto SQL com `update default_filter_version` ou `delete from default_filter_version` no `discovery.infra`.

  Cada regra ganha uma amostra que a viola. (NFR3.5, NFR3.13; SD-2, SD-7; decisão do fundador)
- [x] **Passo 12 — Contrato `apps/api/openapi/openapi-admin.yaml`.** Acrescentar as quatro rotas e os esquemas `DefaultFilterHistory`, `DefaultFilterVersionRequest`, `AffectedBots` e `BetaGoalsReport`. Documentar os códigos `FILTER_INVALID`, `FILTER_BELOW_MINIMUM`, `FILTER_UNCHANGED`, `FILTER_VERSION_CONFLICT`, `AFFECTED_COUNT_CHANGED`, `RISK_WEIGHTS_UNAVAILABLE`, `AFFECTED_COUNT_UNAVAILABLE` e `IDEMPOTENCY_CONFLICT`. Instantes em UTC; valores e parcelas em decimal como texto. Em seguida, rodar o teste de contrato do admin já existente com as rotas novas. (NFR9.1; C5)

### App admin

- [x] **Passo 13 — Tipos gerados.** Regenerar `apps/admin/src/lib/api/schema.d.ts` a partir do contrato e conferir com `check:api`. (NFR9.1)
- [x] **Passo 14 — Tela M9 (`apps/admin/src/app/filtro-padrao/page.tsx` e `features/default-filter/`).** A tela tem:
  - `h1`;
  - a versão vigente com as cinco regras;
  - o formulário preenchido com os valores vigentes, com validação de número e de mínimo abaixo de cada campo (o limite de risco vem do servidor);
  - o aviso fixo do próximo ciclo;
  - o histórico em tabela dentro de um `TableScroll`, criado em `apps/admin/src/components/` no mesmo desenho do `apps/web`;
  - o diálogo de confirmação ao afrouxar, com as contagens PAPER e REAL em linhas separadas e sem total, foco preso e Esc;
  - o tratamento de cada código da F4, e uma chave nova (`crypto.randomUUID()`) a cada envio;
  - um link no menu do `AdminLayout`.

  Em seguida, `DefaultFilterPage.test.tsx` com 8 casos: estados carregando, erro e vazio; mensagens de mínimo; apertar salva sem diálogo; afrouxar abre o diálogo com as duas contagens; 409 `AFFECTED_COUNT_CHANGED` reabre o diálogo com os números novos e uma chave nova; 409 de conflito recarrega e mantém o que foi digitado; rótulos visíveis; status em texto. (US5.1, US5.2; BR6.1 a BR6.3, BR6.5; NFR6.1, NFR10.4)
- [x] **Passo 15 — Tela de metas (`apps/admin/src/app/metas/page.tsx` e `features/beta-goals/`).** Três indicadores, cada um com parcela, numerador, denominador, limite quando existe, status em texto ("Atingida", "Não atingida", "Sem dados", "Sem limite definido") e pendentes no indicador de 24 horas. A janela é mostrada no fuso do navegador, junto com a nota fixa e a tabela por convidado em `TableScroll`. Em seguida, `BetaGoalsPage.test.tsx` com 5 casos: `NO_DATA`; `NO_THRESHOLD`; status nunca só por cor; nenhum total entre modos; nota fixa presente. (US5.4; BR6.4, BR6.5; NFR6.1)

### Ponta a ponta, amostra e documentação

- [x] **Passo 16 — Spec `apps/web/e2e/zz-admin-default-filter/admin-default-filter.spec.ts`.** Entra com a conta ADMIN do smoke e abre a M9 em 360 px sem rolar a página para o lado. Cria uma versão que aperta, confere o histórico e a auditoria, abre a tela de metas em 360 px e termina criando uma versão com os valores da versão 1. A linha nova do `scripts/verify.sh`, depois de `zz-real-close-delete`, é do responsável do projeto, como nas Units anteriores. (US5.1, US5.2, US5.4; NFR6.1, NFR8.2)
- [x] **Passo 17 — Amostra da CoinGecko.** Criar `scripts/record-coingecko-sample.sh`, que roda uma classe de teste de uso manual (`CoinGeckoSampleRecorder`, fora da suíte por padrão por uma propriedade obrigatória, não por `@Disabled`). A classe usa o `CoinGeckoHttp` existente com a chave lida só do ambiente (`.env` local) e grava `apps/api/src/test/resources/discovery/coingecko-sample.json` com fim de linha LF, sem a chave. Ela também roda o filtro v1 sobre a amostra e mostra a cobertura de cada campo. O `CoinGeckoSampleFilterTest` (pelo menos 1 token passa; nenhuma chave no arquivo) fica pronto nesta Unit, mas só entra no commit junto com a amostra que o fundador grava. Registrar a pendência "amostra da CoinGecko (FR3.5)" no relatório de validação do intent como bloqueio dos convites. (US5.3; BR5.1, BR5.2; NFR3.12, NFR7.2; SD-6)
- [x] **Passo 18 — Runbook e notas de operação.** Acrescentar ao `rollback-runbook.md` a linha "voltar o filtro = criar versão nova com os valores antigos; nenhuma versão é apagada". Registrar nas notas do intent:
  - a conferência, na janela pré-convites, de que o alerta `DiscoveryBotStarved` chega ao fundador na mainnet;
  - que o `deploy.yml` continua pendência do responsável.

  (NFR10.6; RD-5; monitoring-design.md)
- [x] **Passo 19 — Formatação, verificação e rastreabilidade.** Rodar `./mvnw spotless:apply`, o lint e a verificação de tipos do admin e os comandos da Unit. Escrever `code-summary.md`, `traceability.json` (no formato do verificador: uma linha por AC, BR e NFR da Unit, com um único arquivo existente por alvo OK) e `source-manifest.json`. (todas)

### Correção do Build and Test (loop-back 1)

- [x] **Passo 20 — Teste de captura de log e de `correlationId`.** Criar `apps/api/src/test/java/com/memetrade/administration/AdminDiscoveryLogsIT.java`, com um `ListAppender` do Logback nos loggers do `administration` e do `discovery`. O teste tem 4 casos:
  - uma versão criada gera uma linha INFO com versão, versão base, `loosened` e o id do administrador;
  - uma recusa gera uma linha INFO com o código;
  - nenhuma linha da U5 contém o endereço de carteira das contas semeadas, o token de sessão, o cabeçalho `Authorization` nem o nome da chave da CoinGecko;
  - o `correlationId` do corpo de cada erro (422, 409 e 403) é o mesmo da requisição e o mesmo do log da recusa.

  Só teste, sem mudança no código de produção. Se um caso mostrar que o código não faz o que a NFR pede, corrigir o código e registrar a correção no `code-summary.md`. Atualizar o `traceability.json` da U5 para apontar U5-NFR3.11, U5-NFR5.3 e U5-NFR5.5 ao teste novo, o `source-manifest.json` com o arquivo novo, e o `code-summary.md`. (NFR3.11, NFR5.3, NFR5.5; `build-and-test/test-results.md`, Loop-back 1)

## Mapa de histórias

| História | Passos |
|---|---|
| US5.1 — Ver o filtro padrão e o histórico | 1, 7, 8, 12 a 14, 16 |
| US5.2 — Mudar o filtro padrão com segurança | 1, 3 a 5, 7, 8, 10 a 14, 16 |
| US5.3 — Saber que a fonte real alimenta o filtro | 17 (os AC5.3.2 e AC5.3.3 já foram entregues pela U1 e pela U2) |
| US5.4 — Medir as metas do beta | 1, 5, 6, 9 a 13, 15, 16 |
