# Resumo do código — U1 `u1-discovery-paper`

Descoberta automática no PAPER, a fatia do esqueleto do intent `261201-bot-delete-discovery`: assistente com
"Descoberta automática" marcada → API → bot PAPER com seleção `DISCOVERY` → ciclo do worker com o filtro padrão v1 →
decisão e ordem PAPER → ledger PAPER → tela do bot com o filtro em uso e os tokens do último ciclo.

A lista completa dos arquivos está em `source-manifest.json` (146 caminhos). O mapa de cada AC, BR e NFR para o código
está em `traceability.json` (97 linhas).

## Arquivos

### Backend (`apps/api`)

- **Migrações 0028 a 0031** (só acrescentam, cada uma com `--rollback`): filtro padrão versionado
  (`discovery_default_filter`, v1), `kind` da seleção e `version` do bot, `cycle_selection_record`,
  `bot_creation_fact` e o modelo resolvido `market_token_resolved`.
- **Módulo novo `discovery`**: `api/DefaultFilterQuery`, `domain/DefaultFilterVersion`,
  `infra/JdbcDefaultFilterRepository`, `infra/DiscoveryProperties` e `GET /api/v1/discovery/default-filter`
  (`DefaultFilterController`).
- **`decision`**: a seleção pura `domain/DiscoverySelection` (todas as regras, fronteiras inclusivas, no máximo 10 por
  liquidez com mint como desempate, `unknown`, dado velho e token sem avaliação ficam de fora), a API pública
  (`SelectionInput`, `SelectionResult`, `SelectionKind`, `SelectionStatus`, `CycleSelectionHistory`,
  `SelectionRecordErasure`), o registro por ciclo (`CycleSelectionRecordRepository`) e o expurgo de 30 dias
  (`CycleSelectionPurgeJob`, `DecisionRetentionDeclarationConfig`).
- **`bots`**: `SelectionValidator` (DISCOVERY sem tokens nem regras no PAPER, recusa no REAL até a U3, até 5 regras e
  uma por campo), `DiscoverySelectionReader` e `SelectionSnapshot` (leitura prévia `readOnly`, versão vigente no
  início do ciclo), `CycleRunner` (compra só do selecionado, pela barreira de risco e pela idempotência; posição aberta
  fora da seleção só para saída, `EXIT_ONLY`), `DiscoveryMetrics`, `DiscoveryStarvationJob`, `JdbcBotCreationFacts`,
  `PUT /api/v1/bots/{botId}/selection` (com `If-Match`) e `GET /api/v1/bots/{botId}/last-cycle`,
  `SelectionBodyLimitFilter` (16 KB lidos, 413).
- **`marketdata`**: `MarketTokenResolvedRefresher` e a consulta de seleção sobre o universo inteiro do scanner
  (`JdbcMarketListingQuery`).
- **Exclusão de conta**: `AnonymizationService` chama `SelectionRecordErasure` e `CreationFactErasure`.
- **Contrato**: `openapi-guest.yaml` com `TokenSelection.kind`, as três rotas e os códigos de erro novos;
  `route-registry.yml` com as rotas e os jobs.

### Frontend (`apps/web`)

- `SelectionStep.tsx` (descoberta marcada por padrão; opção desativada com o motivo escrito para bot REAL),
  `BotFilterPanel.tsx`, `LastCycleTokens.tsx`, `EditSelectionDialog.tsx` e `useDefaultFilter.ts`, ligados em
  `BotWizard.tsx` e `BotDetail.tsx`; textos em `messages.ts`, sem promessa de lucro.
- Tipos gerados de novo do contrato (`schema.d.ts`); `guest-api.ts` e `client.ts` com as rotas novas.
- Spec novo `e2e/zz-discovery-paper/discovery-paper.spec.ts`; os specs `u5-bots-decision`, `u9-dashboard` e
  `zz-paper-real-unico` foram ajustados porque o assistente agora começa em "Descoberta automática".

### Observabilidade, carga e documentação

- `infra/observability/discovery-alerts.yml` com os quatro alertas de OD-3 e o teste `discovery-alerts.test.yml`.
- Cenário `u5` com bots em descoberta: `scripts/load/u5-discovery.mjs`, `load-test-u5-discovery.test.mjs` e
  `load-test.mjs`.
- Runbook `docs/runbooks/discovery.md` (alertas, rollback pela imagem e ensaio).

### Pools do worker

Os dois `@Scheduled` novos do worker (`MarketTokenResolvedRefresher.scheduled` e `DiscoveryStarvationJob.scheduled`)
levam o worker a 30 métodos agendados. Seguindo o padrão de uma thread e uma conexão por método:

- `RuntimeSettingsGuard`: os mínimos do worker passam para 30 threads e 38 conexões; os máximos continuam 32 e 48.
- `application-worker.yml`, `docker-compose.yml` (worker) e `infra/terraform/main.tf` (`worker_environment`): 38
  conexões e 30 threads.
- `infra/docker-compose.real.yml`: 39 e 31, contando o método só do perfil de teste.
- O teste `infra/terraform/tests/services_secrets.tftest.hcl` foi atualizado junto.
- Orçamento de conexões do Postgres local: 69 de 100, e 80 de 100 com o overlay REAL.

## Ordem dos testes (Testing Contract `custom`)

A seleção de tokens da descoberta está na lista de testes antes do código do `team.md`. Os testes foram escritos e
vistos falhando antes da implementação nos Steps 5 (`DiscoverySelectionTest`), 7 (`SelectionValidatorTest`) e 9
(`DiscoveryErasureIT`). As demais camadas seguiram o teste depois de cada camada.

## Resultados dos testes

| Comando / teste | Resultado |
|---|---|
| `SelectionLogTest`, `DiscoveryMetricsTest`, `CycleStopwatchTest`, `FrequentSignalsScenarioTest` | verde |
| `SelectionControllerIT`, `SelectionBodyLimitIT`, `LastCycleControllerIT` | 21 testes, verde |
| `DiscoveryStarvationIT`, `CycleSelectionPurgeIT`, `ActiveSinceIT` | verde |
| `DiscoveryStarvationMeasurementIT` | verde; 8,64 milhões de linhas, índice `cycle_selection_record_hit_idx`, p50 8,9 ms e p95 10,9 ms (só no log) |
| `DiscoveryCycleIT`, `DiscoveryRealRulesIT`, `DiscoveryTenantIT`, `DiscoveryErasureIT`, `DiscoveryMigrationIT` (as duas), `DefaultFilterQueryIT`, `MarketTokenResolvedRefresherIT`, `MarketSelectionQueryIT` | rodados de novo depois de todos os passos: verdes |
| `WorkerProcessRoleContextIT`, `ProcessRoleContextIT` | verdes, depois de acrescentar as duas tarefas novas à lista de jobs do worker |
| `DiscoveryListingMeasurementIT` | verde na primeira parte da geração; não rodou de novo |
| `GuestOpenApiContractTest`, `RouteRegistry*`, `pnpm check:api` | verde |
| `*ArchitectureTest` | 148 testes, verde |
| `promtool check rules` e `promtool test rules` | SUCCESS, 4 regras |
| Suíte de unidade inteira do backend (`./mvnw -o test -Djacoco.skip=true`, sem ITs) | 2636 testes, 0 falhas |
| `apps/web`: `pnpm test --coverage` | 90 suítes, 1041 testes, verde; 94,32% de linhas (piso 80%) |
| `apps/web`: typecheck, ESLint, Prettier | limpos |
| `node --test scripts/load/*.test.mjs` | verde |

Testes que já existiam e quebraram com a mudança, corrigidos nesta etapa: `LockClauseSourceTest`, `U5ContractsTest`,
`WorkflowsTest.theLoadWorkflowAndTheScriptOfferTheU5Scenario` (a linha do cronômetro passou para `u5-discovery.mjs`) e
`RetentionEnforcerDeclarationTest` (o expurgo novo `cycleSelectionPurge`, 30 dias a partir de `CREATED`), e os testes
que fixam os pools do worker (`RuntimeSettingsGuardWorkerCountTest`, `RuntimeSettingsGuardMismatchPoolTest`,
`U5SettingsTest`, `ComposeFilesTest` e `WorkerProcessRoleContextIT`).

Correções depois do run `ci` 47098166198 do commit `43c6e74` (vermelho em `backend` e `smoke`):

- `AnonymizationMigrationIT` e `Migration0026IT` contam agora os 8 changesets das migrações 0028 a 0031 depois da
  0026 e da 0027.
- O spec `e2e/u5-bots-decision` espera, no bot encerrado, só o botão "Editar seleção" (BR4.3).
- `MismatchAuditAfterTheBlockIT.onC4TheMainConnectionIsBackInThePoolBeforeTheAuditWrites` falhou na CI e passou aqui sem
  mudança. A ordem das travas depende do tempo, então é um teste instável, registrado como defeito a corrigir. O código
  desta Unit não toca o P&L por modo.

`terraform` não está no PATH desta máquina; os testes do Terraform e o `terraform fmt -check` não rodaram.

## Testes escritos e não executados nesta etapa

- **`mvnw verify` completo do backend com JaCoCo (Step 26):** a execução local morreu por falta de memória na máquina.
  Não há número de cobertura do backend. A prova fica para o run `ci` do commit desta Unit, como o ponto de controle
  permite: o piso de 80% do JaCoCo, os ITs que não rodaram de novo e a duração do `DiscoveryStarvationMeasurementIT`.
- **Specs Playwright** (`zz-discovery-paper` e os três ajustados): precisam do ambiente do `bash scripts/verify.sh`, e
  o spec novo ainda não está nele. Compilam, e o spec novo aparece em `playwright test --list`.
- **Cenário de carga `u5`:** é o workflow manual `load-test`.
- **`apps/admin`:** não mudou (o `openapi-admin.yaml` é o mesmo).

## Desvios do plano

1. `BotCreationFact` é gravado uma vez, na validação do rascunho, com `created_at` igual ao instante do `POST /bots`
   (BR1.4 diz "sai do rascunho pela primeira vez"; o plano dizia "no `POST /bots`").
2. O evento `BOT_SELECTION_CHANGED` leva os mints abreviados (`AbCd...WxYz`), porque a trilha de auditoria recusa
   qualquer palavra Base58 de 32 bytes como possível endereço de carteira. O SD-4 pedia os mints inteiros. A perda de
   rastreio é aceita: a trilha mostra que a seleção mudou e de qual forma abreviada; a seleção inteira de cada ciclo
   fica em `cycle_selection_record` por 30 dias.
3. A versão esperada do `PUT /selection` vai no cabeçalho `If-Match`, no padrão do C2; `BotDetail` ganhou `version`.
4. `last-cycle` devolve os cinco campos como lista em ordem fixa, cada um com `status` `KNOWN` ou `UNKNOWN`, e o
   `outcome` junto (o C1 pedia um objeto com `unknown: true`; o contrato permite ajustar nomes).
5. `tenantId` no corpo dá 422 `BOT_SELECTION_INVALID` só no `PUT /selection`; o `/draft` continua com o 400 de hoje.
6. `SelectionBodyLimitFilter` fica na ordem +19, depois da autenticação e antes do mode guard, e responde 413 ele
   mesmo; o `ProblemDetailsHandler` ganhou o 413 pela cadeia de causas.
7. `ActiveSinceTest` virou `ActiveSinceIT`, porque o `active_since` é gravado em SQL.
8. Cenário `u5`: o bot em descoberta ocupa o lugar do 2º bot de cada pessoa (`ACTIVE_LIMIT` é 3); timer separado
   `loadtest.bots.selection.cycle`; o portão (b) lê `U5_BASELINE_CUSTOM_P95_MS` e, sem ela, o relatório diz
   "não conferido"; os 25 tokens da descoberta vêm do cenário `FREQUENT_SIGNALS`, só no perfil de teste.
9. As regras ArchUnit `BotsArchitectureTest` passaram a aceitar `discovery.api` e `decision.api`.

## Pendências registradas

1. **Linha `CYCLE_SELECTION_RECORDS` no `RetentionCatalog` (BR2.5) — decisão do fundador.** O expurgo de 30 dias e
   a declaração dele estão no código, mas a linha do catálogo não entrou: o `RetentionConformanceTest` exige que a
   tabela de retenção da versão vigente dos termos (v3, `terms/v3/retention.tsv`) seja igual ao catálogo, linha por
   linha. Acrescentar a linha exige mudar o texto publicado ou publicar uma versão nova dos termos, com novo aceite.
2. **NFR4.1 (pelo menos 500 ciclos por grupo):** com slots de 5 min, 30 min de run e 20 pessoas, a descoberta tem uns
   120 ciclos e os filtros próprios uns 240. O portão só passa com `DURATION_S` perto de 7.800 s ou com mais pessoas.
   O limite não foi mudado.
3. **`DiscoveryStarvationMeasurementIT`** roda no `verify` padrão (OD-2) e levou 21 minutos na máquina local, quase
   tudo na semente; vai pesar na CI.
4. **Responsável do projeto:** acrescentar `discovery-alerts` ao laço do `promtool` do `ci.yml` e o spec
   `e2e/zz-discovery-paper` ao `verify.sh` (texto abaixo).

## Texto pronto para o responsável

`scripts/verify.sh`, linha 162, depois de `e2e/zz-paper-real-unico`:

```
    e2e/reacceptance e2e/data-requests e2e/anonymization e2e/real-bot-wallet e2e/real-swap e2e/real-ops e2e/real-ui e2e/real-v1-exports e2e/real-v2-exits e2e/zz-paper-real-unico e2e/zz-discovery-paper
```

`.github/workflows/ci.yml`, passo "Alert rules (promtool)":

```
          for rules in real-alerts marketdata-alerts real-risk-alerts real-execution-alerts real-ops-alerts real-exits-alerts discovery-alerts; do
```
