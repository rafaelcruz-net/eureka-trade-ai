# Instruções de testes de desempenho — intent `261201-bot-delete-discovery`

Data: 2026-12-05. Commit de referência: `9283e48`. Há requisitos de desempenho em todas as cinco Units, então este arquivo existe mesmo na estratégia `Standard`.

Fontes: `nfr-requirements/performance-requirements.md` e `scalability-requirements.md` e `nfr-design/performance-design.md` de cada Unit; `code-generation-plan.md`, `unit-test-instructions.md` e `code-summary.md` de cada Unit; `team.md` (Testing Posture, Desempenho; Deployment); `project.md` (Testing Posture, GC e heap no relatório de carga).

## 1. Dois tipos de medida

1. **ITs de medida (Failsafe, na CI):** rodam dentro do `mvnw verify` do backend, sobre PostgreSQL real em contêiner. A maioria registra o p95 no log e falha só por resposta errada, nunca pelo tempo (`team.md`: teste instável é defeito). A exceção é o `AdminDiscoveryPerformanceIT` da U5, que tem o portão de p95 no próprio teste.
2. **Cenários do workflow manual `load-test`:** sobem o ambiente com os perfis `test,loadtest`, rodam `scripts/load/load-test.mjs` e publicam o relatório como artefato. Eles são o portão da implantação: sem devnet, uma implantação na mainnet que toca o REAL, o TxSigner ou uma leitura pesada só sai com um run verde do `load-test` do mesmo SHA (`team.md`, Desempenho e Deployment). Dono: **performance-validation**.

## 2. Metas medidas por IT (dono: build-and-test)

| Target ID | Caminho | Meta | Teste | Portão no teste |
|---|---|---|---|---|
| U1-NFR4.3 | consulta da seleção (top 10) | p95 ≤ 100 ms na semente de 10.000 tokens | `DiscoveryListingMeasurementIT` (50 aquecimentos, 1.000 medidas) | não; confere plano com `market_token_resolved_liq_idx`, sem `Aggregate`, 11 linhas |
| U1-NFR4.10 | último ciclo e gauge de 24 h com 8,64 milhões de registros | índice `cycle_selection_record_hit_idx` | `DiscoveryStarvationMeasurementIT` | não |
| U2-NFR4.3 | `DELETE /bots/{botId}` e `POST .../deletion/undo` | p95 ≤ 300 ms | `BotDeletionTimingIT` (20 aquecimentos, 200 medidas) | não |
| U2-NFR4.5 | marca nas leituras de produto | sem `Seq Scan` em `bot_deletion` (10.000 bots, 3.000 marcados) | `BotDeletionPlanIT` | plano conferido |
| U3-NFR4.4 | etapa 3 do rascunho e `PUT /selection` com o aceite | p95 ≤ 300 ms | `RealDiscoveryAcceptanceTimingIT` (200 medidas) | não |
| U3-NFR4.7, U3-NFR4.8 | candidatos com 1.000 e 1.001 mints bloqueados | dentro do prazo de 1 s; array tratado como conjunto | `RealDiscoveryCandidatesPlanIT` | plano conferido |
| U3-NFR4.9 | existe aceite do bot (10.000 aceites) | índice `(bot_id)`, sem `Seq Scan` | `RealDiscoveryAcceptancePlanIT` | plano conferido |
| U4-NFR4.1, U4-NFR4.2 | pedido de encerramento e exclusão REAL | p95 ≤ 1 s | `RealCloseRequestTimingIT` (12 amostras) | não |
| U4-NFR4.4 | pedido de 10 tokens sem espera | termina em até 15 min | `RealCloseTenTokensIT` (relógio do job controlado) | resultado `COMPLETED` |
| U4-NFR4.8 | consultas novas com 10.000 pedidos | índices parciais dos itens abertos e chaves | `RealCloseRequestPlanIT` | plano conferido |
| U5-NFR4.2 a U5-NFR4.5 | histórico, afetados, criação e metas no volume do beta (20 convidados, 200 bots, 2.000 ordens PAPER, 50 versões) | p95 ≤ 300, 300, 500 e 1.000 ms | `AdminDiscoveryPerformanceIT` (5 aquecimentos, 50 medidas por rota) | **sim**: `isLessThanOrEqualTo` por rota |
| U5-NFR4.6 | metas | número fixo de consultas com 5 e com 20 convidados | `AdminBetaGoalsControllerIT` | sim |
| U5-NFR4.10 | primeira ordem PAPER por bot | `EXPLAIN` com 2.000 ordens usa `paper_order_bot_created_idx`, sem `Seq Scan` | `PaperFirstOrderIT` | sim |

Como rodar só as medidas:

```bash
./apps/api/mvnw -q -f apps/api/pom.xml verify -Dit.test='DiscoveryListingMeasurementIT,DiscoveryStarvationMeasurementIT' -Dtest=none -Dsurefire.failIfNoSpecifiedTests=false
cd apps/api && ./mvnw -q -DskipTests=false -Dtest=none -Dsurefire.failIfNoSpecifiedTests=false -Dit.test='BotDeletionTimingIT,BotDeletionPlanIT,RealDiscoveryAcceptanceTimingIT,RealDiscoveryCandidatesPlanIT,RealDiscoveryAcceptancePlanIT,RealCloseRequestTimingIT,RealCloseTenTokensIT,RealCloseRequestPlanIT,AdminDiscoveryPerformanceIT,AdminBetaGoalsControllerIT,PaperFirstOrderIT' verify
```

Os valores saem no log (`grep -E "p95|measurement|timing"` no log do job `backend`). Testes que medem tempo esperam o pool de blocos do P&L ficar livre antes de medir (regressão do `MismatchAuditAfterTheBlockIT`).

## 3. Cenários do `load-test` (dono: performance-validation)

| Cenário | Metas desta intent | Instrumentação entregue |
|---|---|---|
| `u5` | U1-NFR4.1 (p95 dos bots em descoberta ≤ 1,2 × p95 dos `CUSTOM_RULES` do mesmo run, e `CUSTOM_RULES` ≤ 1,2 × o último relatório aprovado do `u5`; pelo menos 500 ciclos por grupo; pelo menos 80% dos ciclos de descoberta com 1 token selecionado); U1-NFR4.2 (`U5_LIMITS.cycleS` = 2 s); U1-NFR4.11 (20 pessoas); U2-NFR4.2 e U2-NFR4.7 (limites do `u5` com 30% dos bots marcados) | `scripts/load/u5-discovery.mjs`, `bot-deletion-seed.mjs`, `load-test.mjs`; o portão (b) lê `U5_BASELINE_CUSTOM_P95_MS` e, sem ela, o relatório diz "não conferido" |
| `pnl-by-mode` | U2-NFR4.1 e U2-NFR4.7 (p95 de `GET /api/v1/pnl/by-mode` ≤ 1 s e os demais `PNL_LIMITS`, com 30% dos bots marcados, metade com ordens) | `bot-deletion-seed.mjs` (4 de 12 bots excluídos por pessoa) |
| `real` | U1-NFR4.13 (cenário `real` verde, porque o caminho novo da seleção vale para bots REAL com regras); U3-NFR4.1 (p95 do ciclo REAL em descoberta ≤ 1,2 × p95 do REAL com regra própria, 500 ciclos por grupo); U3-NFR4.2 (limites de `real-stats.mjs`, inclusive `CICLO-WORKER` p95 ≤ 2.000 ms); U3-NFR4.3; U3-NFR4.10 (21 carteiras, 3 bots REAL, um em descoberta, lista de 50 mints); U4-NFR4.5, U4-NFR4.9, U4-NFR4.17 (ciclo sem piora; um encerramento e exclusão por carteira) | `scripts/load/real.mjs`, `real-stats.mjs` (`closingSummary`, `closingFailures`, grupos por `selection=<kind>`) |

Como rodar (manual, só o responsável dispara):

```bash
gh workflow run load-test -f scenario=u5 --ref main
gh workflow run load-test -f scenario=pnl-by-mode --ref main
gh workflow run load-test -f scenario=real --ref main
gh run list --workflow load-test --limit 5
```

Localmente, com o Docker no ar: `SPRING_PROFILES_ACTIVE=test,loadtest LOAD_SCENARIO=<cenário> bash scripts/load-test.sh`. O relatório registra, sem portão, as pausas do GC e o heap usado (`project.md`).

**Riscos conhecidos, já registrados na Code Generation:** com slots de 5 min, um run de 30 min do `u5` dá uns 120 ciclos de descoberta, abaixo dos 500 do portão (U1, pendência 2); com 21 carteiras, um run de 25 min do `real` pode não chegar a 500 ciclos de descoberta REAL (U3, lacunas). Nenhum limite foi mudado: o run precisa de `DURATION_S` maior ou de mais pessoas, e a decisão é da performance-validation.

**Situação no `9283e48`:** nenhum run do `load-test` existe para os commits deste intent. O último run (`46555212466`, `success`) é de 2026-12-01, anterior ao primeiro commit da U1.

## 4. Testes offline dos cenários

```bash
node --test scripts/load/*.test.mjs
```

Conferem as sementes, os portões e o relatório com dublês, sem subir o ambiente. Não rodam na CI. No `9283e48`, nesta etapa: 129 testes, 0 falhas.

## 5. Regressão

Uma meta que passa do limite num run do `load-test` é falha da implantação, não do teste: o limite não é afrouxado para passar (`org.md`, Testing Posture). Os ITs de medida guardam o histórico do p95 no log de cada run do `ci`, o que permite comparar commits.
