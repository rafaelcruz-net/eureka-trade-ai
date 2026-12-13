# Desenho de desempenho — U3 `u3-token-price-chart`

Base:
- `nfr-requirements/performance-requirements.md` (NFR1.1 a NFR1.10, NFR2.1, NFR2.2) e `scalability-requirements.md` (NFR5.4 a NFR5.7);
- `functional-design/functional-spec.md` (F1 a F4, exemplos de cálculo) e `rules.md` (BR1.1 a BR1.5, BR3.1 a BR3.7, BR5.4, BR6.3);
- `inception/contract-design/contract-summary.md` (C4, C5, C6);
- `nfr-design-questions.md` (Q1 A, as decisões de desenho e a confirmação do resumo);
- no código: `JdbcPriceHistoryQuery` (transação própria só de leitura com `set local statement_timeout`), `JdbcMarketListingQuery` (pertença à lista do scanner), os índices `observation_sample_lookup_idx` (`chain, mint, field, observed_at`) e `observation_sample_observed_idx` (`observed_at`), `useScannerTrends` (número de leitura e `AbortController`) e `scripts/load/charts.mjs`.

## Gravação de uma hora (NFR1.5, NFR5.4)

- **Uma instrução por hora:** a `HourlyPricePass` grava a hora `H` com um único `INSERT … SELECT`. Nenhuma instrução por token e nenhuma amostra chega à memória do worker; o worker só recebe a contagem de linhas `KNOWN` e `UNKNOWN` inseridas. Como um `INSERT … ON CONFLICT DO NOTHING` não agrega no `RETURNING` e não devolve as linhas ignoradas, a instrução vai num CTE (`with ins as (insert … returning status) select status, count(*) from ins group by status`), que devolve só as duas contagens das linhas inseridas de fato. Uma hora que já estava gravada (todas as linhas em conflito) devolve zero e conta como já gravada, não como falha nem como hora nova nas métricas.
- **Escolha no banco:** `DISTINCT ON (chain, mint)` sobre as amostras `PRICE` e `KNOWN` com `observed_at` em `[H, H + 1 h)`, ordenadas por `observed_at` decrescente e, no empate, pela fonte de menor identificador (BR1.2). As fontes habilitadas no instante da passada entram como parâmetro de lista (`source_id = any(:enabledSources)`), lidas uma vez por passada (BR1.1).
- **Tokens da hora:** o conjunto é a lista do scanner no instante da passada (BR1.4), pelo mesmo predicado de pertença do `JdbcMarketListingQuery` (token com observação de fonte viva dentro da janela de frescor). O predicado sai do `JdbcMarketListingQuery` para uma constante SQL do `marketdata.infra` (por exemplo, `ListingMembership`), usada pelos dois leitores; nunca é copiado. Um teste confere que os dois usam a mesma constante.
- **`KNOWN` ou `UNKNOWN`:** um `LEFT JOIN` da lista com a amostra escolhida grava `KNOWN` com o valor, sem arredondar, ou `UNKNOWN` sem preço quando o token não teve amostra válida na hora (BR1.3).
- **Índice:** a faixa de `observed_at` de uma hora usa `observation_sample_observed_idx` (ou `observation_sample_lookup_idx`, à escolha do planejador). Um teste de integração no Testcontainers roda o `EXPLAIN` da instrução com o volume do ambiente local e falha se aparecer `Seq Scan` em `observation_sample`.
- **Transação curta:** a instrução roda sozinha numa transação nova (`REQUIRES_NEW`, `READ COMMITTED`), com `set local lock_timeout = '1s'` e `ON CONFLICT (chain, mint, hour_start) DO NOTHING` (`reliability-design.md`).

Forma da instrução (ilustrativa; o nome final da tabela sai na geração de código):

```sql
with picked as (
  select distinct on (chain, mint) chain, mint, value
    from observation_sample
   where field = 'PRICE' and status = 'KNOWN'
     and source_id = any(:enabledSources)
     and observed_at >= :hourStart and observed_at < :hourEnd
   order by chain, mint, observed_at desc, source_id asc)
insert into hourly_token_price (hour_start, recorded_at, status, price, chain, mint)
select :hourStart, :now, case when p.value is null then 'UNKNOWN' else 'KNOWN' end,
       p.value, t.chain, t.mint
  from (/* ListingMembership em :now */) t
  left join picked p using (chain, mint)
on conflict (chain, mint, hour_start) do nothing
```

## Leitura da série: uma instrução por pedido (NFR1.6 a NFR1.8)

- **Por que uma só:** o `statement_timeout` do PostgreSQL vale por instrução. Três instruções separadas (existência do token, início do histórico e baldes) poderiam segurar a conexão por até 6 s e quebrar o "no máximo 2 s" de NFR5.7. Por isso a existência do token, a referência do início do histórico e os baldes saem de uma única instrução com subconsultas, na transação só de leitura de hoje do `JdbcPriceHistoryQuery` (`reliability-design.md`).
- **`1h` e `4h`:** com o `agora` único da leitura, o último balde é `piso5(agora) − 5 min` e a série volta 12 ou 48 baldes (BR3.2). A instrução lê só as amostras do token no índice `observation_sample_lookup_idx` (`chain`, `mint`, `field = 'PRICE'` e a faixa dos baldes), escolhe a última amostra válida de cada `bucket_start` com `DISTINCT ON` (empate pela menor fonte) e devolve no máximo 12 ou 48 linhas, a partir de no máximo 24 ou 96 amostras. Uma subconsulta no mesmo índice traz a amostra válida mais antiga do token (`BEFORE_HISTORY`, BR3.3), e outra, pela chave do `token`, diz se o token existe.
- **`1D`:** a mesma instrução traz `L` (`max(hour_start)` da tabela horária, consulta pontual no índice da hora), as 24 horas do token terminadas em `L` pela chave única (`chain, mint, hour_start`) e o primeiro ponto do token pela mesma chave (BR3.4). No máximo 24 linhas. Com a tabela vazia, `L` não existe e a série termina na última hora já gravável, toda `BEFORE_HISTORY` (BR3.4).
- **Montagem fora do SQL:** as linhas vão para funções puras do domínio do `marketdata` (por exemplo, `PriceSeriesAssembler`), que preenchem os 12, 48 ou 24 baldes em passo fixo, aplicam os motivos `NO_SAMPLE`, `NOT_RECORDED` e `BEFORE_HISTORY`, calculam `firstPointAt` e pedem a direção à `TrendDirections` (NFR2.2). Essa é a parte com teste antes do código (NFR12.1).
- **Token sem registro:** a subconsulta de existência devolve falso, e `series` devolve `Optional.empty()`, que o `scanner` converte em `404 TOKEN_NOT_FOUND` (BR4.2).
- **Conferência:** testes de integração no Testcontainers rodam o `EXPLAIN` das instruções das três janelas e falham com `Seq Scan` em `observation_sample` ou na tabela horária.
- **Sem índice novo e sem cache nesta Unit.**

## Exatidão (NFR2.1, NFR2.2)

- O preço vai da amostra ou do ponto horário (`numeric`) à resposta como `BigDecimal` e sai no contrato C4 como texto decimal, sem arredondar. Na tela, só a coordenada do desenho vira número (`chart-geometry.ts`); o texto exibido nunca sai dela.
- A direção usa a `TrendDirections` da U2 sobre o primeiro e o último ponto `KNOWN`, por comparação sem divisão. Os testes de unidade cobrem 0,99% (`FLAT`) e 1,00% (`UP`). Não há segunda cópia da regra.
- A regra ArchUnit de hoje sem `double` e `float` cobre os pacotes novos do `marketdata` e do `scanner`.

## Orçamento de latência da rota de preço (p95 de 1 s em cada janela)

| Parte | `1h` e `4h` | `1D` |
|---|---|---|
| Autenticação, termos, papel e limitador | 30 ms | 30 ms |
| Validação do caminho e da query | 5 ms | 5 ms |
| Instrução única | até 150 ms (até 96 amostras de um token no índice) | até 50 ms (consultas pontuais na chave e no índice da hora) |
| Montagem e serialização (no máximo 48 pontos, alguns KB) | 20 ms | 20 ms |
| Folga para a carga de 20 pessoas, a recuperação no worker e o GC | o restante, até 1 s | o restante, até 1 s |

## Cenário de carga (NFR1.1 a NFR1.4) [Q1]

- **Volume:** antes da medida, o cenário `charts` (`scripts/load/charts.mjs`) semeia por SQL, como já faz, os 5 000 tokens sintéticos (mints Base58 gerados no código do cenário), com 24 h de amostras de 5 min nas duas fontes simuladas (cerca de 2,9 milhões de amostras), a observação atual que põe esses tokens na lista do scanner e algumas horas de pontos com mais de 7 dias (por exemplo, 20 000 linhas), para a limpeza ter mais de um lote. Em seguida, esvazia os pontos horários recentes, para a primeira passada do worker fazer a recuperação de 23 horas.
- **Ao mesmo tempo:** a recuperação roda enquanto as 20 pessoas leem a lista, a tendência, a série do P&L e a série de preço. O perfil da série de preço abre o detalhe de um token da lista, lê o `1h`, troca para o `4h` e para o `1D` e relê a cada 5 min, dentro do limite comum de 60 leituras por minuto por pessoa (NFR5.6).
- **Asserções:** p95 ≤ 1 s em cada rota e, na série de preço, em cada janela (o cenário marca cada pedido com a janela); cada contêiner (API e worker) abaixo de 900 MB com a passada rodando.
- **Relatório, sem portão:** as pausas do GC e o heap usado (`project.md`); a duração da passada lida em `charts_pass_duration_seconds{pass="price"}`; quantas horas cada passada gravou até o orçamento e quantas ficaram para a seguinte (do evento `charts_price_pass_catchup` e do `charts_price_pass_deferred`, `observability-design.md`); a hora mais lenta e o lote de limpeza mais lento, contra o gatilho de 20 s de NFR7.4; e o `pg_total_relation_size` da tabela horária (NFR5.2, `scalability-design.md`).
- **Nota obrigatória no relatório:** a lista e a tendência passam a rodar com 5 000 tokens na lista, um volume maior que o do relatório da U2; os números delas não se comparam diretamente com os da U2.
- O teste `node:test` do cenário confere a semeadura (contagens), a marcação por janela e as asserções. O fundador cola o texto atualizado no `load-test.yml` (BR6.3, `team.md`).

## Ordem de correção, se uma medida reprovar

1. **p95 da série de preço acima de 1 s:** conferir o `EXPLAIN` das três janelas no volume do cenário; depois, um índice parcial das amostras `PRICE` e `KNOWN` por migração aditiva; só então um cache escrito à mão, sem pacote novo, como na ordem da U2.
2. **Hora acima de 20 s:** o mesmo índice parcial, que também serve à instrução da hora, com uma nova medida do cenário.

Cada passo só entra com uma nova medida registrada no relatório.

## Navegador (NFR1.9, NFR1.10)

- **Ritmo:** o hook `useTokenPriceHistory` segue o `useScannerTrends`: lê na montagem, na troca de janela, no "Tentar de novo" e com um único temporizador de 5 min; nunca a cada 15 s. O topo (`TokenPriceSummary`) usa a linha já carregada, sem leitura, e a avaliação não espera o gráfico.
- **Descarte e cancelamento:** cada pedido leva um número de sequência e um `AbortController`, passado ao cliente gerado como `signal`. A troca de janela, o "Tentar de novo" e o fechamento do painel cancelam o pedido em curso e o relógio de 5 min; uma resposta com número antigo é descartada (BR5.4).
- **Desenho:** a geometria vem da função pura do `chart-geometry.ts` da U1, O(n). Um teste Jest confere que os 48 pontos do `4h` são calculados em menos de 16 ms.

## Assumptions & Open Questions

- [assumption] O cenário roda no ambiente local com duas fontes simuladas, o dobro do volume por hora da mainnet; as medidas de NFR1.1 e NFR1.4 ficam no caso mais pesado, como os requisitos assumem.
- [assumption] A duração de "uma hora com 5 000 tokens" é a da hora mais lenta da recuperação semeada, não uma média, para o gatilho de 20 s ser conferido contra o pior caso medido.
- [assumption] Os 150 ms e os 50 ms do orçamento de latência da instrução única são hipótese até a medida do cenário `charts`; se o p95 reprovar, vale a ordem de correção já descrita (índice parcial, depois cache de 5 min).
