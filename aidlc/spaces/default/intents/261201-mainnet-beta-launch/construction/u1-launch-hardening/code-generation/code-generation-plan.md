# Plano de código — `u1-launch-hardening`

## Summary

- Builds: SP-07 (IP real do cliente por faixa CIDR) e SP-17 (TLS `verify-full` com o banco na API, no worker, no TxSigner, nas migrações e no bootstrap), mais o `WorkflowsTest` que aceita `id-token: write` só no job `deploy`
- Touches: `apps/api` (identity, shared.config, `application.yml`, `META-INF/spring.factories`), `apps/txsigner` (infra, `application.yml`, `META-INF/spring.factories`), três `Dockerfile` e três cópias de `global-bundle.pem`, `WorkflowsTest`
- Tests: cerca de 30 testes de unidade e de contexto (JUnit 5, ArchUnit), sem Testcontainers novo

Conversa: português (Brasil). Fontes: `nfr-design/security-design.md` e `performance-design.md`, `infrastructure-design/infrastructure-specification.md` desta Unit, `inception/units-generation/unit-of-work.md` e `inception/requirements-analysis/requirements.md` (FR3.1, FR3.2). A IaC (Terraform: conta única, Route 53, ACM, Cognito, WAF, DNS Firewall, variáveis das tarefas, `API_INTERNAL_ORIGIN` do admin) fica com o Environment Provisioning, não com este plano. O fundador autorizou mudar os três `Dockerfile` (API, TxSigner e `db-bootstrap`).

## Testing Contract

```json
{
  "version": 1,
  "methodology": "custom",
  "source": "team",
  "ordering": "No núcleo financeiro (limites de risco, ledger, P&L e deduplicação), na lógica de dados pessoais (anonimização, exclusão, novo aceite dos termos e expurgos) e na lógica da carteira do bot, do saque e da política de assinatura do TxSigner (inclusive os estados e a idempotência das ordens REAL) escrevemos os testes antes do código a partir da regra de negócio, e em todas as demais camadas implementamos cada camada testável e, em seguida, escrevemos e executamos os testes dessa camada.",
  "scope": "infra",
  "test_strategy": "standard",
  "project_type": "brownfield",
  "applicable_notes": [
    {
      "layer": "org",
      "text": "We treat tests as a first-class deliverable in every Bolt. The specific\nmethodology (TDD, BDD, ATDD, or classic test-after) is affirmed at\npractices-discovery and recorded in `team.md` under this heading with explicit\n`Methodology` and `Ordering` fields; Code Generation resolves those fields\nindependently from coverage, tooling, and scope notes.\n\nWhen no posture has been affirmed, our default per scope is:\n- **Methodology**: test-after\n- **Ordering**: implement each applicable testable layer, then write and run\n  that layer's tests.\n- `mvp`, `enterprise`, `feature`, `infra`, `classic` add an 80% line-coverage\n  floor and CI execution before merge.\n- `bugfix`, `security-patch` add a targeted regression for the specific\n  bug/vulnerability and require the existing suite to remain green.\n- `express` uses the Minimal strategy: requirement-driven unit tests (one per\n  requirement, with a happy-path floor per component); existing tests remain\n  green.\n- `poc`, `refactor`, `workshop` add no extra new-test floor and require the\n  existing suite to remain green.\n\nThe active `Test Strategy` still applies in every scope and determines test\nvolume/types. Scope floors are additive; they never reduce or replace the\nselected strategy.\n\nBuild and Test verifies defined coverage floors and affirmed quality targets;\nthey may not be weakened to make a step pass.\n\nAffirm a stricter posture in `team.md` if the team commits to one."
    },
    {
      "layer": "team",
      "text": "- **Methodology**: custom\n- **Ordering**: No núcleo financeiro (limites de risco, ledger, P&L e deduplicação), na lógica de dados pessoais (anonimização, exclusão, novo aceite dos termos e expurgos) e na lógica da carteira do bot, do saque e da política de assinatura do TxSigner (inclusive os estados e a idempotência das ordens REAL) escrevemos os testes antes do código a partir da regra de negócio, e em todas as demais camadas implementamos cada camada testável e, em seguida, escrevemos e executamos os testes dessa camada.\n- **Methodology evidence**: decisão do responsável do projeto na entrevista\n  (Q10, opção A). TDD no núcleo financeiro porque código gerado com IA tende a\n  passar em testes escritos depois sobre o próprio código; com o teste escrito\n  antes, ele valida o requisito e não a implementação. Test-after no restante\n  (UI, adaptadores, configuração) mantém o ritmo de um desenvolvedor solo. No\n  intent `261109-termos-lgpd` (Q5, opção A), a ordem de testes antes do código\n  foi estendida à lógica de dados pessoais. No intent `261113-trading-real-bot`,\n  o NFR8 estendeu a ordem à lógica de carteira e saque, e o plano de Bolts pediu\n  os testes de ataque da política do TxSigner (B1) e os de estados e\n  idempotência da execução REAL (B4) antes do código. No intent\n  `261121-paper-real-unico`, o P&L REAL por bot (custo médio por bot e rateio\n  das vendas sem bot) já está dentro de \"P&L\" no núcleo financeiro, e os\n  cenários são escritos antes do código (CT-15 do registro de restrições). O\n  intent `261201-mainnet-beta-launch` (escopo `infra`) não muda a metodologia: a\n  decisão de não ter devnet muda onde a implantação é provada, não como os\n  testes são escritos.\n- **Volume de testes**: o volume do projeto continua `Comprehensive`; cada intent\n  segue a Test Strategy que o próprio estado registra (o intent\n  `261121-paper-real-unico` registra `Standard`; o `261201-mainnet-beta-launch`\n  também registra `Standard`) [Q8]. O piso de cobertura abaixo é somado à\n  estratégia e nunca a substitui.\n- **Piso de cobertura**: 80% de cobertura de linhas, medido separadamente no\n  backend (JaCoCo, unitários e integração mesclados), no TxSigner (JaCoCo) e em\n  cada app web (Jest, `coverageThreshold.global.lines = 80`). As exclusões ficam\n  listadas na configuração da ferramenta, nunca decididas na hora. A ferramenta\n  falha o build abaixo do piso. O piso não pode ser reduzido para fazer uma etapa\n  passar.\n- **Testes obrigatórios por risco**: toda mudança que toque essas áreas inclui ou\n  mantém verdes os testes de:\n  - isolamento entre contas (tenants), inclusive acesso a recurso de outra conta\n    por ID (devolve 403 ou 404 e nunca o dado) e tarefas em segundo plano que\n    também validam o tenant;\n  - separação entre REAL e PAPER (saldo, ordens, ledger, posições e P&L),\n    inclusive na visão única: cada bloco e cada total por modo mostram só o\n    próprio modo, e os modos nunca são somados [Q8];\n  - deduplicação por chave de idempotência;\n  - violação de limites autorizados e controles de risco;\n  - dado de mercado ausente vira `unknown`, nunca zero;\n  - pausa do bot impede novas operações;\n  - ledger sem edição: UPDATE ou DELETE em lançamento falha e a correção só\n    acontece por lançamento compensatório;\n  - P&L com cenários determinísticos de resultado conhecido, em aritmética\n    decimal e unidades de token;\n  - REAL desligado por padrão: com a configuração padrão (API, worker e\n    TxSigner), nenhuma carteira do bot é criada, nenhum caminho assina ou envia\n    transação e nenhuma assinatura é pedida ao KMS;\n  - login sem reutilização de assinatura: nonce reutilizado ou assinatura\n    expirada são rejeitados, e a assinatura de login não serve para autorizar\n    trading;\n  - a anonimização não deixa o endereço da carteira em nenhuma tabela nem log\n    consultável;\n  - a versão nova dos termos exige novo aceite antes de qualquer outra rota,\n    **exceto** a leitura da carteira do bot (`GET /api/v1/real/bot-wallet`) e as\n    rotas de saque (`/api/v1/real/bot-wallet/withdrawals` e\n    `/api/v1/real/bot-wallet/withdrawals/{withdrawalId}`), que continuam\n    disponíveis sem o novo aceite para o usuário sempre poder tirar o próprio\n    dinheiro; o teste cobre as duas metades: as rotas da exceção respondem sem o\n    novo aceite e todas as demais respondem `403 TERMS_REACCEPTANCE_REQUIRED`;\n  - saque só para a carteira principal registrada: qualquer outro destino é\n    recusado pela API e pelo TxSigner, e o saque continua disponível com o kill\n    switch acionado, com o REAL desligado e sem a liberação vigente;\n  - a política de conteúdo do TxSigner (ADR-004) recusa toda transação fora da\n    lista: programa fora da lista, assinante ou pagador diferente da carteira do\n    bot, destino fora da carteira do bot ou da carteira principal, saída mínima\n    abaixo da cotação menos a derrapagem, troca de autoridade, fechamento de\n    conta para terceiros e valor acima do teto autorizado; cada recusa registra o\n    motivo;\n  - uma única transação por ordem REAL: repetir a ordem com a mesma\n    `Idempotency-Key`, reprocessar a decisão da fila ou repetir depois de uma\n    ordem ambígua nunca gera segunda transação.\n- **Defeitos**: todo defeito corrigido ganha um teste de regressão que o\n  reproduz.\n- **Acessibilidade**: sem portão automático de acessibilidade na CI por enquanto.\n  Os critérios básicos de acessibilidade do beta definidos em `project.md`\n  continuam valendo.\n- **Determinismo**: relógio injetável (sem `now()` direto no domínio), seeds\n  fixas e nenhum acesso de rede real nos testes; adaptadores de mercado usam\n  fixtures gravadas. Testes de integração usam as mesmas migrações da aplicação\n  sobre PostgreSQL real em contêiner (Testcontainers) e não dependem de estado\n  compartilhado nem da ordem de execução. Fixtures nunca usam carteira, mint ou\n  dados pessoais reais. No REAL, a rede é o validador Solana local (com contas\n  clonadas para os swaps), o KMS é simulado no ambiente local e as respostas da\n  Jupiter e do RPC usadas em testes de unidade são gravadas; nenhum teste da CI\n  usa devnet, mainnet, KMS real ou chave real.\n- **Ambientes de teste**: a CI roda em Linux; o desenvolvimento local é no\n  Windows. O fim de linha é padronizado em LF por `.gitattributes` e\n  `.editorconfig` para que os testes deem o mesmo resultado nos dois ambientes.\n  **Sem devnet** [Q3, 261201]: a pré-produção é o ambiente local (Docker Compose\n  com o validador Solana local e o KMS simulado), a CI e o workflow `load-test`;\n  não existe ambiente de teste na nuvem além da própria mainnet, usada antes dos\n  convites como descrito em `## Deployment`.\n- **Frequência**: em toda mudança e no push para `main` rodam os testes de\n  unidade e de integração de todas as partes (backend, TxSigner, `apps/web` e\n  `apps/admin`), com o piso de cobertura, e mais o `scripts/verify.sh`. O\n  `verify.sh` com todos os specs de ponta a ponta é a suíte completa; no push\n  para `main` o job `e2e` roda a mesma suíte uma segunda vez, depois dos demais\n  jobs verdes.\n- **Testes da IaC**: os testes do Terraform (`infra/terraform/tests/`), o\n  `terraform validate` e o Checkov existem e rodam à mão; levá-los para a CI é\n  pendência do responsável [Q5]. Antes do primeiro `apply` da mainnet, os testes\n  do Terraform rodam com as raízes já sem a conta devnet e passam\n  [Q1, 261201].\n- **Testes instáveis**: teste instável é tratado como defeito e nunca é ignorado\n  em silêncio.\n- **Ferramentas**: JUnit 5, Testcontainers, ArchUnit e JaCoCo no backend e no\n  TxSigner; Jest com Testing Library nos dois apps; Playwright para ponta a ponta;\n  `node:test` nos cenários de carga.\n- **Desempenho**: nenhum portão de desempenho ou carga até que os requisitos não\n  funcionais definam metas numéricas; o workflow `load-test` é manual. Sem a\n  devnet, uma implantação na mainnet que mude código do REAL, do TxSigner ou de\n  uma leitura pesada (P&L, posições) só sai com um run verde do `load-test`\n  (cenário `real` ou o cenário da área) do mesmo SHA [Q4, 261201]."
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
      "Custom ordering - No núcleo financeiro (limites de risco, ledger, P&L e deduplicação), na lógica de dados pessoais (anonimização, exclusão, novo aceite dos termos e expurgos) e na lógica da carteira do bot, do saque e da política de assinatura do TxSigner (inclusive os estados e a idempotência das ordens REAL) escrevemos os testes antes do código a partir da regra de negócio, e em todas as demais camadas implementamos cada camada testável e, em seguida, escrevemos e executamos os testes dessa camada.",
      "Implementation and tests - preserve that exact ordering; do not convert it to layer-local TDD.",
      "Environment/build configuration.",
      "Documentation and traceability."
    ]
  },
  "input_sha256": "sha256:6a68ebc25a80e12ae527f111acab0b172fa5bdaf1d561ded81014a228a832cff",
  "contract_sha256": "sha256:bd0bbf3d5ba72e048d6b13921d03aeb6acee9add3e9ff5e9f759a00d8797af31"
}
```

**Como a ordem se aplica aqui:** nenhuma mudança desta Unit está no núcleo financeiro, em dados pessoais ou na lógica de carteira, saque ou política de assinatura do TxSigner (a conferência de partida do TxSigner é configuração, não política de assinatura). Vale então a segunda metade da ordem: implementar cada camada testável e, em seguida, escrever e executar os testes dela.

## Passos

### Step 1 — Estrutura e configuração de produção
- [x] Verificar onde entram as classes novas: `com.memetrade.shared.config` (API) e `com.memetrade.txsigner.infra` (TxSigner); conferir as regras ArchUnit de pacote antes de criar classes. (FR3.1, FR3.2)

### Step 2 — Verificar os executores de teste
- [x] Rodar os comandos de `unit-test-instructions.md` com os testes que já existem (`ClientIpResolverTest`, `ProductionChecksTest`, `WorkflowsTest`) e registrar que passam antes de qualquer mudança.

### Step 3 — SP-07: CIDR no `InternalNetworks` e no `ClientIpResolver` (camada de lógica), depois testes
- [x] `InternalNetworks.parse(String settingName, List<String> cidrs)`: o nome da configuração entra na mensagem de erro (NFR3.3); a sobrecarga atual continua para os documentos legais com o nome deles.
- [x] `ClientIpResolver` constrói um `InternalNetworks` com `parse("TRUSTED_PROXIES", ...)` e usa `contains` no par direto e em cada salto, da direita para a esquerda; com todos os saltos nas faixas, devolve o mais à esquerda e registra `WARN` sem o valor do cabeçalho (NFR3.1, NFR3.2).
- [x] Testes em `ClientIpResolverTest` (estender) e `InternalNetworksTest` (novo ou estender): faixa IPv4 e IPv6, IP fora da faixa, par direto fora da faixa ignora o cabeçalho, cabeçalho com saltos mistos, todos os saltos confiáveis, entrada inválida com a mensagem `TRUSTED_PROXIES`, nome de host recusado. (NFR3.1 a NFR3.3)

### Step 4 — SP-07: verificação de fronteira (NFR3.5)
- [x] Regra ArchUnit em `ArchitectureTest` (ou arquivo novo em `architecture/`): chamadas a `HttpServletRequest.getRemoteAddr()` só no `ClientIpResolver` e no `LegalDocumentsRateLimitFilter`.
- [x] Teste JUnit `ForwardedHeaderSourceTest` que lê `src/main/java` e confere que o texto `X-Forwarded-For` (sem diferenciar maiúsculas) aparece só em `ClientIpResolver.java`.

### Step 5 — SP-17 na API: regra e pós-processador, depois testes
- [x] `DatabaseTls.check(String url, boolean required)` em `shared.config` (NFR2.1, NFR2.4).
- [x] `DatabaseTlsEnvironmentPostProcessor` registrado em `apps/api/src/main/resources/META-INF/spring.factories`: lê `spring.datasource.url`, `MEMETRADE_DB_TLS_REQUIRED` e os perfis; em `production` exige a variável `true` (NFR2.1, NFR2.2).
- [x] `application.yml`: `url: jdbc:postgresql://${DB_HOST:localhost}:${DB_PORT:5432}/${DB_NAME:memetrade}${DB_URL_PARAMS:}` (NFR2.2, NFR2.5).
- [x] Testes: `DatabaseTlsTest` (sem exigência aceita qualquer URL; com exigência recusa sem `sslmode`, com `sslmode=require`, sem `sslrootcert`, com caminho relativo; aceita a URL completa; a mensagem não contém a URL nem a senha); `DatabaseTlsEnvironmentPostProcessorTest` com `SpringApplicationBuilder` sem banco (perfis `production` e `migrate` com URL errada falham antes de criar `DataSource`; sem a variável em `production` falha; local sem variável passa); `DerivedDataSourcesUrlTest` confere que as cinco fontes derivadas usam a URL com `DB_URL_PARAMS`. (NFR2.1, NFR2.2, NFR2.4, NFR2.5)

### Step 6 — SP-17 no TxSigner: regra e pós-processador, depois testes
- [x] `DatabaseTls` e `DatabaseTlsEnvironmentPostProcessor` em `com.memetrade.txsigner.infra`, registrados em `apps/txsigner/src/main/resources/META-INF/spring.factories`.
- [x] `application.yml` do TxSigner: `...?currentSchema=txsigner${TXSIGNER_DB_URL_PARAMS:}`.
- [x] Testes equivalentes aos do Step 5 no TxSigner, inclusive a execução da migração.

### Step 7 — Pacote de CAs e `Dockerfile` (autorizados pelo fundador)
- [x] `global-bundle.pem` baixado de `https://truststore.pki.rds.amazonaws.com/global/global-bundle.pem`, com data e SHA-256 no commit, em `apps/api/rds/`, `apps/txsigner/rds/` e `infra/postgres/bootstrap/rds/`.
- [x] `apps/api/Dockerfile` e `apps/txsigner/Dockerfile`: `COPY rds/global-bundle.pem /app/rds/` no estágio final e `RUN echo "<sha256>  /app/rds/global-bundle.pem" | sha256sum -c -`.
- [x] `infra/postgres/bootstrap/Dockerfile`: o mesmo, em `/bootstrap/rds/`.
- [x] Teste `RdsCaBundleTest` (API): as três cópias existem e têm o SHA-256 fixado. (NFR2.3)

### Step 8 — `WorkflowsTest`
- [x] Aceitar `id-token: write` só no job `deploy` de `.github/workflows/deploy.yml` (quando o arquivo existir); qualquer outro `write` continua recusado e o topo de todo workflow continua `contents: read`.
- [x] Testes do próprio `WorkflowsTest` com textos de workflow de exemplo: `id-token: write` no job `deploy` do `deploy.yml` passa; no topo, em outro job ou em outro arquivo falha.

### Step 9 — Configuração local e documentação
- [x] Conferir que `docker-compose.yml` e `scripts/verify.sh` continuam sem as variáveis novas (local sem TLS) (NFR2.5).
- [x] Nota no runbook (`docs/runbooks/`) com o comando `openssl` que confere a validade do pacote de CAs e o passo de troca (NFR6.2).
- [x] `code-summary.md` e `traceability.json` desta Unit.

## Rastreamento dos passos

| Passo | Requisito |
|---|---|
| Step 3, Step 4 | FR3.1; NFR3.1, NFR3.2, NFR3.3, NFR3.5 |
| Step 5, Step 6 | FR3.2; NFR2.1, NFR2.2, NFR2.4, NFR2.5 |
| Step 7 | FR3.2; NFR2.3 |
| Step 8 | FR4.1 |
| Step 9 | NFR2.5, NFR6.2 |
