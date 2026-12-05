# Resumo da Geração de Código — U5 `u5-admin-filter`

Base: `code-generation-plan.md` (19 passos, Testing Contract `sha256:a5a77179ba1121e9ea3d4b029bec5f6a27e523dfd39352cee7f68841307aca4e`) e `unit-test-instructions.md` desta pasta. Postura `custom`: nenhuma regra da U5 está na lista de testes antes do código, então cada camada foi implementada e, em seguida, testada e executada.

## O que a Unit entrega

- **Filtro padrão pelo admin (US5.1, US5.2):** três rotas novas sob `/api/v1/admin/discovery/` (histórico, criação de versão com `Idempotency-Key`, bots afetados), com ADMIN nas duas camadas, política pura no `discovery.domain`, criação só por INSERT com a auditoria na mesma transação, recontagem ao afrouxar, auditoria das recusas em transação própria e a tela M9 do `apps/admin`.
- **Metas do beta (US5.4):** rota `GET /api/v1/admin/beta-goals` com três leituras fixas e cálculo puro, e a tela "Metas do beta".
- **Amostra da CoinGecko (US5.3):** script de gravação, gravador manual, máquina de replay provada com amostra sintética e o teste da amostra real pronto, fora da CI até a amostra existir.

## Arquivos

### Backend (`apps/api`)

| Camada | Arquivos |
|---|---|
| Contratos (`api`) | `discovery/api/DefaultFilterCommands.java`, `DefaultFilterRefused.java`, `DefaultFilterAuditUnavailable.java`; `bots/api/DiscoveryUsage.java`; `identity/api/FirstLogin.java`; `ledger/api/PaperFirstOrder.java`; `riskassessment/api/RiskBandLimits.java`, `RiskWeightsUnavailable.java` |
| Domínio | `discovery/domain/DefaultFilterPolicy.java`; `administration/domain/BetaGoalsCalculator.java` |
| Infraestrutura | `discovery/infra/JdbcDefaultFilterRepository.java` (alterado: `DefaultFilterCommands`); `bots/infra/JdbcDiscoveryUsage.java`; `identity/infra/JdbcFirstLogin.java`; `ledger/infra/JdbcPaperFirstOrder.java`; `riskassessment/infra/JdbcRiskBandLimits.java`; `administration/infra/FilterRefusalAudit.java` |
| Aplicação | `administration/application/DefaultFilterAdministration.java`, `BetaGoalsQuery.java`, `AffectedCountChanged.java`, `AffectedCountUnavailable.java` |
| Web | `administration/web/AdminDiscoveryController.java`, `AdminBetaGoalsController.java`, `AdminDiscoveryErrors.java`, `DefaultFilterDtos.java` |
| Compartilhado | `identity/api/IdempotentOperation.java` (`ADMIN_DEFAULT_FILTER_VERSION`), `audit/api/AuditActions.java` (`DEFAULT_FILTER_VERSION_CREATED`, `DEFAULT_FILTER_VERSION_REFUSED`), `shared/error/ErrorCode.java` (sete códigos novos), `resources/tenancy/route-registry.yml` (quatro rotas ADMIN) |
| Contrato | `openapi/openapi-admin.yaml` (regenerado, só acréscimos) |

### Testes do backend

- Unitários: `discovery/domain/DefaultFilterPolicyTest`, `administration/domain/BetaGoalsCalculatorTest`, `architecture/U5AdminFilterArchitectureTest` (novo), `architecture/U8ArchitectureTest` (exceção estreita), `contract/AdminOpenApiContractTest` (caso da U5) e `AdminOpenApiSlice`, `marketdata/infra/coingecko/CoinGeckoSampleReplayTest`.
- Integração: `riskassessment/RiskBandLimitsIT`, `bots/DiscoveryUsageIT`, `identity/FirstLoginIT`, `ledger/PaperFirstOrderIT`, `administration/DefaultFilterCreationIT`, `AdminDiscoveryControllerIT`, `AdminBetaGoalsControllerIT`, `AdminDiscoveryPerformanceIT`.
- Apoio: `testsupport/AbstractU5AdminIT`, `testsupport/U5AdminRows`; amostras ArchUnit em `administration/archsample/`, `architecture/u5admin/`, `discovery/archsample/`.
- Amostra da CoinGecko: `marketdata/infra/coingecko/CoinGeckoSample.java` (escrita, leitura e replay), `CoinGeckoSampleRecorder.java` (manual), e o teste pendente em `apps/api/src/test/pending/coingecko/CoinGeckoSampleFilterTest.java`.

### App admin (`apps/admin`)

`src/app/filtro-padrao/page.tsx`, `src/app/metas/page.tsx`, `src/features/default-filter/` (`DefaultFilterPage.tsx`, `filter-values.ts`, `DefaultFilterPage.test.tsx`), `src/features/beta-goals/` (`BetaGoalsPage.tsx`, `BetaGoalsPage.test.tsx`), `src/components/TableScroll.tsx`; alterados: `lib/api/admin-api.ts` (quatro chamadas), `lib/api/client.ts` (`ApiError.problem`), `lib/api/schema.d.ts` (gerado), `lib/i18n/messages.ts`, `features/layout/AdminLayout.tsx` e `layout.test.tsx` (dois itens de menu), `test-support.tsx`, `app/globals.css`.

### Ponta a ponta, scripts e documentação

`apps/web/e2e/zz-admin-default-filter/admin-default-filter.spec.ts`; `scripts/record-coingecko-sample.sh`; `docs/runbooks/discovery.md` (seção 7); linha nova em "Casos especiais" do `rollback-runbook.md` do intent `261113-trading-real-bot`.

## Decisões de implementação

1. **`createVersion(draft, actor, confirmation)`:** a política fica no `discovery` e o `administration` não lê o domínio de outro módulo. A confirmação ao afrouxar é uma função passada pelo `administration` (`LooseningConfirmation`), chamada pelo `discovery` só quando a versão afrouxa; ela reconta pelo `bots.api.DiscoveryUsage` e lança `AffectedCountChanged` quando a contagem difere. Tudo corre numa transação com a chave de idempotência.
2. **Conflito de versão sem abortar a transação:** o INSERT usa `on conflict (version) do nothing`; zero linhas vira `FILTER_VERSION_CONFLICT`. Assim o mecanismo comum de idempotência ainda libera a chave na mesma transação (um erro de chave primária deixaria a transação abortada e trocaria a recusa por um 500).
3. **Recusas com extensões:** `AdminDiscoveryErrors` devolve um `DefaultFilterProblem` (RFC 7807 com `code`, `correlationId`, `violations`, `currentVersion` e `affected`). Os 503 (`RISK_WEIGHTS_UNAVAILABLE`, `AFFECTED_COUNT_UNAVAILABLE` e `SERVICE_UNAVAILABLE` da auditoria) saem pelo tratador comum.
4. **`ApiError.problem` no admin:** o cliente passou a guardar o corpo do problema para a tela ler `affected` e `violations`; os demais usos não mudam.
5. **Metas:** a nota fixa sai como código (`DELETED_BOTS_COUNT_ERASED_DRAFTS_DO_NOT`) e o texto em português fica na tela. As parcelas saem como texto decimal de 4 casas; a tela converte para porcentagem sem ponto flutuante.
6. **Navegação:** "Filtro padrão" e "Metas do beta" entraram no menu do `AdminLayout`; o cabeçalho quebra a linha abaixo de 768 px para a página não rolar para o lado em 360 px.

## Testes executados e resultados

Todos os comandos rodaram nesta máquina, com o Docker Desktop no ar.

| Comando | Resultado |
|---|---|
| `./mvnw -q spotless:apply` | ok |
| Unitários da Unit: `DefaultFilterPolicyTest`, `BetaGoalsCalculatorTest`, `U8ArchitectureTest`, `U5AdminFilterArchitectureTest`, `AdminOpenApiContractTest` | 17 + 8 + 10 + 6 + 8 = 49 execuções, 0 falha |
| Unitários de apoio: `CoinGeckoSampleReplayTest`, `DefaultFilterControllerTest`, `RouteRegistryTest` | 1 + 5 + 9, 0 falha |
| Todo o pacote `com.memetrade.architecture.*Test`, `TenantFromClientScanTest`, `U5ContractsTest` | 25 classes, 0 falha |
| Contratos: `GuestOpenApiContractTest`, `U8OpenApiContractTest`, `U5OpenApiContractTest`, `U9OpenApiContractTest` | 22 + 6 + 4 + 3, 0 falha |
| Integração da Unit: `RiskBandLimitsIT` (3), `DiscoveryUsageIT` (6), `FirstLoginIT` (3), `PaperFirstOrderIT` (5), `DefaultFilterCreationIT` (8), `AdminDiscoveryControllerIT` (6 métodos, os cinco códigos de recusa no mesmo método), `AdminBetaGoalsControllerIT` (4), `AdminDiscoveryPerformanceIT` (1, quatro rotas) | 36 execuções, 0 falha |
| Integração vizinha: `AdminGuestRoutesIT` (3), `DefaultFilterQueryIT` (3), `ApplicationContextIT` (1), `ProcessRoleContextIT` (6), `WorkerProcessRoleContextIT` (5), `RealWorkerWiringIT` (1), `RealApiWiringIT` (1) | 0 falha |
| `corepack pnpm@10.18.3 --dir apps/admin exec jest --coverage` (suíte inteira do admin) | 22 suítes, 234 testes, 0 falha; linhas 89,42% (piso 80%) |
| Os dois arquivos da Unit (`DefaultFilterPage.test.tsx` com 8, `BetaGoalsPage.test.tsx` com 5) | 13 testes, 0 falha |
| `check:api`, `lint`, `typecheck`, `format:check` do admin | verdes |
| `apps/web`: `prettier --check`, `eslint` e `tsc --noEmit` com o spec novo | verdes |
| Compilação do teste pendente da amostra com `javac` contra o classpath de testes | compila |

Os ITs rodaram pelo `failsafe` com `-Djacoco.skip=true -Dspotless.check.skip=true -Denforcer.skip=true`, porque o `mvnw verify` completo morre por falta de memória nesta máquina. Por isso a **cobertura JaCoCo do backend (piso de 80%) não foi medida aqui**: ela fica para o run `ci` do commit da Unit (team.md, verificação dos pontos de controle).

## Testes escritos e não executados

- **Spec `apps/web/e2e/zz-admin-default-filter/admin-default-filter.spec.ts`:** precisa do ambiente do `verify.sh` no ar (`SMOKE_ADMIN_WALLET_FILE`, `ADMIN_BASE_URL`, `DATABASE_URL`). A linha do `scripts/verify.sh`, depois de `zz-real-close-delete`, é do responsável do projeto, como nas Units anteriores.
- **`CoinGeckoSampleFilterTest`:** só roda com a amostra real. Ele fica em `apps/api/src/test/pending/coingecko/CoinGeckoSampleFilterTest.java`, fora das fontes que o Maven compila, então a CI nunca o roda nem o pula. O `bash scripts/record-coingecko-sample.sh` grava a amostra em `apps/api/src/test/resources/discovery/coingecko-sample.json`, copia o teste para `apps/api/src/test/java/com/memetrade/marketdata/infra/coingecko/` e o executa. O fundador comita os dois juntos e remove o arquivo de `pending/` no mesmo commit. A partir daí ele entra no comando de unitários da Unit.
- **`CoinGeckoSampleRecorder`:** gravação manual com a chave real; fora da suíte pelo nome e pela propriedade obrigatória `coingecko.sample.record=true` (na execução da Unit aparece como `Skipped`).

## Desvios do plano

1. **Primeira ordem PAPER (passo 6):** a consulta não usa `bot_id = any(:ids) ... group by bot_id`. Com essa forma, numa tabela pequena, o planejador escolhia `paper_order_owner_status_idx` mesmo com `enable_seqscan = off`, e o `EXPLAIN` pedido no plano falhava. A consulta faz agora uma sondagem por bot (`unnest(:ids)` com `cross join lateral ... order by created_at limit 1`), com o mesmo resultado, ainda numa só consulta e pelo índice `paper_order_bot_created_idx`. O caso do `EXPLAIN` grava as 2.000 ordens num tenant próprio e roda `ANALYZE` com o login dono da tabela antes de conferir o plano.
2. **Autor no corpo (passo 7, NFR3.2):** a aplicação recusa campos não declarados (`fail-on-unknown-properties: true`), então um `createdBy` no corpo responde **400** `VALIDATION_FAILED` em vez de ser ignorado, como a SD-1 supunha. O autor continua vindo só do token, e o teste cobre as duas metades.
3. **Interface `DefaultFilterCommands` (passo 7):** além de `createVersion` e `history`, o contrato ganhou os tipos de entrada (`Draft`, `DraftRule`) e a função de confirmação `LooseningConfirmation`, para a política ficar no `discovery` sem o `administration` ler o domínio de outro módulo.
4. **Contagem de casos:** o `AdminDiscoveryControllerIT` tem 6 métodos; os cinco códigos de recusa (`FILTER_INVALID`, `FILTER_BELOW_MINIMUM`, `FILTER_VERSION_CONFLICT`, `FILTER_UNCHANGED`, `AFFECTED_COUNT_CHANGED`) estão no mesmo método, cada um com a mesma chave e o mesmo corpo reexecutados depois da correção do estado. Para provar a reexecução nas duas recusas que dependem só do corpo, o teste confere um segundo evento de recusa na segunda chamada.
5. **Teste extra:** `CoinGeckoSampleReplayTest` (amostra sintética) prova o replay e a seleção da versão 1 antes da amostra real; não estava no plano.
6. **Contagem de consultas das metas:** feita no `AdminBetaGoalsControllerIT` por um `JdbcClient` espionado (contagem das chamadas `sql`), não por um contador no `DataSource`: o `DataSource` é usado como `HikariDataSource` por várias classes e um proxy quebraria o contexto.
7. **Rollback-runbook:** este intent ainda não tem runbook de rollback próprio; a linha entrou em "Casos especiais" do `rollback-runbook.md` do intent `261113-trading-real-bot` (o runbook citado pelo team.md) e na seção 7 do `docs/runbooks/discovery.md`.
8. **Relatório de validação e notas do intent (passos 17 e 18):** este intent ainda não tem `validation-report.md` nem arquivo de notas (os estágios de operação não rodaram). As pendências ficam registradas abaixo, para o estágio de operação levá-las ao relatório.

## Pendências para o relatório de validação e as notas do intent

- **Amostra da CoinGecko (FR3.5, AC5.3.1, BR5.1): bloqueia os convites.** O fundador roda `bash scripts/record-coingecko-sample.sh` com a chave no `.env`, lê a cobertura de cada campo, decide o ajuste se um campo não tiver cobertura e comita a amostra junto com o teste.
- **Alerta `DiscoveryBotStarved`:** na janela pré-convites da mainnet, conferir que o alerta chega ao fundador (monitoring-design.md da U5).
- **`deploy.yml`:** continua pendência do responsável (team.md, Pendências da CI).
- **`scripts/verify.sh`:** o responsável acrescenta `e2e/zz-admin-default-filter` depois de `zz-real-close-delete`.
- **Permissão de execução:** `scripts/record-coingecko-sample.sh` foi criado no Windows; o comando documentado é `bash scripts/record-coingecko-sample.sh`, então o bit de execução não é necessário.

## Riscos e observações

- O intervalo entre a recontagem dos afetados e o INSERT continua um risco aceito (Q3 das NFR).
- Os testes de integração removem as versões maiores que 1 antes e depois de cada caso, porque `default_filter_version` é uma tabela única do banco compartilhado pelos testes; o código de produção só insere.
- A cobertura do backend e a suíte completa ficam para o run `ci` do commit.

## Loop-back 1

Correção pedida pelo Build and Test (`build-and-test/test-results.md`, "Loop-Back Log", loop-back 1): U5-NFR3.11, U5-NFR5.3 e U5-NFR5.5 estavam `Unverified` por falta de teste. Passo 20 do plano.

**Teste novo:** `apps/api/src/test/java/com/memetrade/administration/AdminDiscoveryLogsIT.java` (estende `AbstractU5AdminIT`). Um `ListAppender` do Logback fica preso aos loggers `com.memetrade.administration` e `com.memetrade.discovery` (nível INFO durante o teste, restaurado no fim). Quatro casos:

1. **Versão criada (NFR5.3):** uma versão que aperta e outra que afrouxa (com a contagem confirmada) geram, cada uma, uma única linha INFO do `JdbcDefaultFilterRepository`, igual a `Default filter version created: version=…, baseVersion=…, loosened=false|true, actor=<id do administrador>`.
2. **Recusa (NFR5.3):** `FILTER_BELOW_MINIMUM` (422) e `AFFECTED_COUNT_CHANGED` (409) geram, cada uma, uma única linha INFO do `DefaultFilterAdministration` com o código, a versão base e a vigente, sem nenhum valor do corpo; nenhuma versão é criada.
3. **Nada sensível nos logs (NFR3.11):** depois de criação, recusas, 403 de convidado e das leituras de histórico, afetados e metas, nenhuma linha capturada (mensagem, valores do MDC e mensagens das exceções) contém o endereço de carteira do administrador, do convidado e da conta semeada pelo teste, os dois tokens de sessão, `Authorization`, `Bearer `, `COINGECKO_API_KEY` nem `x-cg-pro-api-key`/`x-cg-demo-api-key`. O caso exige que existam linhas de criação e de recusa, para não passar vazio.
4. **`correlationId` (NFR5.5):** no 422 `FILTER_UNCHANGED`, nos 409 `FILTER_VERSION_CONFLICT` e `AFFECTED_COUNT_CHANGED` e no 403 `FORBIDDEN_ROLE`, o `correlationId` do corpo `application/problem+json` é o enviado em `X-Correlation-Id` e o do cabeçalho da resposta. Nos 422 e 409 é também o do MDC da única linha de recusa; o 403 é recusado antes do controlador, então a sua trilha é o evento `REQUEST_FORBIDDEN` com o mesmo id, e nenhuma linha de recusa de versão é escrita para ele.

Independência de ordem: toda conferência filtra pelos ids de correlação das próprias requisições e pelas contas e carteiras que o próprio teste cria; nenhuma data fixa, nenhuma contagem de linhas de outras suítes. As versões criadas são removidas pela base antes e depois de cada caso.

**Comandos:** `cd apps/api && ./mvnw -q spotless:apply`, depois `./mvnw -q -DskipTests=false -Dtest=none -Dsurefire.failIfNoSpecifiedTests=false -Djacoco.skip=true -Dspotless.check.skip=true -Denforcer.skip=true -Dit.test='AdminDiscoveryLogsIT,AdminDiscoveryControllerIT,DefaultFilterCreationIT' verify`.

**Resultado** (`apps/api/target/failsafe-reports`): `AdminDiscoveryLogsIT` 4 testes, `AdminDiscoveryControllerIT` 6, `DefaultFilterCreationIT` 8; 0 falhas, 0 erros, 0 ignorados. A cobertura e a suíte completa ficam para o run `ci` do commit, como no passo 19.

**Código de produção:** nenhuma mudança. O código já fazia o que as três NFRs pedem.

**Rastreabilidade:** `traceability.json` aponta NFR3.11, NFR5.3 e NFR5.5 para o teste novo; `source-manifest.json` ganhou o arquivo do teste.
