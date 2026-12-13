# Rastreabilidade entre as Units — Gráficos do canvas

Base: a saída de `aidlc engine sensor-traceability --stage build-and-test` (rodado em 2026-12-13, sobre os `traceability.json` de `u1-pnl-chart`, `u2-scanner-trend` e `u3-token-price-chart`), mais `test-results.md` e `build-and-test-summary.md` desta pasta para o estado da prova de cada ID.

## Veredito

**Falha** (`"pass": false`). A conferência acha **um ID não coberto: `NFR8`** (observabilidade). Ele cai porque a U3 deixou `NFR8.10` (os três alarmes da passada do preço em `infra/observability/` e no CloudWatch) e `NFR8.11` (SLI e SLO candidatos) como `Deferred`, ou seja, não construídos. Os dois são dos estágios de operação deste intent (observability-setup), como `team.md` (Deployment, "Gráficos do canvas e publicação") prevê.

Todo o resto está coberto: **31 de 31 FRs**, **61 de 61 ACs** e **12 de 13 NFRs**. Três itens da U2 estão marcados `N/A` com motivo.

Os IDs foram descobertos pela conferência a partir dos `upstream_ids` e da `coverage` de cada `traceability.json`. Nenhum ID foi acrescentado à mão.

## Cobertura por ID

### Requisitos funcionais (31, todos cobertos)

| IDs | Unit dona | Coberto por (ACs) | Estado da prova |
|---|---|---|---|
| FR1.1 a FR1.13 | U1 | AC1.1.x, AC1.2.x, AC1.3.x, AC4.1.x | provado: testes do backend e do `apps/web` no `ci` 49163904407 e `e2e/zz-pnl-chart` verde |
| FR2.1 a FR2.8 | U2 | AC2.1.x, AC2.2.x, AC2.3.x | provado: testes do `ci` e `smoke.spec.ts` com as colunas novas |
| FR3.1 a FR3.5 | U3 | AC3.1.x, AC3.2.x, AC4.5.x | provado: testes do `ci` e `u4-discovery` com o gráfico de preço |
| FR4.1 a FR4.4 | U1, U2, U3 | ACs de lacuna e `unknown` das três Units | provado |
| FR5.1 | U1, U2, U3 | AC4.3.1 a AC4.3.3 | construído (cenário `charts` e o teste dele, 12 de 12); a execução do cenário fica para a performance-validation |

### Critérios de aceite (61, todos cobertos)

| IDs | Unit | Alvo (um arquivo por ID, como a conferência lista) | Estado da prova |
|---|---|---|---|
| AC1.1.1, AC1.1.2, AC1.3.1 a AC1.3.4 | U1 | `apps/web/src/features/dashboard/PnlChartCard.test.tsx` | provado (`frontend`) |
| AC1.1.3, AC1.4.1, AC1.4.2 | U1 | `apps/api/.../pnl/web/PnlHistoryControllerIT.java` | provado (7/7) |
| AC1.1.4 | U1 | `apps/api/.../architecture/NeverSumModesArchitectureTest.java` | provado (6/6) |
| AC1.1.5, AC1.2.4, AC1.2.5 | U1 | `apps/api/.../pnl/domain/PnlSeriesAssemblerTest.java` | provado (12/12) |
| AC1.1.6 | U1 | `apps/web/src/components/charts/LineChart.test.tsx` | provado |
| AC1.2.1, AC1.2.3, AC4.1.4 | U1 | `apps/api/.../pnl/application/PaperPnlHistoryPassTest.java` | provado (11/11) |
| AC1.2.2, AC4.1.3, AC4.1.6 | U1 | `apps/api/.../pnl/application/PaperPnlHistoryPassIT.java` | provado (7/7) |
| AC1.2.6, AC1.5.1 | U1 | `apps/web/src/features/dashboard/pnl-chart-view.test.ts` | provado |
| AC1.5.2 | U1 | `apps/web/src/components/charts/PeriodToggle.test.tsx` | provado |
| AC1.5.3 | U1 | `apps/web/src/app/theme.test.ts` | provado |
| AC1.5.4, AC1.5.5 | U1 | `apps/web/e2e/zz-pnl-chart/pnl-chart.spec.ts` | provado: 4 de 4 no `smoke` e no `e2e` |
| AC4.1.1, AC4.4.1 | U1 | `apps/api/.../pnl/infra/JdbcPnlSnapshotStoreIT.java` | provado (7/7) |
| AC4.1.2 | U1 | `apps/api/.../bots/application/BotDirectoryAccountsWithPaperBotsIT.java` | provado (6/6) |
| AC4.1.5 | U1 | `scripts/load/charts.mjs` | construído; a medida (1 000 contas em menos de 5 min) é da performance-validation |
| AC4.4.2 | U1 | `apps/api/.../privacy/AnonymizationIT.java` | provado (1/1) |
| AC4.4.3 | U1 | `apps/api/.../privacy/PrivacyRetentionConformanceTest.java` | provado (4/4) |
| AC2.1.1, AC2.2.4 | U2 | `apps/web/src/features/scanner/trend-cells.test.tsx` | provado |
| AC2.1.2 | U2 | `apps/web/src/features/scanner/change24h-format.test.ts` | provado |
| AC2.1.3 | U2 | `apps/api/.../marketdata/domain/PriceChangeCalculatorTest.java` | provado (13/13) |
| AC2.1.4, AC2.3.1 | U2 | `apps/web/src/features/scanner/ScannerScreen.test.tsx` | provado |
| AC2.2.1, AC2.2.2 | U2 | `apps/api/.../marketdata/domain/TrendAssemblerTest.java` | provado (10/10) |
| AC2.2.3 | U2 | `apps/web/src/components/charts/Sparkline.test.tsx` | provado |
| AC2.2.5 | U2 | `apps/api/.../scanner/ScannerTrendsControllerIT.java` | provado (7/7) |
| AC2.2.6 | U2 | `apps/web/src/features/scanner/ScannerTable.tsx` | construído; o comportamento é conferido pelos testes da tela e pelo `smoke.spec.ts` |
| AC2.3.2, AC2.3.3 | U2 | `apps/web/src/features/scanner/useScannerTrends.test.tsx` | provado |
| AC3.1.1, AC3.2.2, AC3.2.3 | U3 | `apps/web/src/features/scanner/token-price-detail.test.tsx` | provado |
| AC3.1.2 | U3 | `apps/api/.../marketdata/domain/PriceSeriesAssemblerTest.java` | provado (13/13) |
| AC3.1.3, AC4.5.3 | U3 | `apps/api/.../marketdata/domain/HourlyPriceRulesTest.java` | provado (15/15) |
| AC3.1.4 | U3 | `apps/api/.../scanner/TokenPriceHistoryControllerIT.java` | provado (7/7) |
| AC3.1.5, AC3.2.1 | U3 | `apps/web/src/features/scanner/price-chart-view.test.ts` | provado |
| AC4.5.1, AC4.5.2 | U3 | `apps/api/.../marketdata/infra/HourlyPricePassIT.java` | provado (8/8) |
| AC4.2.1 | U1 e U3 | `ChartSeriesSchedulerTest.java` (U1); `HourlyPricePassTest.java` (U3) | provado (7/7 e 10/10) |
| AC4.2.2 | U1 e U3 | `ChartSeriesSchedulerTest.java` (U1); `HourlyPricePass.java` (U3) | provado |
| AC4.3.1 | U1, U2, U3 | `load-test-charts.test.mjs` (U1, U2); `charts.mjs` (U3) | construído; o p95 ≤ 1 s e os 900 MB só saem do run do cenário (performance-validation) |
| AC4.3.2 | U1, U2, U3 | `load-test-charts.test.mjs` | construído; o relatório com GC, heap e duração da passada sai do run (performance-validation) |
| AC4.3.3 | U1, U2, U3 | `load-test-charts.test.mjs` (U1); `charts.mjs` (U2); `u3-token-price-chart/code-generation/code-summary.md` (U3) | entregue: o texto pronto do `load-test.yml` está no `code-summary.md` da U3 e substitui os da U1 e da U2; colar é ação do fundador |

### Requisitos não funcionais (13; 12 cobertos)

| ID | Units | Estado na conferência | Estado da prova |
|---|---|---|---|
| NFR1 | U1, U2, U3 | coberto; `N/A`: U2 NFR1.7 (ordem de correção, só se a carga reprovar) | parcial: plano, consultas e tempos da geometria provados na CI; p95, memória, GC, heap e duração das passadas esperam o cenário `charts` (performance-validation) |
| NFR2 | U1, U2, U3 | coberto | provado |
| NFR3 | U1 | coberto | provado |
| NFR4 | U1, U2, U3 | coberto | provado |
| NFR5 | U1, U2, U3 | coberto | parcial: volumes e limpezas provados; o tamanho da tabela horária (`pg_total_relation_size`) e a projeção dos retratos esperam o relatório do cenário |
| NFR6 | U1, U2, U3 | coberto | provado |
| NFR7 | U1, U3 | coberto | parcial: comportamento das passadas provado; a passada do P&L com 1 000 contas abaixo de 5 min espera o cenário |
| **NFR8** | U1, U2, U3 | **não coberto**: `not_built` U3 NFR8.10 e NFR8.11; `N/A`: U2 NFR8.7 (alarme candidato) e NFR8.8 (SLI e SLO candidatos) | métricas e logs provados por teste; alarmes, publicação no CloudWatch e SLOs ficam para a observability-setup |
| NFR9 | U1, U2, U3 | coberto | provado |
| NFR10 | U1, U2, U3 | coberto | parcial: o painel e o scanner em 360 px provados no navegador; o painel do detalhe do token em 360 px só pelas capturas, sem run |
| NFR11 | U1, U2, U3 | coberto | provado |
| NFR12 | U1, U2, U3 | coberto | provado |
| NFR13 | U1, U2, U3 | coberto | provado |

## Elementos não cobertos e sem prova

1. **`NFR8` (único ID não coberto):** U3 NFR8.10 (alarmes de falha repetida, de passada sem execução e de `1D` atrasado) e U3 NFR8.11 (SLI e SLO). Etapa dona: observability-setup. Ao escrever as regras, use o rótulo que cada métrica publica: `result` em `charts_pass_runs_total`, `scanner_trend_reads_total` e `charts_price_reads_total`, e `outcome` em `charts_series_reads_total`.
2. **Medidas do cenário `charts`** (AC4.1.5, AC4.3.1, AC4.3.2; partes de NFR1, NFR5 e NFR7): construídas e com o teste do cenário verde, mas sem run. Antes, o fundador precisa colar o trecho do `load-test.yml`. Etapa dona: performance-validation.
3. **Painel do detalhe do token em 360 px** (parte de NFR10, U3 NFR10.1): nenhum spec mede; a prova é o run do `captures`, ação manual do fundador, sem etapa posterior dona.

Esses elementos aparecem no gate deste estágio como achados.

## Assumptions & Open Questions

None.
