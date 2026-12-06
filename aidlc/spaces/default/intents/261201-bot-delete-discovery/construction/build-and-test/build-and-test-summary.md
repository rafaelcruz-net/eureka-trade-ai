# Resumo de Build and Test — intent `261201-bot-delete-discovery`

Data: 2026-12-05. Commit de referência: `9283e48` (HEAD de `main`, no remoto), com as cinco Units: `u1-discovery-paper`, `u2-bot-deletion`, `u3-real-discovery`, `u4-real-close-delete` e `u5-admin-filter`. Scope `feature`, Test Strategy `Standard`, Testing Contract `custom` (testes antes do código na seleção da descoberta, nas regras de exclusão, na idempotência, nos estados das ordens REAL e nos dados pessoais; test-after no resto), `contract_sha256` `sha256:a5a77179…` nas cinco Units.

Fontes: `code-generation-plan.md` (com o `## Testing Contract`), `code-summary.md`, `unit-test-instructions.md` e `traceability.json` de cada Unit em `construction/<unit>/code-generation/`; todos os arquivos de `construction/<unit>/nfr-requirements/` e `construction/<unit>/nfr-design/`; `team.md` e `project.md` (Testing Posture, Deployment); o run `ci` 47573254487 e o run `security` 47573254361 do `9283e48`.

## Situação geral

- **Build: verde.** CI `ci` run `47573254487` no `9283e48`, tentativa 1: os 7 jobs (`backend`, `frontend`, `admin`, `contract`, `txsigner`, `smoke`, `e2e`) com `success`. Workflow `security` run `47573254361` no mesmo commit: `success`.
- **Testes: 0 falhas.** Backend 2.844 de unidade e 1.984 de integração; TxSigner 244 + 17; web 1.107 (97 suítes); admin 234 (22 suítes); contrato 30; ponta a ponta 79 specs no `smoke` (23,1 min) e 79 no `e2e` (22,7 min); cenários de carga offline 129 (local, nesta etapa).
- **Cobertura: pisos cumpridos.** JaCoCo do `apps/api` e do `apps/txsigner`: "All coverage checks have been met." (mínimo de 0,80 de linhas; o log não imprime o percentual). `apps/web`: 94,15%. `apps/admin`: 89,42%.
- **Defeito corrigido no caminho:** o run `47568686164` do `ad62117` (U5) falhou no `backend` com 2 falhas no `AdminBetaGoalsControllerIT`; a correção (só do teste) é o `9283e48`. Detalhes em `test-results.md`.
- **Metas: a etapa não fecha com sucesso pelo predicado do Step 9.** 0 alvos `Not Met`, mas 29 `Unverified`, todos com etapa dona posterior (`load-test`, implantação, observabilidade na nuvem, IaC, linha do `verify.sh`). As 3 lacunas de teste da U5 (logs e `correlationId`) foram fechadas pelo loop-back 1: `AdminDiscoveryLogsIT` no commit `182af9b`, com `ci` `47584708031` e `security` `47584708040` verdes (os jobs `smoke` e `sast (java-kotlin)` foram repetidos depois de um 429 do Maven Central, falha de infraestrutura).
- **Rastreabilidade entre Units: FAIL só pela amostra da CoinGecko** (`cross-unit-traceability.md`). Descobertos: `FR3.5` e `AC5.3.1` (adiados para o fundador). O registro da U2 foi corrigido em 2026-12-06 (reabertura pedida na CI Pipeline, Q3): `NFR3` e `NFR5` passaram a cobertos.

## Pré-requisitos e execução

Os comandos estão em `build-instructions.md`. Neste notebook o `mvnw verify` completo e o `scripts/verify.sh` costumam morrer por falta de memória, então a prova completa é o `ci` verde do mesmo commit, com a árvore limpa fora dos registros do AI-DLC (`team.md`, Walking Skeleton, Verificação dos pontos de controle). O `bash scripts/verify-checkpoint.sh` rodou local nos pontos de controle da U4 e da U5 (2026-12-05), com 79 specs aprovados em cada um. Nesta etapa rodou aqui o `node --test scripts/load/*.test.mjs` (129/129).

Não rodaram em lugar nenhum: o workflow `load-test` (nenhum run para os commits do intent), os testes do Terraform e o Checkov (não instalados e fora da CI), o spec `apps/web/e2e/zz-admin-default-filter` (fora do `verify.sh`), o `CoinGeckoSampleFilterTest` (espera a amostra do fundador) e as conferências na mainnet (entrega do `DiscoveryBotStarved`, métricas no CloudWatch, ensaio do rollback).

## Tipos de teste gerados

| Arquivo | Conteúdo |
|---|---|
| `build-instructions.md` | pré-requisitos, ambiente, comandos da CI, verificação e problemas comuns |
| `integration-test-instructions.md` | fronteiras entre Units, ITs por Unit, specs de ponta a ponta, dados de teste (obrigatório na `Standard`) |
| `performance-test-instructions.md` | ITs de medida e os cenários `u5`, `pnl-by-mode` e `real` do `load-test` (há NFRs de desempenho nas cinco Units) |
| `security-test-instructions.md` | workflow `security`, testes de isolamento, ADMIN, idempotência, auditoria, REAL desligado e logs (há NFRs de segurança nas cinco Units) |
| `test-results.md` | resultados, falha do `ad62117` e correção, cobertura e a matriz final |
| `cross-unit-traceability.md` | saída do `aidlc engine sensor-traceability --stage build-and-test` |

Contrato e ponta a ponta já fazem parte da CI (`contract`, `smoke`, `e2e`) e estão descritos nas instruções de integração; não há arquivo separado para eles.

## Cobertura esperada por Unit

| Unit | Backend (JaCoCo, linhas) | Web/Admin (Jest, linhas) | Testes da Unit |
|---|---|---|---|
| `u1-discovery-paper` | ≥ 80% no `apps/api` mesclado | ≥ 80% no `apps/web` (94,15% no `9283e48`) | seleção antes do código (`DiscoverySelectionTest`, `SelectionValidatorTest`, `DiscoveryErasureIT`); 13 ITs de fronteira e 2 de medida; spec `zz-discovery-paper` (3 testes) |
| `u2-bot-deletion` | ≥ 80% | ≥ 80% no `apps/web` | `BotDeletionPolicyTest` 25; `BotDeletionServiceIT` 22; 14 classes `BotDeletion*IT` mais `Migration0032IT` e `AuditLanesIT`; spec `zz-bot-deletion` (5) |
| `u3-real-discovery` | ≥ 80% | ≥ 80% no `apps/web` | `RealDiscoveryAcceptancePolicyTest` 11; `RealDiscoveryAcceptanceIT` 13; seleção com a lista; spec `zz-real-discovery` (5) |
| `u4-real-close-delete` | ≥ 80% | ≥ 80% no `apps/web` (`RealCloseDialog.tsx` 85,5%, `DeleteBotDialog.tsx` 92,85% na Code Generation) | 30 padrões de IT; job, travas e exclusão REAL antes do código; spec `zz-real-close-delete` (4) |
| `u5-admin-filter` | ≥ 80% | ≥ 80% no `apps/admin` (89,42%) | 49 unitários, 36 ITs; `DefaultFilterPage.test.tsx` 8 e `BetaGoalsPage.test.tsx` 5; spec `zz-admin-default-filter` (não executado) |

O piso é medido por parte, não por Unit (`team.md`). O piso do `apps/txsigner` também vale, mesmo sem mudança do intent nessa parte.

## Inventário de alvos (Step 1)

- **200 IDs `NFRx.y`** nos `nfr-requirements` (U1 51, U2 33, U3 29, U4 38, U5 49). Os `nfr-design` não criam ID novo (os cinco `traceability.json` do NFR Design só cobrem os IDs do NFR Requirements).
- **194 são alvos verificáveis** e estão na matriz. **6 não são alvos verificáveis** (todos da U5) e estão na tabela abaixo, cada um com o motivo.
- **44 alvos derivados** (`TGT-*`): obrigação de CI antes do merge, pisos de cobertura por parte, suítes e portões da CI, ponta a ponta, carga offline e portão do `load-test`, segurança na CI, IaC, ordem e volume do Testing Contract, defeitos e testes instáveis, pendências das Units (amostra da CoinGecko, entrega do alerta, métricas na nuvem, flag da U4, rollback) e os 18 testes obrigatórios por risco do `team.md` que o intent toca. Os testes por risco de login, novo aceite dos termos e saque não são tocados pelo intent; continuam verdes na mesma suíte.

### Itens do inventário sem alvo verificável

| ID | Fonte | Motivo |
|---|---|---|
| U5-NFR4.8 | U5 `performance-requirements.md` | decisão (Q1 das NFR): sem cenário novo no `load-test`; o portão de carga do intent vem das outras Units (TGT-LOAD-GATE) |
| U5-NFR4.13 | U5 `scalability-requirements.md` | risco aceito (recontagem e gravação não atômicas); não é meta |
| U5-NFR5.1 | U5 `observability-requirements.md` | o alerta é da U1 e as métricas da U2; a U5 não os muda (U1-NFR5.11, U2-NFR5.1 a 5.3) |
| U5-NFR5.2 | U5 `observability-requirements.md` | nenhuma métrica nem alerta novo; as rotas entram em `http_server_requests_seconds` |
| U5-NFR5.6 | U5 `observability-requirements.md` | nenhum SLO novo |
| U5-NFR10.3 | U5 `reliability-requirements.md` | o caminho `FILTER_UNAVAILABLE` do ciclo é da U1 e não muda (U1-NFR5.7) |

## Target Verification Matrix

Total: **238 alvos**. **Met 208 · Not Met 0 · Unverified 29 · N/A 1.** (Primeira execução, antes do loop-back 1: Met 205, Unverified 32.)

"CI" nas linhas abaixo é o run `ci` 47573254487 do `9283e48` (tentativa 1, os 7 jobs verdes); "CI backend" é o job `backend` desse run (`mvnw verify`: Surefire 2.844, Failsafe 1.984, 0 falhas). "CI security" é o run `security` 47573254361. Em "Actual", "verde" quer dizer que os testes citados em "Evidence" rodaram e passaram nesse run; os números de tempo foram lidos do log do job (`gh run view 47573254487 --log`).

### Alvos derivados (Testing Contract, `team.md`, pendências das Units)

| Target ID | Source | Expected | Actual | Evidence | Owning Stage | Verdict |
|---|---|---|---|---|---|---|
| TGT-CI-MERGE | Testing Contract (5 Units), `obligations.scope_floor` | Run the selected tests in CI before merge. | o workflow `ci` já roda em todo push e PR; a obrigação é da etapa de CI | CI Pipeline, later in this plan, sets up CI to run these tests before merge | ci-pipeline | N/A |
| TGT-COV-API | `team.md` Piso de cobertura; Testing Contract `scope_floor` | `apps/api`: ≥ 80% de linhas (JaCoCo, unidade e integração mesclados) | "All coverage checks have been met." (o log não imprime o percentual) | CI backend, `jacoco:check` | build-and-test | Met |
| TGT-COV-TXS | `team.md` Piso de cobertura | `apps/txsigner`: ≥ 80% de linhas | "All coverage checks have been met." | CI txsigner | build-and-test | Met |
| TGT-COV-WEB | `team.md` Piso de cobertura | `apps/web`: ≥ 80% de linhas | 94,15% (6.214/6.600) | CI frontend | build-and-test | Met |
| TGT-COV-ADMIN | `team.md` Piso de cobertura | `apps/admin`: ≥ 80% de linhas | 89,42% (1.682/1.881) | CI admin | build-and-test | Met |
| TGT-SUITE-API | `team.md` Cobertura da CI e Frequência | `mvnw verify` do `apps/api` verde (Spotless, enforcer, ArchUnit, unidade, integração) | `BUILD SUCCESS`; Surefire 2.844 / 0 falhas / 0 erros / 0 pulados; Failsafe 1.984 / 0 / 0 / 0 | CI backend | build-and-test | Met |
| TGT-SUITE-TXS | `team.md` Cobertura da CI | `mvnw verify` do `apps/txsigner` verde | `BUILD SUCCESS`; 244 + 17 testes, 0 falhas | CI txsigner | build-and-test | Met |
| TGT-SUITE-WEB | `team.md` Cobertura da CI | lint, formatação, tipos e Jest do `apps/web` verdes | 97 suítes, 1.107 testes, 0 falhas; ESLint, Prettier e `tsc` verdes | CI frontend | build-and-test | Met |
| TGT-SUITE-ADMIN | `team.md` Cobertura da CI | lint, formatação, tipos, Jest e `check:api` do `apps/admin` verdes | 22 suítes, 234 testes, 0 falhas; `check:api` verde | CI admin | build-and-test | Met |
| TGT-CONTRACT | `team.md` Code Style (contrato); U1-NFR9.1, U5-NFR9.1 | contratos OpenAPI e tipos gerados iguais; quebra falha a CI | 30 testes de contrato, 0 falhas; `check:api` do `apps/web` verde | CI contract | build-and-test | Met |
| TGT-E2E | `team.md` Walking Skeleton (Verificação, fatia do intent) | `bash scripts/verify.sh` verde com os specs do intent | 79 passed no `smoke` (23,1 min) e 79 no `e2e` (22,7 min); `zz-discovery-paper` 3, `zz-bot-deletion` 5, `zz-real-discovery` 5, `zz-real-close-delete` 4 testes; "walking skeleton verified"; varredura de logs limpa; `verify-checkpoint.sh` local da U4 e da U5 (2026-12-05) com 79 passed cada | CI smoke, CI e2e; pontos de controle da U4 e da U5 | build-and-test | Met |
| TGT-E2E-ADMIN | U5 `code-summary.md` (Pendências); U5-NFR8.2 | `e2e/zz-admin-default-filter` na lista do `verify.sh` e verde | spec escrito, tipado e com lint; **fora do `verify.sh`**, nunca executado | `scripts/verify.sh` linha 162 sem a pasta | ci-pipeline (linha do responsável; prova: run `ci` com o spec no `smoke`) | Unverified |
| TGT-PROMTOOL | `team.md` Cobertura da CI; U1-NFR5.11 a 5.13 | regras de `infra/observability/` válidas, com `discovery-alerts` no laço | 7 arquivos, 67 regras, `SUCCESS` em todos; `discovery-alerts.yml` 4 regras | CI backend, passo "Alert rules (promtool)" | build-and-test | Met |
| TGT-LOAD-OFFLINE | `unit-test-instructions.md` das 5 Units (carga) | testes `node:test` dos cenários verdes | 129 testes, 0 falhas | `node --test scripts/load/*.test.mjs` local no `9283e48`, nesta etapa | build-and-test | Met |
| TGT-LOAD-GATE | `team.md` Desempenho e Deployment; U2 `code-summary.md` (portão com dois runs) | runs verdes do `load-test` do mesmo SHA: `u5`, `pnl-by-mode` e `real` | nenhum run do `load-test` para os commits do intent (o último, `46555212466`, é de 2026-12-01) | `gh run list --workflow load-test` | performance-validation (relatórios `docs/perf/` dos três cenários) | Unverified |
| TGT-SEC-CI | `team.md` Segurança na CI | Gitleaks sem achado; CodeQL, Dependency-Check e `pnpm audit` sem Crítico ou Alto | "no leaks found" (2 varreduras); CodeQL Java e TS verdes; Dependency-Check `BUILD SUCCESS` com `-DfailBuildOnCVSS=7`; `pnpm audit --audit-level high` com 10 moderados em cada app (aviso) | CI security (jobs `secrets`, `sast` ×2, `dependencies`) | build-and-test | Met |
| TGT-IAC | `team.md` Testes da IaC; U1 e U4 `code-summary.md` | `terraform test` (inclui `services_secrets`, `close_requests_flag` e `data_instance_class`), `validate` e Checkov verdes | não executado: o Terraform não está instalado e os testes da IaC não estão na CI | U4 `code-summary.md`, "Testes não executados aqui" | environment-provisioning (antes do próximo `apply`) | Unverified |
| TGT-ORDER | Testing Contract `ordering` (`custom`) | testes antes do código na seleção da descoberta, nas regras de exclusão, na idempotência, nos estados das ordens REAL e nos dados pessoais | vermelhos registrados antes do código: U1 Steps 5, 7 e 9; U2 Steps 3, 6 e 15; U3 política, aceite nas rotas e seleção com a lista; U4 Steps 3, 5, 7 e 9; U5 test-after (nenhuma regra na lista) | `code-summary.md` das 5 Units, seção da ordem dos testes | build-and-test | Met |
| TGT-VOLUME | Testing Contract `strategy_volume` | 5 a 8 testes por componente; unidade mais integração nas fronteiras; ponta a ponta, desempenho e segurança onde pedidos | todo componente novo com testes de unidade e IT; 5 specs de ponta a ponta; ITs de medida; testes de segurança | `unit-test-instructions.md` e `code-summary.md` das 5 Units | build-and-test | Met |
| TGT-DEFECT | `team.md` Defeitos | todo defeito corrigido tem teste de regressão que o reproduz | a falha do `ad62117` era do próprio teste (`AdminBetaGoalsControllerIT`, data fixa); a correção do `9283e48` é o teste e ele passou | CI backend: `AdminBetaGoalsControllerIT` 4/4 | build-and-test | Met |
| TGT-FLAKY | `team.md` Testes instáveis | a suíte passa sem repetição no mesmo commit | tentativa 1 do run com os 7 jobs verdes; `MismatchAuditAfterTheBlockIT` (instável registrado na U1) 2/2 | CI (attempt 1) | build-and-test | Met |
| TGT-COINGECKO | FR3.5, AC5.3.1, BR5.1; U5 `code-summary.md` (Pendências) | amostra real gravada e `CoinGeckoSampleFilterTest` verde antes dos convites | amostra não gravada; o teste está em `apps/api/src/test/pending/coingecko/`, fora da compilação; só o replay sintético (`CoinGeckoSampleReplayTest`) rodou | U5 `traceability.json` (`Deferred`) | deployment-execution (ação do fundador antes dos convites; bloqueia os convites) | Unverified |
| TGT-ALERT-DELIVERY | U5 `code-summary.md`; U1-NFR5.11 | `DiscoveryBotStarved` chega ao fundador na mainnet | regra válida no promtool; entrega não testada | — | observability-setup (janela pré-convites) | Unverified |
| TGT-OBS-CLOUD | U2 `code-summary.md` (Pendências) | métricas novas (`discovery_*`, `bot_deletion_*`, `bot_real_discovery_*`, `real_close_*`) visíveis no CloudWatch | só verificadas em teste local (registro de métricas) | — | observability-setup | Unverified |
| TGT-U4-FLAG-DEPLOY | U4-NFR10.2 (parte de implantação) | U4 implantada com `memetrade.real.close-requests.enabled` desligada; flag ligada numa implantação separada e auditada | não implantado | `docs/runbooks/real-close-request.md` | deployment-execution | Unverified |
| TGT-ROLLBACK | `team.md` Rollback; runbooks `discovery.md`, `bot-deletion.md`, `real-discovery.md`, `real-close-request.md` | ensaio do rollback das imagens do intent na mainnet antes dos convites | não ensaiado | runbooks do intent | deployment-execution | Unverified |
| TGT-RISK-01 | `team.md` testes por risco: isolamento entre contas | outra conta → 404 sem dado; tarefas de fundo validam o tenant | verde | CI backend: `DiscoveryTenantIT`, `SelectionControllerIT`, `BotDeletionControllerIT`, `BotDeletionNotFoundTimingIT`, `RealDiscoveryAcceptanceIT`, `CloseRequestJobTenantIT`, `PositionClosePreviewIT`, `AdminGuestRoutesIT` | build-and-test | Met |
| TGT-RISK-02 | `team.md`: separação REAL e PAPER | cada modo só com o seu; nunca somados | verde | CI backend: `DiscoveryRealRulesIT`, `PaperDiscoveryIgnoresBlockListIT`, `BotDeletionPnlIT`, `DiscoveryUsageIT`, `BetaGoalsCalculatorTest`; CI smoke: `zz-real-close-delete` (P&L REAL em SOL, nunca no PAPER) | build-and-test | Met |
| TGT-RISK-03 | `team.md`: deduplicação por chave de idempotência | a mesma chave não duplica efeito | verde | CI backend: `SelectionControllerIT`, `BotDeletionServiceIT`, `RealDiscoveryAcceptanceIT`, `CloseRequestJobIT`, `AdminDiscoveryControllerIT` | build-and-test | Met |
| TGT-RISK-04 | `team.md`: limites autorizados e controles de risco | compra só pela barreira; venda limitada à posição do bot | verde | CI backend: `RealDiscoveryBuyThroughBarrierIT`, `RealRiskPolicyTest`, `CloseRequestJobIT`, `DiscoveryCycleIT` | build-and-test | Met |
| TGT-RISK-05 | `team.md`: dado ausente vira `unknown` | nunca zero; token `unknown` nunca selecionado | verde | CI backend: `DiscoverySelectionTest`, `MarketSelectionQueryIT`; CI frontend: `LastCycleTokens.test.tsx` | build-and-test | Met |
| TGT-RISK-06 | `team.md`: pausa impede novas operações | pausa do conjunto para a venda de encerramento; bot com encerramento pendente recusa comandos | verde | CI backend: `RealRiskPolicyTest` (`CloseRequestBR31`), `CloseRequestJobIT`, `ClosePendingBlocksCommandsIT` | build-and-test | Met |
| TGT-RISK-07 | `team.md`: ledger sem edição | nenhum UPDATE ou DELETE em lançamento | verde | CI backend: `BotDeletionLedgerIntegrityIT`, `RealBotDeletionLedgerIT`, `LedgerArchitectureTest` | build-and-test | Met |
| TGT-RISK-08 | `team.md`: REAL desligado por padrão | sem carteira, assinatura nem KMS na configuração padrão | verde | CI backend: `DiscoveryRealRulesIT`, `CloseRequestRealOffByDefaultIT`, `RealOffByDefaultRoutesIT` | build-and-test | Met |
| TGT-RISK-09 | `team.md`: anonimização sem endereço de carteira | nenhum endereço em tabela ou log | verde | CI backend: `DiscoveryErasureIT`, `BotDeletionPrivacyIT`, `AnonymizationNoWalletLeftIT`; CI smoke: varredura de logs | build-and-test | Met |
| TGT-RISK-10 | `team.md`: política do TxSigner (ADR-004) | venda fora da política recusada com motivo | verde | CI backend: `CloseRequestJobIT` (`SIGNING_REFUSED`); CI txsigner (política sem mudança) | build-and-test | Met |
| TGT-RISK-11 | `team.md`: uma única transação por ordem REAL | repetição, reprocesso e `AMBIGUOUS` não geram segunda ordem | verde | CI backend: `CloseRequestJobIT`, `CloseRequestJobConcurrencyIT` | build-and-test | Met |
| TGT-RISK-12 | `team.md`: excluir não altera ledger; excluído fica no P&L do modo | ledger igual antes e depois; linha "Excluído" | verde | CI backend: `BotDeletionLedgerIntegrityIT`, `BotDeletionPnlIT`, `RealBotDeletionLedgerIT`; CI smoke: `zz-real-close-delete` | build-and-test | Met |
| TGT-RISK-13 | `team.md`: só o rascunho que nunca operou é apagado de verdade | demais bots só marcados | verde | CI backend: `BotDeletionPolicyTest`, `BotDeletionServiceIT`; CI smoke: `zz-bot-deletion` | build-and-test | Met |
| TGT-RISK-14 | `team.md`: bot REAL só excluído parado e sem posição | recusa auditada nos demais estados | verde | CI backend: `BotDeletionPolicyTest`, `RealBotDeletionIT`; CI smoke: `zz-real-close-delete` | build-and-test | Met |
| TGT-RISK-15 | `team.md`: bot excluído não roda ciclo nem gera ordem | ciclo pulado | verde | CI backend: `CycleSkipsDeletedBotTest`, `BotDeletionRaceIT` | build-and-test | Met |
| TGT-RISK-16 | `team.md`: excluir, desfazer ou listar bot de outra conta → 404 | nunca o dado | verde | CI backend: `BotDeletionControllerIT`, `BotDeletionReadsIT`, `DeletionNotFoundTest` | build-and-test | Met |
| TGT-RISK-17 | `team.md`: descoberta nunca escolhe `unknown` e no máximo 10 por ciclo, PAPER e REAL | 0 `unknown`; ≤ 10 | verde | CI backend: `DiscoverySelectionTest`, `MarketSelectionQueryIT`, `DiscoveryCycleIT`, `CandidatesExcludedMintsIT`; CI smoke: `zz-discovery-paper`, `zz-real-discovery` | build-and-test | Met |
| TGT-RISK-18 | `team.md`: mudança do filtro padrão auditada e só pelo ADMIN | não ADMIN → 401/403; um evento por versão e por recusa | verde | CI backend: `DefaultFilterCreationIT`, `AdminDiscoveryControllerIT`, `AdminGuestRoutesIT` | build-and-test | Met |

### U1 `u1-discovery-paper` (51 alvos)

| Target ID | Source | Expected | Actual | Evidence | Owning Stage | Verdict |
|---|---|---|---|---|---|---|
| U1-NFR4.1 | U1 performance-requirements.md | p95 descoberta ≤ 1,2 × `CUSTOM_RULES` do mesmo run e `CUSTOM_RULES` ≤ 1,2 × último `u5` aprovado; ≥ 500 ciclos por grupo | não medido (risco: 30 min dão ~120 ciclos de descoberta) | — | performance-validation (`load-test` `u5`) | Unverified |
| U1-NFR4.2 | U1 performance-requirements.md | `U5_LIMITS.cycleS` = 2 s nos dois grupos | não medido | — | performance-validation (`load-test` `u5`) | Unverified |
| U1-NFR4.3 | U1 performance-requirements.md | p95 da seleção ≤ 100 ms (10.000 tokens) | p95 3,03 ms (spread) e 2,77 ms (worst) | CI backend: `DiscoveryListingMeasurementIT` | build-and-test | Met |
| U1-NFR4.4 | U1 performance-requirements.md | semente de 10.000 tokens, 20% `unknown`/velhos, 1% passando | semente gerada no teste, verde | CI backend: `DiscoveryListingMeasurementIT` | build-and-test | Met |
| U1-NFR4.5 | U1 performance-requirements.md | uma leitura do filtro por ciclo `DISCOVERY`; nenhuma em `TOKENS`/`CUSTOM_RULES` | verde | CI backend: `DiscoverySelectionReaderTest` | build-and-test | Met |
| U1-NFR4.6 | U1 performance-requirements.md | 0 chamadas à seleção em `TOKENS` sem regras | verde | CI backend: `DiscoverySelectionReaderTest` | build-and-test | Met |
| U1-NFR4.7 | U1 performance-requirements.md | ≤ 11 linhas; sem agregação; ≤ 3.000 linhas examinadas | 11 linhas; plano com `market_token_resolved_liq_idx`, sem `Aggregate`; `indexRows=11` | CI backend: `DiscoveryListingMeasurementIT`, `MarketSelectionQueryIT` | build-and-test | Met |
| U1-NFR4.8 | U1 performance-requirements.md | leitura fora de trava e antes da transação do ciclo | verde | CI backend: `DiscoverySelectionReaderTest`, `DiscoveryCycleIT` | build-and-test | Met |
| U1-NFR4.9 | U1 scalability-requirements.md | consulta escala sem agregar o universo | os critérios de U1-NFR4.7 e p95 3,03 ms com 10.000 tokens | CI backend: `DiscoveryListingMeasurementIT` | build-and-test | Met |
| U1-NFR4.10 | U1 scalability-requirements.md | retenção de 30 dias em lotes de 1.000; índice `(bot_id, cycle_at DESC)` | expurgo só dos registros com mais de 30 dias; 8.640.000 linhas com `usesHitIndex=true`, p95 7,69 ms | CI backend: `CycleSelectionPurgeIT`, `DiscoveryStarvationMeasurementIT` | build-and-test | Met |
| U1-NFR4.11 | U1 scalability-requirements.md | metas valem com 20 pessoas; acima disso, nova medida | não medido | — | performance-validation (`load-test` `u5` com 20 usuários) | Unverified |
| U1-NFR4.12 | U1 scalability-requirements.md | índices por migração expand-contract, sem travar escrita | verde | CI backend: `DiscoveryMigrationIT` | build-and-test | Met |
| U1-NFR4.13 | U1 performance-requirements.md | cenário `real` verde no mesmo SHA | não medido | — | performance-validation (`load-test` `real`) | Unverified |
| U1-NFR5.1 | U1 observability-requirements.md | `discovery_selected_tokens` com `mode`, `kind` | verde | CI backend: `DiscoveryMetricsTest` | build-and-test | Met |
| U1-NFR5.2 | U1 observability-requirements.md | `discovery_empty_cycles_total` | verde | CI backend: `DiscoveryMetricsTest` | build-and-test | Met |
| U1-NFR5.3 | U1 observability-requirements.md | gauge `discovery_bots_without_selection_24h` a cada 5 min | verde | CI backend: `DiscoveryStarvationIT`, `ActiveSinceIT` | build-and-test | Met |
| U1-NFR5.4 | U1 observability-requirements.md | `discovery_cycle_unavailable_total{reason}` | verde | CI backend: `DiscoveryMetricsTest` | build-and-test | Met |
| U1-NFR5.5 | U1 observability-requirements.md | contadores de divergência e de compra `EXIT_ONLY` descartada | verde | CI backend: `DiscoveryMetricsTest` | build-and-test | Met |
| U1-NFR5.6 | U1 reliability-requirements.md | token recusado pelo domínio fica de fora; contador +2; uma linha `WARN` | verde | CI backend: `DiscoverySelectionTest` | build-and-test | Met |
| U1-NFR5.7 | U1 reliability-requirements.md | leitura `readOnly` com `statement_timeout` 1 s; falha → sem compra, `FILTER_UNAVAILABLE`/`LISTING_UNAVAILABLE` | verde | CI backend: `DiscoverySelectionReaderTest`, `DiscoveryCycleIT` | build-and-test | Met |
| U1-NFR5.8 | U1 reliability-requirements.md | compra para mint `EXIT_ONLY` nunca vira ordem | verde (0 ordens) | CI backend: `DiscoveryCycleIT` | build-and-test | Met |
| U1-NFR5.9 | U1 reliability-requirements.md | registro e decisão na mesma transação; falha não grava nada | verde | CI backend: `DiscoveryCycleIT` | build-and-test | Met |
| U1-NFR5.10 | U1 reliability-requirements.md | gravação concorrente: um 200, outro 409 `BOT_CONFLICT` | verde | CI backend: `SelectionControllerIT` | build-and-test | Met |
| U1-NFR5.11 | U1 observability-requirements.md | alerta `DiscoveryBotStarved` | regra válida; `promtool test rules` SUCCESS na Code Generation | CI backend (promtool); `discovery-alerts.test.yml` | build-and-test | Met |
| U1-NFR5.12 | U1 observability-requirements.md | alerta `DiscoveryUnavailable` | regra válida e testada | CI backend (promtool); `discovery-alerts.test.yml` | build-and-test | Met |
| U1-NFR5.13 | U1 observability-requirements.md | alerta `DiscoveryFilterMismatch` | regra válida e testada | CI backend (promtool); `discovery-alerts.test.yml` | build-and-test | Met |
| U1-NFR5.14 | U1 observability-requirements.md | uma linha `DEBUG` por ciclo; `WARN`/`ERROR` nos casos; sem dado pessoal | verde | CI backend: `SelectionLogTest` | build-and-test | Met |
| U1-NFR2.1 | U1 security-requirements.md | `DISCOVERY` em bot REAL recusado (até a U3); TxSigner 0 chamadas | verde (a U3 trocou a recusa pelo aceite) | CI backend: `DiscoveryRealRulesIT`, `SelectionValidatorTest` | build-and-test | Met |
| U1-NFR2.2 | U1 security-requirements.md | métricas e registros nunca somam modos | verde | CI backend: `DiscoveryMetricsTest` | build-and-test | Met |
| U1-NFR2.3 | U1 security-requirements.md | bots REAL com regras pelo caminho novo; REAL desligado: TxSigner e KMS 0 | verde | CI backend: `DiscoveryRealRulesIT` | build-and-test | Met |
| U1-NFR3.1 | U1 security-requirements.md | tenant só do token; `tenantId` no corpo → 422 | verde | CI backend: `SelectionControllerIT` | build-and-test | Met |
| U1-NFR3.2 | U1 security-requirements.md | bot de outra conta → 404 igual ao do id inexistente | verde | CI backend: `DiscoveryTenantIT`, `SelectionControllerIT` | build-and-test | Met |
| U1-NFR3.3 | U1 security-requirements.md | só o caminho do 404 consulta outra conta | verde | CI backend: `BotsArchitectureTest`, `DiscoveryTenantIT` | build-and-test | Met |
| U1-NFR3.4 | U1 security-requirements.md | `GET /discovery/default-filter` exige login | 401 sem token; 200 com token | CI backend: `DefaultFilterControllerTest` | build-and-test | Met |
| U1-NFR3.5 | U1 security-requirements.md | tarefa do worker valida o tenant do bot | verde | CI backend: `DiscoveryTenantIT` | build-and-test | Met |
| U1-NFR3.6 | U1 security-requirements.md | validação da seleção no servidor, 422 por recusa | verde | CI backend: `SelectionValidatorTest` | build-and-test | Met |
| U1-NFR3.7 | U1 security-requirements.md | campo desconhecido → 422; corpo > 16 KB → 413 | verde | CI backend: `SelectionBodyLimitIT`, `SelectionControllerIT` | build-and-test | Met |
| U1-NFR3.8 | U1 security-requirements.md | `BOT_SELECTION_CHANGED` por troca aceita, sem endereço | verde (mints abreviados, desvio 2 aprovado) | CI backend: `SelectionLogTest`, `SelectionControllerIT` | build-and-test | Met |
| U1-NFR3.9 | U1 security-requirements.md | exclusão de conta apaga registro de ciclo e `BotCreationFact` | 0 linhas do tenant | CI backend: `DiscoveryErasureIT` | build-and-test | Met |
| U1-NFR3.10 | U1 security-requirements.md | logs só com `botId`, `kind`, `correlationId` | verde | CI backend: `SelectionLogTest` | build-and-test | Met |
| U1-NFR3.11 | U1 security-requirements.md | duas tarefas de sistema sem dado de cliente na saída | verde | CI backend: `CycleSelectionPurgeIT`, regra ArchUnit | build-and-test | Met |
| U1-NFR3.12 | U1 security-requirements.md | `PUT /selection` com `Idempotency-Key` pelo mecanismo comum | verde | CI backend: `SelectionControllerIT`, `U5ContractsTest` | build-and-test | Met |
| U1-NFR6.1 | U1 reliability-requirements.md | telas novas com teclado, foco, rótulos e contraste | verde | CI frontend: `SelectionStep.test.tsx`, `BotFilterPanel.test.tsx`, `LastCycleTokens.test.tsx`, `EditSelectionDialog.test.tsx`; CI smoke: `zz-discovery-paper` | build-and-test | Met |
| U1-NFR6.2 | U1 reliability-requirements.md | 360 px sem rolagem lateral | verde | CI smoke e e2e: `zz-discovery-paper` (360 px) | build-and-test | Met |
| U1-NFR7.1 | U1 reliability-requirements.md | relógio injetável nas classes novas | verde | CI backend: regra ArchUnit de relógio | build-and-test | Met |
| U1-NFR7.2 | U1 reliability-requirements.md | fixtures gravadas, sem rede, mints sintéticos | verde | CI backend: testes da seleção com `listing-v1.json` | build-and-test | Met |
| U1-NFR8.1 | U1 reliability-requirements.md | testes da seleção antes do código | vermelhos registrados nos Steps 5, 7 e 9 | U1 `code-summary.md` | build-and-test | Met |
| U1-NFR8.2 | U1 reliability-requirements.md | testes por risco da Unit verdes no `ci` | verde | CI backend: `DiscoveryTenantIT`, `DiscoveryRealRulesIT`, `DiscoveryCycleIT` | build-and-test | Met |
| U1-NFR9.1 | U1 reliability-requirements.md | rotas no `openapi-guest.yaml`; tipos gerados | verde | CI contract; CI frontend `check:api`; `GuestOpenApiContractTest` | build-and-test | Met |
| U1-NFR10.1 | U1 reliability-requirements.md | migrações expand-contract; nenhuma regra descartada | verde | CI backend: `DiscoveryMigrationIT` | build-and-test | Met |
| U1-NFR11.1 | U1 tech-stack-decisions.md | `BotCreationFact` com o tipo da seleção na criação | verde | CI backend: `DiscoveryErasureIT`, `AdminBetaGoalsControllerIT` | build-and-test | Met |

### U2 `u2-bot-deletion` (33 alvos)

| Target ID | Source | Expected | Actual | Evidence | Owning Stage | Verdict |
|---|---|---|---|---|---|---|
| U2-NFR4.1 | U2 performance-requirements.md | p95 de `GET /pnl/by-mode` ≤ 1 s e `PNL_LIMITS`, com 30% dos bots marcados | não medido | — | performance-validation (`load-test` `pnl-by-mode`) | Unverified |
| U2-NFR4.2 | U2 performance-requirements.md | `U5_LIMITS` (ciclo 2 s) com 30% marcados | não medido | — | performance-validation (`load-test` `u5`) | Unverified |
| U2-NFR4.3 | U2 performance-requirements.md | p95 de excluir e desfazer ≤ 300 ms | exclusão 4,0 ms; desfazer 3,2 ms | CI backend: `BotDeletionTimingIT` | build-and-test | Met |
| U2-NFR4.4 | U2 performance-requirements.md | 409 `BOT_CONFLICT` em < 500 ms sem esperar a trava | verde | CI backend: `BotDeletionLockIT` | build-and-test | Met |
| U2-NFR4.5 | U2 performance-requirements.md | sem `Seq Scan` em `bot_deletion` (10.000 bots, 3.000 marcados) | anti-join pela chave | CI backend: `BotDeletionPlanIT` | build-and-test | Met |
| U2-NFR4.6 | U2 scalability-requirements.md | uma marca por bot (chave única) | verde | CI backend: `Migration0032IT`, `BotDeletionServiceIT` | build-and-test | Met |
| U2-NFR4.7 | U2 scalability-requirements.md | metas com 30% marcados (carga) e semente de 10.000 (IT) | IT verde; carga não medida | CI backend: `BotDeletionPlanIT`; `load-test` não rodou | performance-validation (`load-test` `pnl-by-mode` e `u5`) | Unverified |
| U2-NFR4.8 | U2 scalability-requirements.md | uma conexão por pedido; auditoria em transação curta | verde | CI backend: `AuditLanesIT`, `MismatchAuditWriterLaneTest` | build-and-test | Met |
| U2-NFR5.1 | U2 observability-requirements.md | `bot_deletions{outcome,market}` | verde | CI backend: `BotDeletionMetricsTest` | build-and-test | Met |
| U2-NFR5.2 | U2 observability-requirements.md | `bot_deletion_undos{outcome}` | verde | CI backend: `BotDeletionMetricsTest` | build-and-test | Met |
| U2-NFR5.3 | U2 observability-requirements.md | `bot_deletion_refusals{reason,operation}`, inclusive as não auditadas | verde | CI backend: `BotDeletionMetricsTest`, `BotDeletionAuditLimitIT` | build-and-test | Met |
| U2-NFR5.4 | U2 observability-requirements.md | `bot_cycles_skipped_deleted` no worker | verde | CI backend: `CycleSkipsDeletedBotTest` | build-and-test | Met |
| U2-NFR5.5 | U2 observability-requirements.md | uma linha INFO/WARN por exclusão, desfazer e recusa, sem nome nem carteira | verde | CI backend: `BotDeletionServiceObservabilityTest` | build-and-test | Met |
| U2-NFR5.6 | U2 observability-requirements.md | linha `CYCLE_SKIPPED_DELETED` | verde | CI backend: `CycleSkipsDeletedBotTest` | build-and-test | Met |
| U2-NFR5.7 | U2 observability-requirements.md | `bot_deletion_audit_failures` | verde (executor renomeado para `BotRefusalAuditExecutor` na U3) | CI backend: `BotRefusalAuditExecutorTest` | build-and-test | Met |
| U2-NFR10.1 | U2 reliability-requirements.md | tudo numa transação; falha injetada não deixa nada | verde | CI backend: `BotDeletionAtomicityIT` | build-and-test | Met |
| U2-NFR10.2 | U2 reliability-requirements.md | excluir e desfazer idempotentes | verde | CI backend: `BotDeletionServiceIT` | build-and-test | Met |
| U2-NFR10.3 | U2 reliability-requirements.md | um único vencedor em 50 rodadas; marcado sem ordem | verde | CI backend: `BotDeletionRaceIT` | build-and-test | Met |
| U2-NFR10.4 | U2 reliability-requirements.md | desfazer aceito em 15 s e recusado em 15,001 s | verde | CI backend: `BotDeletionPolicyTest`, `RuntimeSettingsGuardUndoWindowTest` | build-and-test | Met |
| U2-NFR10.5 | U2 reliability-requirements.md | migração expand-contract com rollback | verde | CI backend: `Migration0032IT` | build-and-test | Met |
| U2-NFR10.6 | U2 reliability-requirements.md | falha da métrica não desfaz a exclusão | verde | CI backend: `BotDeletionServiceObservabilityTest` | build-and-test | Met |
| U2-NFR3.1 | U2 security-requirements.md | sem token 401; outra pessoa 404 sem mudança | verde | CI backend: `BotDeletionControllerIT` | build-and-test | Met |
| U2-NFR3.2 | U2 security-requirements.md | 404 de outra conta igual ao do id aleatório | verde | CI backend: `BotDeletionControllerIT` | build-and-test | Met |
| U2-NFR3.3 | U2 security-requirements.md | `BotOwnership` só para os chamadores permitidos | verde | CI backend: `PnlViewsArchitectureTest`, `BotsArchitectureTest` | build-and-test | Met |
| U2-NFR3.4 | U2 security-requirements.md | consulta fora do tenant nos dois casos de 404 | p95 outra conta 2.710 µs, id inexistente 2.769 µs; contador nos dois casos | CI backend: `BotDeletionNotFoundTimingIT`, `DeletionNotFoundTest` | build-and-test | Met |
| U2-NFR3.5 | U2 security-requirements.md | comandos em bot excluído → 409; leituras → 404 | verde | CI backend: `BotDeletionCommandsIT`, `BotDeletionReadsIT` | build-and-test | Met |
| U2-NFR3.6 | U2 security-requirements.md | um evento por efeito, na mesma transação | verde | CI backend: `BotDeletionServiceIT` | build-and-test | Met |
| U2-NFR3.7 | U2 security-requirements.md | `TENANT_MISMATCH` no máximo 1 por hora | verde | CI backend: `BotDeletionAuditLimitIT` | build-and-test | Met |
| U2-NFR3.8 | U2 security-requirements.md | recusas auditadas depois do rollback, 1 por hora; falha não muda a resposta | verde (fila assíncrona, desvio aprovado na Q2 do NFR Design) | CI backend: `BotRefusalAuditExecutorTest`, `BotDeletionAuditLimitIT` | build-and-test | Met |
| U2-NFR3.9 | U2 security-requirements.md | eventos, logs e métricas sem nome, carteira, sessão ou chave | verde | CI backend: `BotDeletionServiceObservabilityTest` | build-and-test | Met |
| U2-NFR3.10 | U2 security-requirements.md | privacidade enxerga os bots marcados | verde | CI backend: `BotDeletionPrivacyIT` | build-and-test | Met |
| U2-NFR1.1 | U2 security-requirements.md | ledger PAPER e REAL iguais byte a byte | verde | CI backend: `BotDeletionLedgerIntegrityIT` | build-and-test | Met |
| U2-NFR2.1 | U2 security-requirements.md | P&L com excluídos: cada bloco só do próprio modo | verde | CI backend: `BotDeletionPnlIT` | build-and-test | Met |

### U3 `u3-real-discovery` (29 alvos)

| Target ID | Source | Expected | Actual | Evidence | Owning Stage | Verdict |
|---|---|---|---|---|---|---|
| U3-NFR4.1 | U3 performance-requirements.md | p95 ciclo REAL em descoberta ≤ 1,2 × REAL com regra própria; ≥ 500 ciclos por grupo | não medido (risco: 25 min podem não dar 500 ciclos) | — | performance-validation (`load-test` `real`) | Unverified |
| U3-NFR4.2 | U3 performance-requirements.md | limites de `real-stats.mjs`, `CICLO-WORKER` p95 ≤ 2.000 ms | não medido | — | performance-validation (`load-test` `real`) | Unverified |
| U3-NFR4.3 | U3 performance-requirements.md | ciclos fora da descoberta sem mudança nos cenários `u5` e `real` | não medido | — | performance-validation (`load-test` `u5` e `real`) | Unverified |
| U3-NFR4.4 | U3 performance-requirements.md | p95 da etapa 3 e de `PUT /selection` com aceite ≤ 300 ms | etapa 3 4 ms; seleção 4 ms (200 medidas) | CI backend: `RealDiscoveryAcceptanceTimingIT` | build-and-test | Met |
| U3-NFR4.5 | U3 performance-requirements.md | uma leitura da lista por ciclo, só leitura, fora da transação do ciclo | verde | CI backend: `RealDiscoverySelectionReaderTest`, `BotsArchitectureTest` | build-and-test | Met |
| U3-NFR4.6 | U3 performance-requirements.md | exclusão e contagem numa consulta; prazo mínimo → `LISTING_UNAVAILABLE` sem compra | verde | CI backend: `CandidatesExcludedMintsIT`, `RealDiscoverySelectionFailuresIT` | build-and-test | Met |
| U3-NFR4.7 | U3 performance-requirements.md | 1.000 mints bloqueados dentro de 1 s; array como conjunto | plano com `<> ALL`, sem junção por mint | CI backend: `RealDiscoveryCandidatesPlanIT` | build-and-test | Met |
| U3-NFR4.8 | U3 scalability-requirements.md | 1.001 mints: nunca um candidato bloqueado | verde | CI backend: `RealDiscoveryCandidatesPlanIT` | build-and-test | Met |
| U3-NFR4.9 | U3 scalability-requirements.md | consulta de aceite pelo índice `(bot_id)`, 10.000 aceites | índice `bot_real_discovery_acceptance_bot_idx`, sem `Seq Scan` | CI backend: `RealDiscoveryAcceptancePlanIT` | build-and-test | Met |
| U3-NFR4.10 | U3 scalability-requirements.md | relatório do `real` com 21 carteiras, 1 bot em descoberta e lista de 50 | não medido | — | performance-validation (`load-test` `real`) | Unverified |
| U3-NFR4.11 | U3 reliability-requirements.md | `BLOCKLIST_UNAVAILABLE` / `LISTING_UNAVAILABLE` sem compra e com saídas avaliadas | verde | CI backend: `RealDiscoverySelectionFailuresIT` | build-and-test | Met |
| U3-NFR4.12 | U3 reliability-requirements.md | posição em token bloqueado continua avaliada para saída | verde | CI backend: `RealDiscoveryBlockedExitIT` | build-and-test | Met |
| U3-NFR4.13 | U3 reliability-requirements.md | aceite e bot atômicos: um 200, um 409, um aceite | verde | CI backend: `RealDiscoveryAcceptanceRaceIT` | build-and-test | Met |
| U3-NFR5.1 | U3 observability-requirements.md | métricas da descoberta com `mode=REAL` | verde | CI backend: `DiscoveryMetricsTest` | build-and-test | Met |
| U3-NFR5.2 | U3 observability-requirements.md | `discovery_cycle_unavailable{reason=BLOCKLIST_UNAVAILABLE}` | verde | CI backend: `DiscoveryMetricsTest`, `RealDiscoverySelectionFailuresIT` | build-and-test | Met |
| U3-NFR5.3 | U3 observability-requirements.md | contadores de aceites e de recusas | verde | CI backend: `RealDiscoveryAcceptanceMetricsTest` | build-and-test | Met |
| U3-NFR5.4 | U3 observability-requirements.md | sumário de bloqueados por ciclo | verde (3 bloqueados → 3) | CI backend: `RealDiscoveryAcceptanceMetricsTest`, `CandidatesExcludedMintsIT` | build-and-test | Met |
| U3-NFR10.1 | U3 reliability-requirements.md | migração aditiva; registros antigos com `blocked_removed = 0` | verde | CI backend: `Migration0033IT`, `CycleSelectionRecordCompatibilityIT` | build-and-test | Met |
| U3-NFR3.1 | U3 security-requirements.md | tenant e pessoa do aceite só do token | verde | CI backend: `RealDiscoveryAcceptanceIT` | build-and-test | Met |
| U3-NFR3.2 | U3 security-requirements.md | bot de outra conta → 404 sem aceite | verde | CI backend: `RealDiscoveryAcceptanceIT` | build-and-test | Met |
| U3-NFR3.3 | U3 security-requirements.md | toda leitura de aceite filtra pelo tenant | verde | CI backend: `BotsArchitectureTest` (teste de tenant do repositório) | build-and-test | Met |
| U3-NFR3.4 | U3 security-requirements.md | sem aceite → 422 `REAL_DISCOVERY_ACCEPTANCE_REQUIRED`; rollback não deixa aceite | verde; testes antes do código (11 e 13) | CI backend: `RealDiscoveryAcceptancePolicyTest`, `RealDiscoveryAcceptanceIT` | build-and-test | Met |
| U3-NFR3.5 | U3 security-requirements.md | aceite append-only (UPDATE, DELETE direto e TRUNCATE falham) | verde | CI backend: `Migration0033IT` | build-and-test | Met |
| U3-NFR3.6 | U3 security-requirements.md | `REAL_DISCOVERY_ACCEPTED` por aceite | verde | CI backend: `RealDiscoveryAcceptanceIT` | build-and-test | Met |
| U3-NFR3.7 | U3 security-requirements.md | recusa auditada 1 por hora; métrica conta todas | verde | CI backend: `BotRefusalAuditExecutorTest`, `RealDiscoveryAcceptanceIT` | build-and-test | Met |
| U3-NFR3.8 | U3 security-requirements.md | eventos e logs sem aviso, motivo, autor ou mint bloqueado | verde | CI backend: `RealDiscoveryLogTest`, `SelectionLogTest` | build-and-test | Met |
| U3-NFR3.9 | U3 security-requirements.md | nenhuma compra sem a lista lida; barreira recusa bloqueado | verde | CI backend: `RealDiscoverySelectionReaderTest`, `RealDiscoveryBuyThroughBarrierIT` | build-and-test | Met |
| U3-NFR3.10 | U3 security-requirements.md | REAL desligado: bot em descoberta sem carteira nem assinatura | verde | CI backend: `DiscoveryRealRulesIT` | build-and-test | Met |
| U3-NFR2.1 | U3 security-requirements.md | PAPER nunca lê a lista; `blockedRemoved` 0 | verde | CI backend: `PaperDiscoveryIgnoresBlockListIT` | build-and-test | Met |

### U4 `u4-real-close-delete` (38 alvos)

| Target ID | Source | Expected | Actual | Evidence | Owning Stage | Verdict |
|---|---|---|---|---|---|---|
| U4-NFR4.1 | U4 performance-requirements.md | p95 do pedido de encerramento ≤ 1 s | 15 ms (12 amostras) | CI backend: `RealCloseRequestTimingIT` | build-and-test | Met |
| U4-NFR4.2 | U4 performance-requirements.md | p95 da exclusão REAL ≤ 1 s | 70 ms (12 amostras) | CI backend: `RealCloseRequestTimingIT` | build-and-test | Met |
| U4-NFR4.3 | U4 performance-requirements.md | orçamento de 1 s; acima → 503 sem gravação | verde | CI backend: `PositionCloseRequestIT` | build-and-test | Met |
| U4-NFR4.4 | U4 performance-requirements.md | pedido de 10 tokens termina em até 15 min | `COMPLETED` em 10 passagens, 50 s do relógio do job | CI backend: `RealCloseTenTokensIT` | build-and-test | Met |
| U4-NFR4.5 | U4 performance-requirements.md | ciclo dos bots REAL sem piora no cenário `real` | não medido | — | performance-validation (`load-test` `real`) | Unverified |
| U4-NFR4.6 | U4 performance-requirements.md | job `@Scheduled` próprio, passagem de 5 s | verde | CI backend: `RuntimeSettingsGuard*Test`, `WorkerProcessRoleContextIT`, `CloseRequestJobIT` | build-and-test | Met |
| U4-NFR4.7 | U4 performance-requirements.md | leitura das posições fora da transação e da trava | verde (`CountingSource` falha com transação ativa) | CI backend: `CloseRequestJobConcurrencyIT` | build-and-test | Met |
| U4-NFR4.8 | U4 performance-requirements.md | consultas novas com índices (10.000 pedidos) | índices parciais dos itens abertos e chaves | CI backend: `RealCloseRequestPlanIT` | build-and-test | Met |
| U4-NFR4.9 | U4 scalability-requirements.md | teto do beta: 21 carteiras com um encerramento cada | não medido | — | performance-validation (`load-test` `real`) | Unverified |
| U4-NFR4.10 | U4 scalability-requirements.md | no máximo um item por mint; caso de 10 tokens | verde | CI backend: `Migration0034IT`, `RealCloseTenTokensIT` | build-and-test | Met |
| U4-NFR4.11 | U4 scalability-requirements.md | tabelas abaixo de 1 MB por ano no teto do beta | estimativa do desenho, sem medida | — | feedback-optimization (tamanho real das tabelas em produção) | Unverified |
| U4-NFR4.12 | U4 scalability-requirements.md | venda concorrente faz o item esperar, nunca falhar | verde | CI backend: `CloseRequestJobIT` | build-and-test | Met |
| U4-NFR4.13 | U4 reliability-requirements.md | todo item termina em até 10 min de espera | verde, um teste por motivo | CI backend: `CloseRequestJobIT`, `CloseRequestStatusTest` | build-and-test | Met |
| U4-NFR4.14 | U4 reliability-requirements.md | seguro com duas instâncias e reinício; um evento de fim | verde | CI backend: `CloseRequestJobConcurrencyIT` | build-and-test | Met |
| U4-NFR4.15 | U4 reliability-requirements.md | falhas externas seguem as repetições; `NO_ROUTE`; nunca sem situação | verde | CI backend: `CloseRequestJobIT` | build-and-test | Met |
| U4-NFR4.16 | U4 reliability-requirements.md | exclusão, pedido, ativação e edição com um único vencedor | verde | CI backend: `RealBotDeletionRaceIT` | build-and-test | Met |
| U4-NFR4.17 | U4 performance-requirements.md | limites atuais do ciclo no cenário `real` | não medido | — | performance-validation (`load-test` `real`) | Unverified |
| U4-NFR10.1 | U4 reliability-requirements.md | migração 0034 só expande, com rollback | verde | CI backend: `Migration0034IT`, `Migration0023AdditiveIT` | build-and-test | Met |
| U4-NFR10.2 | U4 reliability-requirements.md | flag desligada: nenhum caminho cria ordem `CLOSE_REQUEST` | verde (a parte da implantação está em TGT-U4-FLAG-DEPLOY) | CI backend: `CloseRequestRealOffByDefaultIT` | build-and-test | Met |
| U4-NFR3.1 | U4 security-requirements.md | outra conta → 404 auditado como `TENANT_MISMATCH` | verde | CI backend: `PositionCloseRequestIT` | build-and-test | Met |
| U4-NFR3.2 | U4 security-requirements.md | `requestId` de outra conta ou de outro bot → 404 | verde | CI backend: `CloseRequestJobTenantIT`, `PositionClosePreviewIT` | build-and-test | Met |
| U4-NFR3.3 | U4 security-requirements.md | consultas novas filtram tenant; `realexecution` não importa `pnl` | verde, com amostras que violam | CI backend: `CloseRequestArchitectureTest`, `OwnQuantityArchitectureTest` | build-and-test | Met |
| U4-NFR3.4 | U4 security-requirements.md | venda nunca acima da posição do bot | verde (dois bots no mesmo mint) | CI backend: `CloseRequestJobIT` | build-and-test | Met |
| U4-NFR3.5 | U4 security-requirements.md | uma transação por item em toda repetição | verde | CI backend: `CloseRequestJobIT`, `CloseRequestJobConcurrencyIT` | build-and-test | Met |
| U4-NFR3.6 | U4 security-requirements.md | kill switch não para `CLOSE_REQUEST`; os demais controles param | verde; testes antes do código | CI backend: `RealRiskPolicyTest`, `RealExecutionWalletServiceRecheckTest`, `CloseRequestCancellationIT` | build-and-test | Met |
| U4-NFR3.7 | U4 security-requirements.md | REAL desligado: 409 `REAL_DISABLED`, nada no TxSigner nem no KMS | verde | CI backend: `CloseRequestRealOffByDefaultIT` | build-and-test | Met |
| U4-NFR3.8 | U4 security-requirements.md | política do TxSigner sem mudança; recusa → `FAILED` `SIGNING_REFUSED` | verde | CI backend: `CloseRequestJobIT`; CI txsigner | build-and-test | Met |
| U4-NFR3.9 | U4 security-requirements.md | `REAL_CLOSE_REQUESTED`, `REAL_CLOSE_FINISHED` uma vez, exclusão REAL auditados | verde | CI backend: `CloseRequestJobIT`, `PositionCloseRequestIT` | build-and-test | Met |
| U4-NFR3.10 | U4 security-requirements.md | recusas 409 pelo executor, 1 por hora, fila de 64 | verde | CI backend: `BotRefusalAuditExecutorTest`, `PositionCloseRequestIT` | build-and-test | Met |
| U4-NFR3.11 | U4 security-requirements.md | job usa só tenant e bot do pedido | verde | CI backend: `CloseRequestJobTenantIT` | build-and-test | Met |
| U4-NFR1.1 | U4 security-requirements.md | ledger REAL igual byte a byte depois da exclusão | verde | CI backend: `RealBotDeletionLedgerIT` | build-and-test | Met |
| U4-NFR2.1 | U4 security-requirements.md | encerramento só no REAL; PAPER → 409 sem ler ledger PAPER | verde | CI backend: `RealBotDeletionLedgerIT`; CI smoke: `zz-real-close-delete` | build-and-test | Met |
| U4-NFR5.1 | U4 observability-requirements.md | `real_close_requests_total{result}` uma vez por pedido | verde | CI backend: `CloseRequestMetricsTest` | build-and-test | Met |
| U4-NFR5.2 | U4 observability-requirements.md | `real_close_positions_total{status,reason}` | verde | CI backend: `CloseRequestMetricsTest` | build-and-test | Met |
| U4-NFR5.3 | U4 observability-requirements.md | `real_close_waits_expired_total`, `real_close_holdings_unavailable_total` | verde | CI backend: `CloseRequestMetricsTest` | build-and-test | Met |
| U4-NFR5.4 | U4 observability-requirements.md | recusas com `operation` `CLOSE_REQUEST`/`DELETE` | verde | CI backend: `BotDeletionMetricsTest` | build-and-test | Met |
| U4-NFR5.5 | U4 observability-requirements.md | uma linha por pedido aceito e terminado, sem mint, quantidade ou endereço | verde | CI backend: `RealCloseLogTest` | build-and-test | Met |
| U4-NFR5.6 | U4 observability-requirements.md | alertas atuais contam a venda `CLOSE_REQUEST` | verde | CI backend: `CloseRequestAmbiguousMetricIT` | build-and-test | Met |

### U5 `u5-admin-filter` (43 alvos)

| Target ID | Source | Expected | Actual | Evidence | Owning Stage | Verdict |
|---|---|---|---|---|---|---|
| U5-NFR1.1 | U5 reliability-requirements.md | só leitura de `paper_order` | verde | CI backend: `LedgerArchitectureTest`, `PaperFirstOrderIT` | build-and-test | Met |
| U5-NFR2.1 | U5 tech-stack-decisions.md | afetados PAPER e REAL separados, sem total | verde | CI backend: `DiscoveryUsageIT`, `BetaGoalsCalculatorTest`, `AdminOpenApiContractTest` | build-and-test | Met |
| U5-NFR3.1 | U5 security-requirements.md | rotas só ADMIN: 401 sem sessão, 403 `FORBIDDEN_ROLE` com `REQUEST_FORBIDDEN` | verde | CI backend: `AdminGuestRoutesIT`, `AdminDiscoveryControllerIT` | build-and-test | Met |
| U5-NFR3.2 | U5 security-requirements.md | autor só do token | `createdBy` no corpo → 400 (mais estrito que "ignorado"); autor do token | CI backend: `DefaultFilterCreationIT` | build-and-test | Met |
| U5-NFR3.3 | U5 security-requirements.md | travas no servidor (mínimos, contagem, versão base) | verde | CI backend: `DefaultFilterCreationIT`, `DefaultFilterPolicyTest` | build-and-test | Met |
| U5-NFR3.4 | U5 security-requirements.md | mínimos fixos conferidos no servidor | verde (um passo abaixo e no mínimo) | CI backend: `DefaultFilterPolicyTest` | build-and-test | Met |
| U5-NFR3.5 | U5 security-requirements.md | versão nunca alterada nem apagada | verde, com amostra que viola | CI backend: `U5AdminFilterArchitectureTest` | build-and-test | Met |
| U5-NFR3.6 | U5 security-requirements.md | criação idempotente; outro corpo → 409; recusa não consome a chave | verde | CI backend: `AdminDiscoveryControllerIT` | build-and-test | Met |
| U5-NFR3.7 | U5 security-requirements.md | auditoria falhando → 503 e nenhuma versão | verde | CI backend: `DefaultFilterCreationIT` | build-and-test | Met |
| U5-NFR3.8 | U5 security-requirements.md | cada recusa → um `DEFAULT_FILTER_VERSION_REFUSED` | verde | CI backend: `DefaultFilterCreationIT` | build-and-test | Met |
| U5-NFR3.9 | U5 security-requirements.md | metas sem endereço de carteira | verde no `9283e48` (falhou no `ad62117`, ver `test-results.md`) | CI backend: `AdminBetaGoalsControllerIT.theAnswerHasNoWalletAddress` | build-and-test | Met |
| U5-NFR3.10 | U5 security-requirements.md | conta anonimizada fora das metas | verde no `9283e48` | CI backend: `FirstLoginIT`, `AdminBetaGoalsControllerIT.anAnonymizedAccountIsLeftOut` | build-and-test | Met |
| U5-NFR3.11 | U5 security-requirements.md | logs da U5 sem carteira, sessão, `Authorization` ou chave da CoinGecko | nenhuma linha capturada traz carteira, token de sessão, `Authorization`, `Bearer ` nem o nome da chave da CoinGecko | CI `47584708031` (`182af9b`) backend: `AdminDiscoveryLogsIT` (loop-back 1) | build-and-test | Met |
| U5-NFR3.12 | U5 security-requirements.md | gravação da amostra nunca escreve a chave; Gitleaks varre a amostra | o comando nunca rodou; só o replay sintético foi testado | U5 `code-summary.md` (Pendências) | deployment-execution (gravação pelo fundador antes dos convites) | Unverified |
| U5-NFR3.13 | U5 security-requirements.md | leituras fora da conta só pelo `administration` | verde, com `CrossTenantReadSample` | CI backend: `U5AdminFilterArchitectureTest` | build-and-test | Met |
| U5-NFR3.14 | U5 security-requirements.md | 409 `IDEMPOTENCY_CONFLICT` no contrato C5 | verde | CI backend: `AdminOpenApiContractTest`; CI admin `check:api` | build-and-test | Met |
| U5-NFR4.1 | U5 performance-requirements.md | nenhum arquivo do ciclo muda na U5 | nenhum arquivo de `bots/worker` nem `decision` mudou | `git diff --stat 842b9e8 9283e48 -- apps/api/src/main/java/com/memetrade/bots/worker apps/api/src/main/java/com/memetrade/decision` vazio | build-and-test | Met |
| U5-NFR4.2 | U5 performance-requirements.md | p95 do histórico ≤ 300 ms | dentro do limite (portão no teste) | CI backend: `AdminDiscoveryPerformanceIT` | build-and-test | Met |
| U5-NFR4.3 | U5 performance-requirements.md | p95 dos afetados ≤ 300 ms | dentro do limite (portão no teste) | CI backend: `AdminDiscoveryPerformanceIT` | build-and-test | Met |
| U5-NFR4.4 | U5 performance-requirements.md | p95 da criação ≤ 500 ms | dentro do limite (portão no teste) | CI backend: `AdminDiscoveryPerformanceIT` | build-and-test | Met |
| U5-NFR4.5 | U5 performance-requirements.md | p95 das metas ≤ 1 s | dentro do limite (portão no teste) | CI backend: `AdminDiscoveryPerformanceIT` | build-and-test | Met |
| U5-NFR4.6 | U5 performance-requirements.md | número fixo de consultas com 5 e 20 convidados | verde | CI backend: `AdminBetaGoalsControllerIT` | build-and-test | Met |
| U5-NFR4.7 | U5 performance-requirements.md | afetados numa consulta agregada por modo | verde | CI backend: `DiscoveryUsageIT` | build-and-test | Met |
| U5-NFR4.9 | U5 scalability-requirements.md | metas dentro de 1 s até 200 convidados e 2.000 bots | medido só no volume do beta (20 convidados, 200 bots) | CI backend: `AdminDiscoveryPerformanceIT` | feedback-optimization (nova medida antes de mais de 20 pessoas) | Unverified |
| U5-NFR4.10 | U5 scalability-requirements.md | primeira ordem PAPER por índice, sem `Seq Scan` | `paper_order_bot_created_idx` com 2.000 ordens | CI backend: `PaperFirstOrderIT` | build-and-test | Met |
| U5-NFR4.11 | U5 scalability-requirements.md | histórico sem paginação até 1.000 versões | medido com 50 versões | CI backend: `AdminDiscoveryPerformanceIT` | feedback-optimization | Unverified |
| U5-NFR4.12 | U5 scalability-requirements.md | duas criações paralelas: uma versão e um `FILTER_VERSION_CONFLICT` | verde | CI backend: `DefaultFilterCreationIT` | build-and-test | Met |
| U5-NFR5.3 | U5 observability-requirements.md | log INFO da versão criada e da recusa, sem carteira | uma linha INFO exata por versão criada e por recusa, sem valores do corpo | CI `47584708031` (`182af9b`) backend: `AdminDiscoveryLogsIT` (loop-back 1) | build-and-test | Met |
| U5-NFR5.4 | U5 observability-requirements.md | auditoria `DEFAULT_FILTER_VERSION_CREATED`/`REFUSED` com os detalhes | verde | CI backend: `DefaultFilterCreationIT` | build-and-test | Met |
| U5-NFR5.5 | U5 observability-requirements.md | `correlationId` em toda resposta de erro e no log da recusa | o `correlationId` do corpo (422, 409, 403) é o da requisição e o do MDC da linha de recusa; o 403 é rastreado pelo `REQUEST_FORBIDDEN` | CI `47584708031` (`182af9b`) backend: `AdminDiscoveryLogsIT` (loop-back 1) | build-and-test | Met |
| U5-NFR6.1 | U5 tech-stack-decisions.md | telas M9 e metas acessíveis; 360 px no spec | Jest verde (`DefaultFilterPage.test.tsx`, `BetaGoalsPage.test.tsx`); 360 px não executado | CI admin; spec fora do `verify.sh` | ci-pipeline (spec `zz-admin-default-filter` no `verify.sh`) | Unverified |
| U5-NFR7.1 | U5 reliability-requirements.md | metas com relógio injetável; testes com relógio fixo | verde | CI backend: `BetaGoalsCalculatorTest` | build-and-test | Met |
| U5-NFR7.2 | U5 reliability-requirements.md | teste da amostra só com arquivo, igual no Linux e no Windows | replay verde na CI (Linux) e na Code Generation (Windows) | CI backend: `CoinGeckoSampleReplayTest` | build-and-test | Met |
| U5-NFR8.1 | U5 tech-stack-decisions.md | test-after; testes por risco da U5 verdes | verde | CI backend: `DefaultFilterCreationIT`, `AdminDiscoveryControllerIT`, `DiscoveryUsageIT`, `BetaGoalsCalculatorTest` | build-and-test | Met |
| U5-NFR8.2 | U5 tech-stack-decisions.md | spec do admin por último, recriando a versão 1 | escrito; não executado | spec fora do `verify.sh` | ci-pipeline (linha do responsável no `verify.sh`) | Unverified |
| U5-NFR9.1 | U5 tech-stack-decisions.md | quatro rotas no `openapi-admin.yaml`; tipos gerados | verde | CI backend: `AdminOpenApiContractTest`; CI admin `check:api` | build-and-test | Met |
| U5-NFR10.1 | U5 reliability-requirements.md | nenhuma migração; índice só acréscimo | nenhuma migração (o índice já existia) | CI backend: `PaperFirstOrderIT` | build-and-test | Met |
| U5-NFR10.2 | U5 reliability-requirements.md | três falhas → 503 com código, nada gravado | verde | CI backend: `DefaultFilterCreationIT`, `RiskBandLimitsIT` | build-and-test | Met |
| U5-NFR10.4 | U5 reliability-requirements.md | tela trata 409 de versão e de contagem | verde | CI admin: `DefaultFilterPage.test.tsx` | build-and-test | Met |
| U5-NFR10.5 | U5 reliability-requirements.md | versão e auditoria numa transação | verde | CI backend: `DefaultFilterCreationIT` | build-and-test | Met |
| U5-NFR10.6 | U5 reliability-requirements.md | voltar a imagem remove só as rotas; filtro volta por versão nova | runbook escrito; não ensaiado | `docs/runbooks/discovery.md` seção 7 | deployment-execution (ensaio do rollback) | Unverified |
| U5-NFR11.1 | U5 tech-stack-decisions.md | metas calculadas na consulta, sem tabela nova | verde | CI backend: `BetaGoalsCalculatorTest`, `AdminBetaGoalsControllerIT` | build-and-test | Met |
| U5-NFR11.2 | U5 tech-stack-decisions.md | só ordem PAPER executada conta | verde (um caso por status) | CI backend: `PaperFirstOrderIT` | build-and-test | Met |

## Avaliação de prontidão

| Dimensão | Situação | Motivo |
|---|---|---|
| Pronto para build | **Sim** | os 7 jobs do `ci` e os 4 do `security` verdes no `182af9b` (runs `47584708031` e `47584708040`, com os jobs afetados por 429 do Maven Central repetidos) |
| Pronto para teste | **Sim, com uma lacuna** | todas as suítes da CI verdes; falta o spec `zz-admin-default-filter` na lista do `verify.sh` |
| Pronto para implantação | **Não** | faltam os runs verdes do `load-test` (`u5`, `pnl-by-mode`, `real`) do mesmo SHA, exigidos pela regra de implantação; os testes da IaC; e a amostra da CoinGecko (bloqueia os convites) |

**Predicado do Step 9:** a etapa falhou de novo (29 `Unverified`, nenhum comando falhou e nenhum alvo `Not Met`). Pela escada de falhas:

- **Rung 1 (dentro da etapa):** nada a corrigir aqui; os 29 alvos só têm prova fora deste ambiente.
- **Rung 2 (classificação e impacto):** as três lacunas de teste da U5 foram fechadas pelo loop-back 1 (`test-results.md`, Loop-Back Log). Para os 29 restantes não existe conserto no código gerado nem numa dimensão trocável: dependem de runs do `load-test`, da implantação na mainnet, da observabilidade na nuvem, do Terraform e de ações do responsável (linha do `verify.sh`, amostra da CoinGecko). A correção do `traceability.json` da U2 (alvo de `NFR3.8` e `NFR5.7` para `apps/api/src/main/java/com/memetrade/bots/infra/BotRefusalAuditExecutor.java`) é um ajuste de registro que exige reabrir a U2.
- **Rung 4:** sem conserto identificável no código, a decisão vai ao fundador (variante sem conserto: aceitar a falha registrada ou parar).

## Limitações e pendências

1. **`load-test` (dono: performance-validation):** nenhum run para os commits do intent. Os portões de 500 ciclos por grupo do `u5` (U1) e do `real` (U3) provavelmente não fecham com a duração padrão (pendências da U1 e da U3); nenhum limite foi mudado.
2. **Spec `zz-admin-default-filter`:** a linha do `verify.sh` é do responsável, depois de `e2e/zz-real-close-delete`.
3. **Amostra da CoinGecko (FR3.5, AC5.3.1, BR5.1):** o fundador roda `bash scripts/record-coingecko-sample.sh` com a chave no `.env`, comita a amostra com o teste e remove o arquivo de `pending/`. Bloqueia os convites.
4. **Testes da IaC:** `terraform -chdir=infra/terraform test` (com `close_requests_flag.tftest.hcl`, `data_instance_class.tftest.hcl` e `services_secrets.tftest.hcl` atualizado), `terraform validate` e Checkov antes do próximo `apply`.
5. **Observabilidade na nuvem:** as métricas novas e a entrega do `DiscoveryBotStarved` ao fundador só são conferidas na Observability Setup.
6. **Linha `CYCLE_SELECTION_RECORDS` no `RetentionCatalog` (U1, BR2.5):** decisão do fundador, porque mexe na tabela de retenção publicada nos termos v3.
7. **Pendências da CI do responsável** (`team.md`): ações em Node 24, CodeQL v4, Terraform e Checkov na CI, e o `deploy.yml`.
8. **`pnpm audit`:** 10 achados moderados em cada app web (aviso, abaixo do portão Alto).
