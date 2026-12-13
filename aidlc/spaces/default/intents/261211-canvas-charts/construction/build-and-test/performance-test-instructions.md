# Instruções dos testes de desempenho — Gráficos do canvas

Base: os `performance-requirements.md`, `scalability-requirements.md` e `reliability-requirements.md` das três Units; os `nfr-design/performance-design.md` e `scalability-design.md`; `u3-token-price-chart/infrastructure-design/cicd-pipeline.md` (Carga); os `code-summary.md` (Ações do fundador); `team.md` (Testing Posture: "Desempenho" e "Portão de carga das rotas novas"; Deployment) e `project.md` (Testing Posture: GC e heap no relatório).

Há requisitos numéricos de desempenho nas três Units, então este arquivo existe mesmo na estratégia `Standard`.

## 1. Três tipos de medida

1. **Testes de plano e de tempo na CI (dono: build-and-test):** rodam dentro do `mvnw verify` e do Jest. Os ITs conferem o plano (`EXPLAIN` sem `Seq Scan`) e o número de consultas; os testes Jest conferem o tempo das funções puras de geometria (melhor de 20 medidas, abaixo de 16 ms).
2. **Teste do código do cenário (dono: build-and-test):** `node --test scripts/load/load-test-charts.test.mjs` confere a semeadura, a marcação por janela, as asserções e a reprovação da "medida inválida". Não roda na CI.
3. **Cenário `charts` do workflow manual `load-test` (dono: performance-validation):** sobe o ambiente com os perfis `test,loadtest`, roda `scripts/load/load-test.mjs` com o cenário `charts` e publica o relatório. É o portão da publicação: as rotas de série, a lista do scanner com as colunas novas e a passada do preço são leituras pesadas do servidor, então uma implantação com elas só sai com um run verde desse cenário no mesmo SHA (`team.md`, Desempenho e Deployment).

## 2. Metas medidas na CI

| Target ID | Caminho | Meta | Teste |
|---|---|---|---|
| U1-NFR1.4 | leitura da série do P&L | faixa na chave (conta, hora), até 744 retratos, sem varrer o ledger | `JdbcPnlSnapshotStoreIT`, `PnlHistoryControllerIT` |
| U1-NFR1.5 | releitura em `hh:20` | atraso aleatório de 0 a 60 s | `pnl-chart-view.test.ts` (relógio e aleatório falsos) |
| U1-NFR1.6 | caminho de 180 pontos | menos de 16 ms | `chart-geometry.test.ts` (melhor de 20 desde o `b08d6de`) |
| U2-NFR1.6 | tendência de 100 tokens | uma consulta, `observation_sample_lookup_idx`, até 2 400 linhas, sem `Seq Scan` | `JdbcPriceHistoryQueryIT` |
| U2-NFR1.8 | variação de 24 h da página | uma consulta, índice de hoje (`lookup` ou `observed`), sem `Seq Scan`; número fixo de consultas | `JdbcPriceHistoryQueryIT`, `ScannerServiceTest` |
| U2-NFR1.10 | 100 sparklines (2 400 pontos) | menos de 16 ms no total | `chart-geometry.test.ts` (melhor de 20) |
| U3-NFR1.5 | gravação de uma hora | uma instrução `INSERT … SELECT`, sem `Seq Scan` em `observation_sample` | `HourlyPricePassIT` (com volume semeado e `ANALYZE`) |
| U3-NFR1.6 | leitura do `1h` e do `4h` | uma consulta, até 12 ou 48 pontos, no índice `lookup` | `JdbcPriceHistoryQuerySeriesIT` |
| U3-NFR1.7 | leitura do `1D` | `L`, 24 horas e primeiro ponto pela chave única, sem `Seq Scan` | `JdbcPriceHistoryQuerySeriesIT` |
| U3-NFR1.10 | geometria dos 48 pontos do `4h` | menos de 16 ms | `price-chart-view.test.ts` |
| U3-NFR7.4 | orçamento de 4 min da passada | não começa hora nem lote depois do orçamento | `HourlyPricePassTest`, `HourlyPriceRulesTest` (relógio injetável) |

Como rodar só esses testes:

```bash
./apps/api/mvnw -f apps/api/pom.xml -Djacoco.skip=true -Dtest='HourlyPricePassTest,HourlyPriceRulesTest,ScannerServiceTest' \
  -Dit.test='JdbcPnlSnapshotStoreIT,PnlHistoryControllerIT,JdbcPriceHistoryQueryIT,HourlyPricePassIT,JdbcPriceHistoryQuerySeriesIT' \
  -Dsurefire.failIfNoSpecifiedTests=false -Dfailsafe.failIfNoSpecifiedTests=false verify
pnpm --dir apps/web exec jest src/components/charts/chart-geometry.test.ts src/features/dashboard/pnl-chart-view.test.ts src/features/scanner/price-chart-view.test.ts --coverage=false
node --test scripts/load/load-test-charts.test.mjs
```

## 3. Cenário `charts` (dono: performance-validation)

**Pré-requisito do fundador:** o `load-test.yml` de hoje ainda não tem a opção `charts` (o `timeout-minutes` só conhece `real` e `pnl-by-mode`). O trecho pronto está em `u3-token-price-chart/code-generation/code-summary.md`, "Ações do fundador", item 1. Ele substitui os trechos da U1 e da U2, acrescenta `charts` à lista de cenários e dá 150 minutos ao job (`inputs.scenario == 'charts' && 150`). Só o fundador altera `.github/workflows/`.

**O que o cenário faz:**
- semeia por SQL a base `pnl` de 20 pessoas, mais 1 000 contas sintéticas, 24 h de amostras de 5 min de 100 tokens para a tendência e 5 000 tokens na lista do scanner (cerca de 2,9 milhões de amostras nas duas fontes simuladas) e 20 000 pontos horários com mais de 7 dias;
- no fim dos 60 s de aquecimento, apaga os pontos horários recentes, para a passada do preço recuperar 23 horas dentro da janela;
- por 10 minutos, as 20 pessoas leem a série do P&L (1D, 7D e 30D), a lista do scanner a cada 15 s, a tendência de 100 tokens uma vez por minuto e a série de preço de um token (1h, 4h e 1D) a cada 10 s, dentro do limite comum de 60 leituras por minuto por pessoa.

**Portões (asserções do cenário):**

| Target ID | Meta |
|---|---|
| U1-NFR1.1, U2-NFR1.1, U2-NFR1.2, U3-NFR1.1 | p95 ≤ 1 s em cada rota e, na série de preço, em cada janela |
| U2-NFR1.5 | toda resposta da tendência com os 100 itens (URL de cerca de 5 KB) |
| U1-NFR1.2, U2-NFR1.3, U3-NFR1.2 | API e worker abaixo de 900 MB, com a passada do preço rodando |
| U1-NFR7.5 | a passada do P&L sobre as 1 000 contas abaixo de 5 minutos |
| TGT-LOAD-GATE | só respostas 200; nenhuma "medida inválida" (pelo menos uma passada do preço que gravou mais de uma hora, 2 × 5 000 pontos, terminou na janela) |

**Relatório, sem portão** (`docs/perf/u1-pnl-chart-<data>.md`):
- pausas do GC e heap usado (U1-NFR1.3, U2-NFR1.4, U3-NFR1.3; `project.md`);
- duração da passada do preço, horas gravadas até o orçamento e horas adiadas (U3-NFR1.4);
- a hora e o lote de limpeza mais lentos, contra o gatilho de 20 s (U3-NFR7.4, parte medida: `TGT-U3-HOUR-20S`);
- `pg_total_relation_size` da tabela horária com 5 000 tokens (U3-NFR5.2) e a projeção dos retratos com 1 000 contas, abaixo de 100 MB (U1-NFR5.3);
- espera de conexão no pool da API (U2-NFR5.5, U3-NFR5.7);
- o perfil de 20 pessoas usado (U2-NFR5.4, U3-NFR5.6).

**Como rodar** (depois do trecho do fundador):

```bash
gh workflow run load-test --ref main -f scenario=charts
```

O run esperado é de 100 a 140 minutos. Se sair "medida inválida" duas vezes seguidas, o fundador reduz a recuperação semeada (por exemplo, de 23 para 12 horas) e roda de novo, sem alongar a janela; o relatório registra a recuperação usada (`cicd-pipeline.md` da U3).

**Ordem de correção registrada, se o p95 da tendência reprovar (U2-NFR1.7):** primeiro um índice parcial das amostras `PRICE` e `KNOWN`, por migração aditiva; depois, se ainda reprovar, um cache em memória de 5 min escrito à mão, sem pacote novo. Cada passo só entra com uma nova medida do cenário.

## Assumptions & Open Questions

None.
