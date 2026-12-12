# Units de trabalho — Gráficos do canvas

Base:
- `inception/domain-design/components.md` e `decisions.md`;
- `inception/requirements-analysis/requirements.md`;
- `inception/user-stories/stories.md`;
- `units-generation-questions.md` (Q1 A, Q2 B), com o plano aprovado.

## Units

| Unit ID | Directory | Nome | Tipo | Complexidade | Implantação |
|---|---|---|---|---|---|
| U1 | `u1-pnl-chart` | Gráfico do P&L PAPER (fatia de ponta a ponta) | service | L | dentro do monólito de hoje (API e worker na mesma imagem) e do `apps/web` |
| U2 | `u2-scanner-trend` | Variação de 24 h e tendência no scanner | service | M | dentro do monólito de hoje e do `apps/web` |
| U3 | `u3-token-price-chart` | Gráfico de preço no detalhe do token | service | M | dentro do monólito de hoje e do `apps/web` |

O tipo `service` vale porque cada Unit muda a API ou o worker, que são executáveis implantados, e também o `apps/web`. Nenhuma Unit é implantada sozinha: as três seguem o fluxo de hoje, e este intent não publica nada (practices Q4).

## U1 — `u1-pnl-chart`

- **Descrição:** a fatia fina de ponta a ponta. O caminho é navegador, cartão do gráfico no painel, rota da série, tabela de retratos gravada pela passada no worker e banco, com o adaptador de mercado simulado (practices Q2).
- **Componentes:**
  - `PaperPnlHistory` (novo);
  - a entrada do `PnlTotals` para a tarefa de fundo;
  - a consulta das contas com bot PAPER no `Bots`;
  - `ChartSeriesScheduler` (novo, com a passada do P&L);
  - a conformidade do `PrivacyRetention`;
  - `ChartKit`, com `LineChart` e `PeriodToggle`;
  - `DashboardPnlChart`;
  - `ChartsLoadScenario` (rota da série e passada do job).
- **Responsabilidades e entregas:**
  - a migração da tabela de retratos, com a chave única por conta e hora;
  - a passada, com as tentativas até `hh:15` e a limpeza de 31 dias;
  - a rota da série no contrato OpenAPI do convidado e no registro de rotas;
  - o cartão do gráfico com todos os estados de M1;
  - o pool do worker de 31 para 32 (`MIN_WORKER_SCHEDULER_POOL`) e o de conexões de 39 para 40 (`MIN_WORKER_POOL`);
  - as métricas da passada;
  - o spec novo de ponta a ponta (prefixo `zz-`), que o fundador acrescenta ao `verify.sh`;
  - o cenário de carga inicial, com o texto do `load-test.yml` pronto.
- **Limites:** nada do REAL e nada no `apps/admin`. A política de privacidade não muda (ADR-004).
- **Notas e restrições:**
  - o teste vem antes do código no retrato, no ponto `unknown`, no agrupamento de 4 h, no fechamento da hora em `hh:20` (ADR-007) e na limpeza;
  - os tipos novos entram nas listas fechadas do `NeverSumModesArchitectureTest`;
  - a consulta do `bots` fica restrita por ArchUnit;
  - o perfil de teste encurta o intervalo da passada para o spec não esperar 1 hora.

## U2 — `u2-scanner-trend`

- **Descrição:** a variação de 24 h e a tendência na tabela do scanner.
- **Componentes:**
  - `MarketPriceHistory` (novo, criado aqui com as derivações das amostras de 5 min e a regra de direção de 1%);
  - `ScannerApi` (a variação na lista e a leitura da tendência);
  - a `Sparkline` do `ChartKit`;
  - `ScannerChartColumns`;
  - o cenário de carga ampliado.
- **Responsabilidades e entregas:**
  - a interface pública do `marketdata` com a variação, a tendência e a direção;
  - o campo novo na lista do scanner;
  - a rota da leitura da tendência, com até 100 tokens, no OpenAPI e no registro de rotas;
  - as colunas "24h" e "Tendência", com o carregamento e a falha;
  - os testes Jest e os specs que contam colunas ou leem a ordem do Tab, ajustados e listados no resumo da Unit;
  - o cenário de carga com a lista e a tendência.
- **Limites:** nenhuma tabela nova e nenhuma passada nova no agendador. As linhas do `verify.sh` não mudam.
- **Notas e restrições:** o teste vem antes do código na variação de 24 h, na tendência e na direção.

## U3 — `u3-token-price-chart`

- **Descrição:** o gráfico de preço no painel de detalhe do token.
- **Componentes:**
  - `MarketPriceHistory`, estendido com a tabela horária, a passada e a série de preço;
  - a segunda passada do `ChartSeriesScheduler`;
  - `ScannerApi` (a rota da série de preço);
  - `TokenDetailPriceChart`;
  - o cenário de carga ampliado.
- **Responsabilidades e entregas:**
  - a migração da tabela horária, com a chave única por token e hora;
  - a passada do preço horário e a limpeza de 7 dias, dentro do mesmo agendador, sem thread nova;
  - a rota da série com 404, 200 com lacunas e 400;
  - o gráfico do detalhe com os estados de M3;
  - as métricas da passada;
  - o cenário de carga com a rota de preço.
- **Limites:** sem chamada nova à CoinGecko.
- **Notas e restrições:** o teste vem antes do código no ponto horário, na série e na limpeza.

## Assumptions & Open Questions

- [assumption] As complexidades são relativas entre as três Units. O esforço e a ordem ficam para o planejamento de entrega.
