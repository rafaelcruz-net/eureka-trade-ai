# Requisitos de desempenho — U1 `u1-discovery-paper`

Conversa: português (Brasil). Data: 2026-12-02. Revisado depois da revisão 1 (R-01, R-03, R-04).

A U1 muda a leitura do mercado no ciclo dos bots em descoberta ou com regras (filtros próprios, ou tokens com regras de complemento), no PAPER e também no REAL para os bots REAL que já têm regras (BR4.4): em vez de ler os 100 tokens mais líquidos com `Filters.none()` e filtrar em memória (`CycleMarketReader.listed`), o ciclo pede ao `marketdata.api` uma seleção já filtrada no banco, sobre todo o universo do scanner, com no máximo 10 candidatos (BR2.9). As metas herdam o NFR4 do intent ("não aumenta em mais de 20% o tempo do ciclo") e seguem as respostas Q1 e Q2 [Q1, Q2].

## Metas de tempo

| ID | Caminho | Meta | Condição | Como é medido | Portão |
|---|---|---|---|---|---|
| NFR4.1 | Ciclo completo de um bot PAPER em descoberta (leitura do filtro vigente e da seleção, leituras por token, decisão, barreira, execução PAPER e registro do ciclo) | (a) p95 do ciclo dos bots em descoberta ≤ 1,2 × o p95 dos bots `CUSTOM_RULES` **do mesmo run**; (b) p95 do ciclo dos bots `CUSTOM_RULES` ≤ 1,2 × o p95 do ciclo do último relatório aprovado do `u5` (`docs/perf/u5-bots-decision-2026-11-07.md` ou o mais novo aprovado), que mede o ciclo de antes da mudança | cenário `u5` com 20 usuários; a cada pessoa, os 3 bots de hoje (só regras, que viram `CUSTOM_RULES` pela BR4.4) e mais 1 bot em descoberta; mesmo intervalo de ciclo; **pelo menos 500 ciclos medidos por grupo**; a semente de mercado do cenário faz **pelo menos 20 tokens** passarem no filtro padrão v1 | relatório do cenário `u5` (`scripts/load/load-test.mjs`) estendido com os p95 por tipo de seleção, a quantidade de ciclos por grupo e, para os bots em descoberta, a fração de ciclos com pelo menos 1 token selecionado | **Sim, no workflow manual `load-test`** (cenário `u5`): o run falha se (a) ou (b) passar de 1,2 ×, se um grupo tiver menos de 500 ciclos, ou se menos de 80% dos ciclos dos bots em descoberta tiverem pelo menos 1 token (o run precisa provar que a descoberta selecionou e decidiu). Não roda na CI de cada mudança [Q1]. |
| NFR4.2 | Limite absoluto do ciclo no `u5` | o mesmo de hoje: `U5_LIMITS.cycleS` = 2 s em `scripts/load/load-test.mjs` (o `CycleStopwatch` só define os buckets) | o mesmo run | o mesmo relatório | O limite atual do `u5` não muda e vale para os dois grupos. |
| NFR4.3 | Consulta da seleção no banco (caminho novo de NFR4.7, top 10) | **p95 ≤ 100 ms** | semente de NFR4.4 | `DiscoveryListingMeasurementIT` (Failsafe, Testcontainers, PostgreSQL com as migrações da aplicação): 50 consultas de aquecimento descartadas e 1.000 medidas, p95 pelo posto mais próximo (a 950ª menor) | **Não.** Registrado no log da CI e, no Build and Test, em `docs/perf/u1-discovery-paper-<data>.md` com o SHA e a máquina. O teste falha só quando a consulta devolve tokens errados, nunca pelo tempo (teste instável é defeito, `team.md`) [Q2]. |
| NFR4.4 | Universo da medida | 10.000 tokens listados; 20% deles com pelo menos um dos cinco campos `unknown` ou marcado velho, ou sem avaliação de risco; 1% passando no filtro padrão v1 | semente sintética, sem mint real | o mesmo IT; mints gerados no código de teste | — |
| NFR4.5 | Leitura do filtro padrão vigente (`DefaultFilterQuery.current()`) | uma leitura por ciclo de bot `DISCOVERY`, por chave primária da versão mais alta; nenhuma leitura em bot `TOKENS` ou `CUSTOM_RULES` | qualquer | teste de unidade com contador de chamadas | Sim, CI (teste de unidade). |
| NFR4.6 | Bots `TOKENS` sem regras de complemento | 0 chamadas à seleção do scanner, como hoje (`listed` devolve vazio sem regras) | qualquer | teste de unidade com contador | Sim, CI. |
| NFR4.13 | Ciclo REAL de bot com regras (o caminho novo também vale para bots REAL `CUSTOM_RULES` ou `TOKENS` com regras, R-04) | o cenário `real` de carga continua verde com os limites que ele já tem | cenário `real` existente | workflow manual `load-test`, cenário `real` | **Sim, na implantação**: como a mudança toca o ciclo REAL, a implantação na mainnet exige, além do `u5`, um run verde do cenário `real` do mesmo SHA (`team.md`, Desempenho e Deployment; CO-4). |

## Recursos

| ID | Requisito | Critério de aceite mensurável |
|---|---|---|
| NFR4.7 | O ciclo usa um caminho de seleção **sem os contadores agregados** da tela do Scanner (`total`, `excludedByUnknown`, `pendingNewTokens`): um método novo do `marketdata.api` (`MarketListingQuery.select(SelectionRequest)`), declarado como mudança de contrato junto com a extensão do `Filters` (D-01). A consulta devolve no máximo 11 linhas (10 mais 1). | No IT de NFR4.3, o `EXPLAIN (ANALYZE, BUFFERS)` da semente é gravado no relatório; critérios: linhas devolvidas ≤ 11; nenhum nó de agregação sobre a foto inteira (`Aggregate` ou `WindowAgg` com mais de 11 linhas de entrada); linhas examinadas no plano ≤ 3.000 na semente de 10.000 (com 1% passando, a consulta precisa examinar perto de 1.000). O uso do índice de liquidez é registrado como observação, sem portão. |
| NFR4.8 | A leitura do filtro e da seleção fica fora de trava: nenhum `SELECT ... FOR UPDATE` nas tabelas do scanner ou do filtro, e ela roda antes da transação de escrita do ciclo (NFR5.7). | Teste de integração que confere a consulta; a seleção não segura a trava do bot. |

## Sources

- `nfr-requirements-questions.md`: Q1 e Q2 e o resumo confirmado [Q1, Q2].
- `reviews/review-01.md`: R-01, R-03, R-04.
- `inception/requirements-analysis/requirements.md`: NFR4.
- `construction/u1-discovery-paper/functional-design/rules.md`: BR2.2, BR2.3, BR2.9, BR3.2, BR4.4; `functional-spec.md`: F2.
- Código lido: `bots/worker/CycleMarketReader.java` (`LISTING_PAGE = 100`, `Filters.none()`), `bots/worker/CycleRunner.java` (mesma listagem para REAL e PAPER), `bots/loadtest/CycleStopwatch.java`, `marketdata/api/MarketListingQuery.java`, `scripts/load/load-test.mjs` (`U5_LIMITS.cycleS`, bots do `u5` só com regras), `docs/perf/u5-bots-decision-2026-11-07.md`.
- `aidlc/spaces/default/memory/team.md`: Testing Posture (Desempenho, Testes instáveis, Determinismo) e Deployment (`load-test` do mesmo SHA).

## Assumptions & Open Questions

1. [assumption] O universo de 10.000 tokens da semente (NFR4.4) e o teto de 3.000 linhas examinadas (NFR4.7) são escolhas deste estágio; o NFR Design pode aumentar a semente, nunca diminuí-la, e só o fundador sobe o teto.
2. [assumption] Como o NFR4 do intent compara com o ciclo de antes da mudança, NFR4.1 usa duas comparações: dentro do mesmo run (descoberta contra `CUSTOM_RULES`, mesmo trabalho de decisão porque os dois selecionam e decidem) e contra o último relatório aprovado do `u5` (pega regressão que afete os dois grupos).
