# Componentes lógicos — U3 `u3-token-price-chart`

Base:
- `inception/domain-design/components.md` (`MarketPriceHistory` com `HourlyTokenPrice`, `MarketObservations`, `ScannerApi`, `ChartSeriesScheduler`, `ChartKit`);
- `inception/contract-design/contract-summary.md` (C4, C5, C6, C7);
- `functional-design/frontend-components.md` e `entities.md`;
- `nfr-design-questions.md` (componentes da Unit) e os demais arquivos de `nfr-design/` desta Unit.

| Componente lógico | Processo | Domínio de falha | Raio de impacto se falhar | Isolamento |
|---|---|---|---|---|
| `ScannerRateLimitFilter` (`scanner.web`, alterado: padrão da série no grupo `scanner`) | API | por requisição | o pedido recebe `429` | só conta pedido autenticado; grupo comum à lista, à tendência e à série |
| Constante de entrada do token (`scanner.web`, nova, tirada do `ScannerTrendsController`) | API | — | — | uma só lista de chains conhecidas e um só padrão de mint para a tendência e a série |
| `TokenPriceHistoryController` (`scanner.web`, novo) | API | por requisição | só o gráfico do detalhe mostra erro | validação antes do banco; `400` sem eco; `404 TOKEN_NOT_FOUND`; `503` na falha técnica |
| `PriceHistoryQuery.series` (`marketdata.api`, método aditivo, C6) | API | — | — | interface pública; vazio para token sem registro; `PriceHistoryUnavailableException` para a falha do banco |
| `series` no `JdbcPriceHistoryQuery` (`marketdata.infra`, alterado) | API | uma transação só de leitura | um pedido da série cai em `503` | instrução única com `statement_timeout` de 2 s; `REQUIRES_NEW` só de leitura |
| Funções puras do `MarketPriceHistory` (domínio do `marketdata`, novas: faixa de recuperação, orçamento, montagem da série por janela) | API e worker | cálculo em memória | a leitura ou a passada que as chamou | sem `now()`, sem infraestrutura, sem `double` nem `float`; a direção pela `TrendDirections` da U2 |
| Constante de pertença à lista (`marketdata.infra`, nova, tirada do `JdbcMarketListingQuery`) | API e worker | — | — | um só predicado para a lista do scanner e para os tokens de cada hora |
| `HourlyPricePass` e a gravação da hora (`marketdata.infra`, novos) | worker | uma hora por transação; um lote da limpeza por transação | o `1D` para na última hora gravada; o `1h` e o `4h` continuam | ShedLock `charts_price_pass`; `@Order(2)`; orçamento de 4 min; nunca lança ao agendador; sem adaptador de fonte |
| Medidor da idade da hora mais recente (`marketdata.infra`, novo, só no worker) | worker | leitura da métrica | só o alarme do `1D` atrasado fica sem valor | registrado depois do primeiro `L`; atualizado em toda passada |
| `ChartSeriesScheduler` e `ChartSeriesHealthIndicator` (`shared.scheduling`, sem mudança de código) | worker | por passada | a passada do P&L não é afetada por uma falha do preço | `try` próprio por passada; saúde informativa fora de liveness e readiness |
| Tabela horária (changeset aditivo novo) | PostgreSQL (RDS de hoje) | o banco | o `1D` e a passada caem junto com o resto da API | chave única `(chain, mint, hour_start)`, índice por `hour_start`, checagem de status e preço, sem dado pessoal |
| Tabela `observation_sample` (existe) | PostgreSQL | o banco | a lista, a tendência e as três janelas | só leitura; índices de hoje; sem changeset nesta tabela |
| `TokenPriceSummary` (`apps/web`, `features/scanner`, novo) | navegador | nenhum (sem leitura) | — | usa a linha já carregada; selo neutro sem a linha |
| `TokenDetailPriceChart`, `useTokenPriceHistory` e `price-chart-view` (`apps/web`, `features/scanner`, novos) | navegador | o gráfico do detalhe | só o gráfico; o topo e a avaliação continuam | estado próprio; número de sequência e `AbortController`; montado com chave por `chain:mint` |
| `LineChart` (props aditivas `tickStep`, `narrowTicks`, `size`) e `PeriodToggle` (sem mudança) (`ChartKit`, C7) | navegador | o gráfico que os usa | o cartão do P&L não muda sem as props novas | geometria pura; sem `style`; sem texto próprio |
| `AssessmentPanel` (`apps/web`, alterado de forma aditiva: prop `row`) | navegador | o painel | — | o gráfico fora da região `aria-live` da avaliação |
| Cenário de carga `charts` (`scripts/load/`, ampliado) | CI manual (`load-test`) | o run | nenhum ambiente | semeadura de 5 000 tokens e recuperação de 23 horas no mesmo run das leituras; `node:test` próprio; texto do `load-test.yml` colado pelo fundador |

## Recursos compartilhados

- **Pool de conexões da API (20):** não muda; um pedido da série segura uma conexão por no máximo 2 s.
- **Worker (pools de 32 e 40):** não mudam; a passada usa a thread do agendador e uma conexão por vez.
- **Limitador do scanner:** um balde por pessoa para a lista, a tendência e a série (60 por minuto), por instância.
- **Banco:** a mesma instância e a mesma tabela de amostras que a coleta de 5 min grava. A recuperação de 23 horas disputa o banco com as leituras da API, e o cenário de carga mede esse caso [Q1].
- **ShedLock:** a tabela de travas de hoje, com a entrada nova `charts_price_pass`.

## Acessibilidade e tela estreita nos componentes de tela (NFR9.1 a NFR9.4, NFR10.1)

- **Nome acessível (NFR9.1):** o `LineChart` do detalhe tem `role="img"` e o `label` montado pela `price-chart-view` com o símbolo do token, a janela e a direção da resposta ("em alta", "em baixa", "estável" ou "sem dados suficientes"), com o acréscimo de lacuna no estado `gap`; nada dentro do SVG é focável. Testes Jest das quatro direções e do acréscimo.
- **Grupo "Intervalo" (NFR9.2):** o `PeriodToggle` com `groupLabel="Intervalo"`, botões nativos com `aria-pressed`, área de toque de 44×44 px e o anel `--ring`; o grupo entra na ordem do Tab depois do "Fechar", e o Esc do `AssessmentPanel` fecha o painel mesmo com o foco num botão de intervalo. Testes Jest e o spec `u4-discovery` ampliado.
- **Contraste (NFR9.3):** só classes do tema; os testes de contraste dos dois temas conferem o texto do topo, da legenda e dos estados (4,5:1) e a linha `--primary`, a lacuna `--unknown` e o anel de foco contra o fundo do painel (3:1).
- **Cor nunca sozinha (NFR9.4):** o `unknown` do topo e da legenda vai no selo neutro com texto; a lacuna tem legenda escrita; "histórico desde HH:mm" é texto fora do SVG; o erro do gráfico usa `role="alert"`; o gráfico fica fora da região `aria-live` da avaliação, para a releitura de 5 min não ser anunciada.
- **360 px (NFR10.1):** com `size="detail"`, o gráfico ocupa a largura do painel com `h-36` e 3 rótulos no eixo (`narrowTicks`); a página não rola para o lado. Conferem o spec de largura de 360 px de hoje e o run do `captures` da parte.

## Fronteiras verificadas

- **`scanner`:** lê o `marketdata` só por `PriceHistoryQuery` e pelas interfaces de hoje, nunca por `marketdata.infra` nem pelas tabelas (ArchUnit de hoje, com o método novo na interface pública).
- **`marketdata`:** a passada e o domínio sem adaptador de fonte nem cliente HTTP (regra ArchUnit nova); o domínio sem infraestrutura, sem classes web, sem `now()`, sem `double` nem `float`.
- **`shared.scheduling`:** continua sem importar nenhum módulo de negócio (regra da U1); a passada nova entra só pela interface `SeriesPass`.
- **`apps/web`:** os componentes novos ficam em `features/scanner`; o `ChartKit` continua em `src/components/charts`, fora de `src/components/ui`; nenhum texto dentro dos componentes; nenhuma dependência nova na lista fechada do `real-lint.test.ts`.

## Assumptions & Open Questions

None.
