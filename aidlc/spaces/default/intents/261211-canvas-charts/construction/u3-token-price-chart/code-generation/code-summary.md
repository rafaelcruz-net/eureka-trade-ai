# Resumo do código — U3 `u3-token-price-chart`

Base: `code-generation-plan.md` aprovado (Steps 1 a 17), `unit-test-instructions.md` e o Testing Contract `custom` (`sha256:9a3f328c...`). A lista completa de arquivos está em `source-manifest.json`, e o rastreio de cada AC, BR e NFR está em `traceability.json`.

## Situação dos passos

- **Steps 1 a 16:** feitos e marcados no plano.
- **Step 17:** feito e marcado.
  - Os testes de lista fechada que a Unit alcança rodaram e passaram: `RouteRegistryTest`, `U7ContractsTest`, `GuestOpenApiContractTest`, `RetentionEnforcerDeclarationTest`, `ProblemResponseTest` (catálogo de erros), `MetricsLabelsIT`, `AnonymizationMigrationIT`, `Migration0026IT`, `Migration0032IT`, `Migration0033IT`, `Migration0034IT`, `U4ArchitectureTest` e as outras 20 classes `*ArchitectureTest`.
  - Também rodaram e passaram os testes que percorrem todas as rotas: `TermsReacceptanceRoutesIT`, `AdminGuestRoutesIT`, `AdminOpenApiContractTest`, `U5OpenApiContractTest`, `U8OpenApiContractTest`, `U9OpenApiContractTest` e `TenantFromClientScanTest`.
  - O Jest completo do `apps/web` com cobertura passou, com 94,92% de linhas.
  - O piso de 80% do backend não foi conferido aqui: o `mvnw verify` completo com o JaCoCo não roda nesta máquina. Ele fica para o job `backend` do `ci` do commit, como na U1 e na U2.
  - O `code-summary.md`, o `traceability.json` e o `source-manifest.json` estão escritos.

## Arquivos

**Backend, criados:**
- `marketdata.api` (C6, mudança aditiva): `PriceWindow` (`H1`, `H4`, `D1`), `PriceSeriesView`, `PriceSeriesPoint` e `PriceSeriesValue` (selado: `Known(BigDecimal)` ou `Unknown(Reason)`, com `NO_SAMPLE`, `NOT_RECORDED` e `BEFORE_HISTORY`).
- `marketdata.domain`: `HourlyPriceRules` (ponto horário, horas graváveis, corte de 7 dias), `PassBudget` (orçamento de 4 min) e `PriceSeriesAssembler` (as três janelas, `firstPointAt` e a direção pela `TrendDirections` da U2).
- `marketdata.infra`: `HourlyPricePass` (segunda `SeriesPass`, `@Order(2)`, nome `price`), `JdbcHourlyPriceStore` (gravação de uma hora, `L`, fontes habilitadas e limpeza), `LatestPriceHourTracker` (medidor `charts_price_latest_hour_age_seconds`) e `ListingMembership` (o predicado de pertença à lista, compartilhado com a lista do scanner).
- `scanner.web`: `TokenPriceHistoryController`, `TokenPriceHistoryDtos` e `TokenInput` (a regra única de chain e mint da tendência e da série).
- Changeset `0036-hourly-token-price.sql`: a tabela `hourly_token_price` e os privilégios dela.

**Backend, modificados:**
- `PriceHistoryQuery` (método `series`, aditivo) e `JdbcPriceHistoryQuery` (a leitura da série numa instrução por pedido).
- `JdbcMarketListingQuery`: o predicado da lista passa a vir de `ListingMembership`, com o mesmo SQL.
- `ScannerTrendsController` (usa `TokenInput`), `ScannerMetrics` (`charts.price.reads`), `ScannerRateLimitFilter` (a série no grupo `scanner`) e `ErrorCode` (`TOKEN_NOT_FOUND`).
- `db.changelog-master.yaml`, `route-registry.yml` (a rota como `GLOBAL`) e `openapi-guest.yaml` (só acréscimos: a rota C4 e os esquemas da série).

**Tela:**
- Criados:
  - `features/scanner/price-chart-view.ts`, `useTokenPriceHistory.ts`, `TokenPriceSummary.tsx` e `TokenDetailPriceChart.tsx`.
- Modificados:
  - `components/charts/LineChart.tsx`: props `tickStep`, `narrowTicks` e `size`, todas opcionais, uma mudança aditiva do C7;
  - `AssessmentPanel.tsx`: prop `row` opcional; o topo e o gráfico entram antes da avaliação e fora da região `aria-live` dela;
  - `ScannerScreen.tsx`: passa ao painel a linha atual do token;
  - `guest-api.ts`: `getTokenPriceHistory`;
  - `messages.ts`;
  - `schema.d.ts`, regenerado pelo `gen:api`.

**Ponta a ponta:** `apps/web/e2e/u4-discovery/smoke.spec.ts`.

**Carga:** `scripts/load/charts.mjs`, `scripts/load/load-test-charts.test.mjs` e `scripts/load/load-test.mjs`.

Nenhum arquivo apagado. `.github/workflows/`, `scripts/verify.sh`, o `pom.xml` e o `package.json` não foram tocados. Nenhum arquivo copiado entre o `apps/web` e o `apps/admin` mudou.

## Decisões de implementação

- **Mudança aditiva do C6:**
  - `series(TokenId, PriceWindow, Instant)` devolve `Optional<PriceSeriesView>`. O vazio quer dizer "token sem registro" e vira `404 TOKEN_NOT_FOUND`.
  - O balde é derivado da janela (`PriceSeriesView.bucket()`), e a série sempre tem 12, 48 ou 24 pontos, o que o próprio tipo confere.
- **Regras puras, testadas antes:**
  - O ponto de uma hora e o de um balde de 5 min saem da mesma função, `HourlyPriceRules.latestValid`: a maior `observedAt` em `[início, fim)` e, no empate, a menor fonte.
  - As horas graváveis vão de `max(L + 1 h, C − 23 h)` até `piso_hora(agora − 1 h 5 min)`.
  - O orçamento compara o relógio injetável com `agora + 4 min` antes de cada hora e de cada lote.
  - O corte da limpeza é `agora − 7 dias`, com comparação estrita.
- **Gravação de uma hora:**
  - Uma única instrução por hora: a lista do scanner no instante da passada (`ListingMembership`), as amostras da hora escolhidas com `DISTINCT ON`, e um `LEFT JOIN` que grava `KNOWN` ou `UNKNOWN`.
  - `ON CONFLICT DO NOTHING`, e um CTE devolve só as contagens das linhas inseridas.
  - As fontes habilitadas entram como `text[]` e são lidas uma vez por passada.
  - Cada hora roda numa transação `REQUIRES_NEW` com `lock_timeout` de 1 s.
- **Passada:**
  - Uma hora que falha interrompe as seguintes, e a limpeza roda mesmo assim. Uma falha de qualquer parte devolve `failed=true` e nunca é lançada ao agendador.
  - Os eventos `charts_price_pass_deferred` e `charts_price_pass_catchup` levam só contagens.
  - O medidor da idade é atualizado no fim de toda passada, inclusive `skipped_locked`, e só é registrado depois do primeiro `L`.
- **Leitura da série:**
  - Uma instrução por pedido, em `UNION ALL`: a existência do token, a amostra válida mais antiga (ou `L` e o primeiro ponto, no 1D) e as linhas da janela.
  - Roda na transação só de leitura de hoje, com o `statement_timeout` de `memetrade.marketdata.trend-read-timeout`.
  - A montagem dos baldes fica no `PriceSeriesAssembler`.
  - No 1h e no 4h, o SQL devolve as amostras válidas da janela (no máximo 96), e a escolha por balde é feita em Java pela mesma função do ponto horário.
- **Rota:**
  - Valida nesta ordem: `window` (uma vez e exata), `chain` e `mint` (`TokenInput`).
  - `400` sem eco, `404 TOKEN_NOT_FOUND` com tipo próprio (`.../problems/token-not-found`), e `503` com `WARN` `event=charts_price_read_failed`, sem token nem SQL.
  - A métrica `charts_price_reads_total{result,window}` usa `none` quando a janela não chega válida.
- **Limitador:** o padrão `/api/v1/tokens/[^/]+/[^/]+/price-history` entra no grupo `scanner`. No `429`, o rótulo `window` vem da query bruta só quando o valor é exatamente `1h`, `4h` ou `1D`.
- **Tela:**
  - O estado do gráfico segue a ordem total de BR5.3.
  - `historySince` aparece quando o primeiro ponto é `BEFORE_HISTORY` e há `KNOWN`, no `partial` e no `gap`.
  - A direção vem sempre da resposta.
  - O hook relê a cada 5 min sem voltar ao carregamento, descarta resposta atrasada por número de pedido, aborta com `AbortController` e para tudo ao fechar o painel.
  - O erro fica dentro do gráfico (`role="alert"`, selo de erro e "Tentar de novo").
  - Nenhum `style` e nenhum texto dentro dos componentes.
- **Carga:**
  - 5 000 tokens sintéticos (mints Base58 de 44 caracteres, os dígitos escritos como as letras de `a` a `j`, para o SQL gerar o mesmo mint), com 24 h de amostras nas duas fontes, a observação atual que os põe na lista e 20 000 pontos com mais de 7 dias.
  - No fim do aquecimento, os pontos recentes são apagados.
  - As 20 pessoas leem 1h, 4h e 1D do token de cada uma a cada 10 s.
  - Os portões são p95 de até 1 s por janela, nenhuma resposta diferente de 200 e "medida inválida" quando nenhuma passada do preço gravou mais de uma hora (pelo menos 2 × 5 000 pontos) na janela.
  - O relatório ganha a seção "Série de preço do detalhe (U3)".

## Desvios do plano

1. **Método `series` na interface:** os tipos do Step 2 entraram no Step 2. O método da interface entrou com a implementação no Step 7, para o código de produção continuar compilando enquanto os testes do Step 3 ficavam vermelhos. O resultado final é o do plano.
2. **Rótulo da métrica da leitura:** usei `result`, como o plano diz (Step 9) e como a U2 fez. O `observability-design.md` diz `outcome`.
3. **Classes de teste com outro nome ou a mais:**
   - O rollback do changeset ficou em `Migration0036IT`, no pacote `db`, porque o `changesetsFrom` é visível só ali. A tabela é testada em `HourlyPriceTableIT`.
   - O teste da rota não tem uma `TokenPriceHistoryControllerTest` de unidade, porque o IT cobre todos os casos.
   - Os testes da tela ficaram em `price-chart-view.test.ts`, `useTokenPriceHistory.test.tsx`, `token-price-detail.test.tsx` (topo, gráfico e painel) e `token-price-history-routes.test.ts`.
4. **`EXPLAIN` com volume:** com as tabelas pequenas do Testcontainers, o planejador pode preferir `Seq Scan`. Os testes do `EXPLAIN` semeiam 5 000 amostras de outro token (e 4 800 pontos horários, na leitura) e rodam `ANALYZE` antes. A conferência do token (`Seq Scan on token`) ficou de fora, porque a tabela de tokens do teste é pequena demais para o plano ser estável.
5. **Limpeza no orçamento:** além de não começar hora nova, a passada não começa lote de limpeza depois do orçamento (`purgeDeferred=true` no evento), como diz o `reliability-design.md`.
6. **Teste instável observado (não é desta Unit):** na primeira rodada do Jest completo com cobertura, um caso do `components/charts/chart-geometry.test.ts` (da U2, sem mudança minha) falhou. Ele passa isolado e passou na rodada seguinte do Jest completo (1 665 de 1 665). Pelo padrão, é o teste de tempo das 100 sparklines (abaixo de 16 ms), sensível à carga da máquina com cobertura. Pela prática de "teste instável é defeito", fica registrado aqui para você decidir o tratamento.

## Testes

**Ordem antes do código (Steps 3 e 4).** Os dois arquivos falharam primeiro na compilação, por classe ausente, com o código de produção compilando, e passaram depois da implementação:

| Classe | Resultado |
|---|---|
| `HourlyPriceRulesTest` | 15/15 |
| `PriceSeriesAssemblerTest` | 13/13 |

**Demais testes novos ou ampliados do backend:**

| Classe | Resultado |
|---|---|
| `HourlyPricePassTest` | 10/10 |
| `HourlyPricePassIT` | 8/8 |
| `HourlyPriceTableIT` | 4/4 |
| `Migration0036IT` | 2/2 |
| `JdbcPriceHistoryQuerySeriesIT` | 7/7 |
| `TokenPriceHistoryControllerIT` | 7/7 |
| `ScannerRateLimitFilterTest` | 4/4 |
| `ScannerRateLimitIT` | 7/7 |
| `GuestOpenApiContractTest` | 25/25 |
| `ProblemResponseTest` | 6/6 |
| `U4ArchitectureTest` | 9/9 |
| `ChartSeriesSchedulerTest` | 7/7 |
| `MetricsLabelsIT` | 2/2 |

**Testes existentes conferidos e verdes:**
- `TrendAssemblerTest` (10), `PriceChangeCalculatorTest` (13), `JdbcPriceHistoryQueryIT` (8), `ScannerTrendsControllerIT` (7), `ScannerIT` (8), `ScannerListChange24hIT` (2), `ScannerRoutesIT` (8), `ScannerControllerTest` (13), `ScannerServiceTest` (14) e `ScannerMetricsTest` (3);
- `PaperPnlHistoryPassIT` (7), `RouteRegistryTest` (9), `U7ContractsTest` (6), `RetentionEnforcerDeclarationTest` (7) e as classes `RuntimeSettingsGuard*Test`;
- `MigrationsIT` (18), `Migration0026IT` (3), `Migration0032IT` (5), `Migration0033IT` (7), `Migration0034IT` (7) e `AnonymizationMigrationIT` (6);
- `TermsReacceptanceRoutesIT` (3), `AdminGuestRoutesIT` (3) e as 21 classes `*ArchitectureTest`.

O `spotless:check` da API está limpo. O Docker estava disponível, e todos os ITs rodaram nesta máquina, em grupos pequenos.

**Comando final da Unit no backend:**

```bash
./apps/api/mvnw -f apps/api/pom.xml -Djacoco.skip=true -Dtest='HourlyPriceRulesTest,PriceSeriesAssemblerTest,HourlyPricePassTest,ScannerRateLimitFilterTest,ChartSeriesSchedulerTest,ProblemResponseTest,RouteRegistryTest,U7ContractsTest,GuestOpenApiContractTest,RetentionEnforcerDeclarationTest,U4ArchitectureTest' -Dit.test='HourlyPriceTableIT,Migration0036IT,HourlyPricePassIT,JdbcPriceHistoryQuerySeriesIT,TokenPriceHistoryControllerIT,ScannerRateLimitIT,MetricsLabelsIT,AnonymizationMigrationIT,Migration0026IT,Migration0032IT,Migration0033IT,Migration0034IT' -Dsurefire.failIfNoSpecifiedTests=false -Dfailsafe.failIfNoSpecifiedTests=false verify
```

**Tela:**
- O Jest completo com `--coverage` passou: 140 suítes, 1 665 testes e **94,92% de linhas**.
- Cobertura dos arquivos novos ou alterados:
  - `LineChart.tsx`, `TokenDetailPriceChart.tsx` e `TokenPriceSummary.tsx`: 100% de linhas;
  - `ScannerScreen.tsx`: 98,57%;
  - `AssessmentPanel.tsx`: 97,67%;
  - `useTokenPriceHistory.ts`: 97,36%;
  - `price-chart-view.ts`: 96,66%.
- Testes novos:
  - `price-chart-view.test.ts` (20): os 15 casos da tabela de exemplos, o nome acessível, o fuso, os decimais como texto, o passo dos rótulos e o tempo da geometria dos 48 pontos;
  - `useTokenPriceHistory.test.tsx` (6);
  - `token-price-detail.test.tsx` (10);
  - `token-price-history-routes.test.ts` (4);
  - 3 casos novos em `LineChart.test.tsx`.
- `tsc --noEmit`, `eslint src` e `prettier --check src e2e` do app estão limpos.
- `check:api`: o `schema.d.ts` bate com o `openapi-guest.yaml`.

**Comando final da Unit no Jest** (sem `pnpm` nesta máquina): `npx jest src/components/charts src/features/scanner src/lib/api --coverage=false`, dentro de `apps/web`.

**Carga:** `node --test scripts/load/load-test-charts.test.mjs` passou 12/12: os 8 da U1 e da U2 e 4 novos.

### Testes não executados nesta etapa

- **`smoke.spec.ts` do `u4-discovery` com as conferências novas:** precisa do ambiente do `verify.sh`, que não roda nesta máquina. Ele aparece no `playwright test --list` e passa no lint e nos tipos. A prova é o run do `ci` (jobs `smoke` e `e2e`).
- **`mvnw verify` completo com o JaCoCo (piso de 80% do backend):** fica para o job `backend` do `ci`.
- **Cenário de carga `charts` de verdade:** roda no workflow `load-test`, que é manual.

### Testes existentes ajustados

| Teste | Por quê |
|---|---|
| `Migration0026IT`, `Migration0032IT`, `Migration0033IT`, `Migration0034IT` | As contagens de changesets desfeitos ganham os 2 do `0036`. |
| `AnonymizationMigrationIT` | A lista fechada das contagens a partir de cada migração ganha os 2 do `0036` e uma linha para o próprio `0036`. |
| `MetricsLabelsIT` | A conferência passa a cobrir `charts_price_*`, com o rótulo `window` (enum fechado `1h`, `4h`, `1D` e `none`) na lista fechada. O temporizador HTTP aceita o modelo das duas rotas de token (`assessment` e `price-history`). O fluxo lê a série com uma janela válida e outra inválida. |
| `GuestOpenApiSlice`, `GuestOpenApiContractTest` | Entram o controlador novo e um caso do C4. |
| `ProblemResponseTest` | Entra o `TOKEN_NOT_FOUND`. |
| `U4ArchitectureTest` | Entram as regras das funções puras do preço horário, da passada sem fornecedor e da tabela horária nomeada só no `marketdata`. |
| `ScannerRateLimitFilterTest`, `ScannerRateLimitIT` | Entram a série no grupo `scanner` e o rótulo `window` do `429`. |
| `ChartSeriesSchedulerTest` | Entra o caso da saúde com as duas passadas (NFR7.9). |
| `FakePriceHistory`, `PriceSamples` (dublês de teste) | Ganham `series` e os pontos horários, as observações da lista e uma fonte desabilitada. |
| `apps/web/src/features/scanner/AssessmentPanel.test.tsx` | O teste "nunca um número provisório" passa a olhar só a região da avaliação: o painel agora tem também os botões 1h, 4h e 1D e o topo "Variação em 24 h". O comportamento conferido é o mesmo. |
| `apps/web/src/features/auth/test-support.tsx` | O `fakeApi` ganha `getTokenPriceHistory`, que devolve uma série toda `BEFORE_HISTORY`. |
| `apps/web/src/components/charts/LineChart.test.tsx` | Entram 3 casos das props novas. Os casos da U1 continuam iguais. |
| `apps/web/e2e/u4-discovery/smoke.spec.ts` | Entram as conferências de BR6.2. As linhas do `verify.sh` não mudam. |

## Frases novas para a lista do fundador

- O topo: "Preço" e "Variação em 24 h".
- "Intervalo" e "Carregando o gráfico…".
- O vazio no 1h e no 4h: "Ainda não há histórico. O primeiro ponto aparece até 10 minutos depois da primeira cotação do token."
- O vazio no 1D: "Ainda não há histórico. O primeiro ponto aparece até 1 h 10 min depois da primeira cotação do token."
- As legendas da lacuna: "intervalos de 5 min sem dado no período" (1h e 4h) e "horas sem dado no período" (1D).
- O nome acessível: "Gráfico de preço de {token}, {1 hora | 4 horas | 1 dia}, {em alta | em baixa | estável | sem dados suficientes}", com ", com intervalos sem dado" ou ", com horas sem dado" quando há lacuna.
- O erro: "Não foi possível carregar o gráfico de preço." e "Tentar de novo".
- Os rótulos do eixo contam para trás a partir do último ponto: 4 no 1h (a cada 15 min) e 4 no 4h (a cada 1 h), contra os 5 da prancheta M3.

## Ações do fundador

**1. `.github/workflows/load-test.yml`.** Este trecho substitui os da U1 e da U2 e vale sozinho. Ele traz a opção `charts` inteira e o tempo máximo de 150 minutos:

```yaml
# 261211-canvas-charts U1, U2 and U3 (US4.3; U1 NFR1.1 to NFR1.3, NFR7.5; U2 BR5.2, NFR1.1 to NFR1.5; U3 BR6.3, NFR1.1
# to NFR1.4): charts reuses the pnl seed of 20 people and seeds by SQL 1 000 more synthetic accounts, 24 h of 5-minute
# samples of 100 synthetic tokens for the trend and 5 000 synthetic tokens in the list of the scanner (24 h of samples in
# the two simulated sources, about 2.9 million samples, and 20 000 hourly points older than 7 days). At the end of the
# 60 s warm-up it deletes the recent hourly points, so the price pass of the worker recovers 23 hours, and for 10 minutes
# the people read the series of the P&L PAPER (1D, 7D, 30D), the scanner list every 15 s, the trend of 100 tokens once a
# minute and the price series of one token (1h, 4h, 1D) every 10 s. Gates: p95 at most 1 s per route and per window,
# only 200 answers, every trend answer with its 100 items, api and worker below 900 MB, the P&L pass over the 1 000
# accounts below 5 minutes, and an INVALID MEASURE when no price pass that wrote more than one hour ended in the window.
# The GC, the heap, the duration of the price pass, the slowest hour and purge batch and the size of the hourly table are
# recorded without a gate (docs/perf/u1-pnl-chart-<date>.md).
      scenario:
        description: Load scenario (u1, u4, u3, growth, u7, u7-jobs, u6, u5, legal, reacceptance, data-requests, real, pnl-by-mode or charts)
        type: choice
        options:
          - u1
          - u4
          - u3
          - growth
          - u7
          - u7-jobs
          - u6
          - u5
          - legal
          - reacceptance
          - data-requests
          - real
          - pnl-by-mode
          - charts
        default: u1
# ...
    # charts: the seeds of the U1, the U2 and the U3 (the 2.9 million samples of the price take the longest), 11 minutes
    # of load and up to 65 minutes waiting for a writing pass of the P&L (100 to 140 minutes expected).
    timeout-minutes: ${{ inputs.scenario == 'real' && 75 || inputs.scenario == 'pnl-by-mode' && 90 || inputs.scenario == 'charts' && 150 || 360 }}
```

O cenário usa as mesmas variáveis de hoje (`POSTGRES_CONTAINER`, `WORKER_CONTAINER`, `WORKER_MANAGEMENT`). Não há variável nova.

**2. `scripts/verify.sh`.** Nenhuma linha nova. O spec `u4-discovery`, que já está no `verify.sh`, ganhou as conferências.

## Achados da revisão (iteração 1, READY) e o que foi feito

1. **Rótulo `result` em vez de `outcome`:** o código mantém `result`, como a U2. Os documentos `nfr-design/observability-design.md` (NFR8.6) e `infrastructure-design/monitoring-design.md` ainda dizem `outcome`. As regras de `infra/observability/` e os alarmes do CloudWatch dos estágios de operação usam `charts_price_reads_total{result=...}`; um alarme escrito com `outcome` não casaria com nenhuma série.
2. **Corrida no spec `u4-discovery` depois do clique em 1D:** corrigida. O `expectChartWithoutError` agora usa um único `expect.poll`, que lê juntos o `data-state` e o conteúdo correspondente (o texto "Ainda não há histórico" ou o `aria-label` do `img`). Um estado que sobrou da janela anterior deixa de decidir sozinho qual ramo segue.
3. **Teste de tempo de 180 pontos do `chart-geometry.test.ts` (U2):** corrigido. Ele passa a usar o melhor de 20 medidas, como o caso das sparklines, com o mesmo limite de 16 ms. Era o teste instável do desvio 6.
4. **Token que entra na lista depois de H:** é o comportamento de BR1.4. A passada grava os tokens da lista no instante da passada, o mesmo conjunto vale para todas as horas, inclusive as recuperadas, e um token sem amostra numa hora recebe `UNKNOWN`. Por isso, num token novo, o 1D pode mostrar lacuna (`NO_SAMPLE`) em horas anteriores à primeira cotação, e não `BEFORE_HISTORY`. Nenhuma mudança.
