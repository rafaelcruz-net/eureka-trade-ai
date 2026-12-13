# Desenho de desempenho — U2 `u2-scanner-trend`

Base:
- `nfr-requirements/performance-requirements.md` (NFR1.1 a NFR1.10, NFR2.1, NFR2.2) e `scalability-requirements.md` (NFR5.2, NFR5.3, NFR5.5);
- `functional-design/functional-spec.md` (F1, F2, F3) e `rules.md` (BR1.1 a BR1.5, BR2.1 a BR2.3, BR4.2, BR5.2);
- `inception/contract-design/contract-summary.md` (C2, C3, C6 e a pendência de C3 sobre a URL de 100 tokens);
- `nfr-design-questions.md` (as decisões e a confirmação do resumo);
- no código: `ScannerService`, `JdbcMarketListingQuery` (leitura da lista numa transação só de leitura, sem tempo máximo), `JdbcMarketDataQuery` (janela do preço anterior no mesmo índice) e o índice `observation_sample_lookup_idx` (`chain, mint, field, observed_at`).

## Leitura da tendência (NFR1.2, NFR1.6)

- **Uma consulta por pedido:** o `marketdata` lê os até 100 tokens de uma vez, com `(chain, mint)` em lista, sem uma consulta por token.
- **Escolha de cada hora no banco:** `DISTINCT ON` por token e hora UTC (`date_trunc('hour', observed_at)`), ordenado por `observed_at` decrescente e, no empate, pela fonte de menor identificador (BR2.1). Entram só amostras `PRICE` e `KNOWN` de fontes habilitadas agora (BR1.1), com `observed_at` do início da hora corrente menos 23 até `agora`. O banco devolve no máximo 2 400 linhas (100 × 24).
- **Índice:** a consulta usa o índice de hoje `observation_sample_lookup_idx`, porque filtra por `chain`, `mint`, `field` e faixa de `observed_at`. Um teste de integração no Testcontainers roda o `EXPLAIN` e falha se aparecer `Seq Scan` em `observation_sample`, como o NFR1.4 da U1.
- **Montagem:** as linhas chegam ordenadas por token e hora; o `MarketPriceHistory` agrupa por token numa passada linear, calcula a direção pela função única (NFR2.2) e devolve os itens na ordem da primeira ocorrência pedida. Token sem linha sai com `points` vazio e `INSUFFICIENT` (BR3.2).
- **Sem índice novo e sem cache nesta Unit** [Q1 de NFR Requirements].

Forma da consulta (ilustrativa):

```sql
select distinct on (chain, mint, date_trunc('hour', observed_at))
       chain, mint, observed_at, value
  from observation_sample
 where (chain, mint) in (/* até 100 pares */)
   and field = 'PRICE' and status = 'KNOWN'
   and source_id = any(:enabledSources)
   and observed_at >= :firstHourStart and observed_at <= :now
 order by chain, mint, date_trunc('hour', observed_at),
          observed_at desc, source_id asc
```

## Variação de 24 h na lista (NFR1.1, NFR1.8)

- **Onde é lida:** o `ScannerService` chama `PriceHistoryQuery.change24h` uma vez por página, logo depois da lista, com o mesmo `agora` e, por token, o preço resolvido da linha (valor, fonte e o `stale` que o `FieldResolver` já calculou). O `marketdata` não recalcula o preço atual (BR1.2).
- **Sem consulta para quem já é `unknown`:** os tokens sem preço resolvido ou com preço velho já saem `UNKNOWN(NO_CURRENT_PRICE)` antes do banco; se nenhum token da página tiver preço atual, a consulta nem roda.
- **Uma consulta por página:** a referência é a amostra válida mais antiga da mesma fonte entre `agora − 24 h` e `agora − 23 h 50 min`, as duas pontas incluídas (BR1.3), com `mint = any(...)` e `DISTINCT ON (chain, mint)` ordenado por `observed_at` crescente. Ela lê de 1 a 4 amostras por token no mesmo índice, no máximo 400 linhas por página (NFR5.3), como a janela do preço anterior que o `JdbcMarketDataQuery` já lê.
- **Transação:** própria, só de leitura, sem tempo máximo, como a lista. As duas leituras usam a conexão uma depois da outra, nunca duas ao mesmo tempo (NFR5.5).
- **Conferência:** um teste de integração roda o `EXPLAIN` (uso do índice), e outro confere que a lista faz o mesmo número de consultas com 1, 50 e 100 tokens.

## Exatidão (NFR2.1, NFR2.2)

- O preço e a razão vão do banco à resposta como `BigDecimal`. A razão usa escala 8 e `RoundingMode.HALF_EVEN` (BR1.5). O JSON leva os dois como texto decimal (C2, C3).
- A direção compara `|último − primeiro| × 100` com `primeiro`, sem divisão, numa só função do `marketdata`, que a U3 reaproveita (BR2.2, BR2.3).
- A regra ArchUnit de hoje sem `double` e `float` passa a cobrir os pacotes novos do `marketdata` e do `scanner`.

## Orçamento de latência (p95 de 1 s por rota)

| Parte | Lista com `change24h` | Tendência com 100 tokens |
|---|---|---|
| Autenticação, termos e limitador | 30 ms | 30 ms |
| Validação da query | — | 5 ms |
| Consultas | lista de hoje mais 100 ms da referência | 400 ms |
| Montagem e serialização (até cerca de 170 KB na tendência) | 50 ms | 100 ms |
| Folga para a carga de 20 pessoas e o GC | o restante, até 1 s | o restante, até 1 s |

## Ordem de correção, se o p95 da tendência reprovar (NFR1.7)

1. Um índice parcial só das amostras `PRICE` e `KNOWN` (`chain, mint, observed_at`, com a fonte e o valor incluídos), por migração aditiva (expand-contract).
2. Se ainda reprovar, um cache em memória de 5 min por token, escrito à mão (sem pacote novo), com a chave alinhada à janela de 5 min da coleta.

Cada passo só entra com uma nova medida do cenário, registrada no relatório.

## Cenário de carga (NFR1.1 a NFR1.5)

- O cenário de carga das séries em `scripts/load/`, entregue pela U1, ganha a lista com `change24h` e a tendência, com o perfil de 20 pessoas: a lista a cada 15 s e a tendência a cada 5 min e na troca de página, sempre com 100 tokens distintos por pedido.
- **Asserções:** p95 ≤ 1 s em cada rota; cada contêiner (API e `worker`) abaixo de 900 MB; a resposta da tendência com 100 itens em todo pedido de 100 tokens, pelo proxy do Next.js e pelo servidor da API (a URL de cerca de 5 KB não é cortada).
- **Relatório:** as pausas do GC e o heap usado, sem portão (`project.md`).
- O teste `node:test` do cenário confere a montagem da URL e as asserções. O fundador cola o texto atualizado no `load-test.yml` (BR5.2).
- **Se a URL for cortada:** o hook da tela passa a pedir dois lotes de 50, sem mudar o contrato (BR4.2).

## Navegador (NFR1.9, NFR1.10)

- **Ordem:** a tela pede a tendência só depois da chegada da lista; a lista nunca espera a tendência.
- **Releitura:** um hook do scanner relê a tendência na troca de página, filtro ou ordem e com um único temporizador de 5 min, limpo na desmontagem. A atualização de 15 s da lista não a relê.
- **Descarte:** cada pedido leva um identificador, e a resposta de um pedido que não é o último é descartada.
- **Desenho:** a geometria da `Sparkline` usa a função pura do `chart-geometry.ts` da U1, estendida para pontos com instante. Ela é O(n) por token, e 100 tokens com 2 400 pontos no total ficam abaixo de 16 ms num teste Jest. Só a coordenada do desenho vira número; o texto exibido nunca sai dela.

## Assumptions & Open Questions

- [assumption] Se a lista do ambiente local tiver menos de 100 tokens, o cenário completa o pedido da tendência com mints sintéticos válidos em Base58, que a rota responde sem erro (BR3.2); o relatório registra quantos tokens tinham amostras. A asserção de 100 itens continua valendo.
