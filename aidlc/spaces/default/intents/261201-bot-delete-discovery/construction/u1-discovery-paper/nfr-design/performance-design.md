# Desenho de desempenho — U1 `u1-discovery-paper`

Conversa: português (Brasil). Data: 2026-12-02. Revisado depois da revisão 1 (achados sobre o modelo de leitura, a semente e a janela da implantação).

## PD-1 — Modelo de leitura `market_token_resolved` (NFR4.3, NFR4.7, NFR4.9) [Q1]

A consulta da tela do Scanner (`JdbcMarketListingQuery.list`) calcula, para todo token observado nas últimas 24 horas, o valor mais recente de cada campo por uma busca por token e campo. Com 10.000 tokens são cerca de 40.000 buscas, qualquer que seja o filtro. A seleção do ciclo não usa essa consulta: ela lê um modelo novo do `marketdata`, com o **valor já resolvido pelo próprio `FieldResolver`**, para que o banco e o domínio usem a mesma regra.

`market_observation` já guarda uma linha por token, fonte e campo (`ON CONFLICT (chain, mint, source_id, field)`), com o último valor de cada fonte, `KNOWN` ou `UNKNOWN`. O modelo novo guarda o resultado da resolução entre fontes:

| Coluna | Conteúdo |
|---|---|
| `chain`, `mint` (chave) | o token |
| `liquidity`, `liquidity_at` | valor que o `FieldResolver` mostra (`KNOWN`, fonte ativa, sem divergência entre fontes frescas) e o instante da observação; `NULL` quando o resolvedor dá `UNKNOWN` ou divergente |
| `volume_24h`, `volume_24h_at` | idem |
| `holders`, `holders_at` | idem |
| `token_created_at`, `token_created_at_at` | idem para a data de criação |
| `resolved_at` | instante da última resolução da linha |

- **Escrita, um único escritor:** `MarketTokenResolvedRefresher` (worker, a cada 60 s, `@ProcessRole(WORKER)`). O lock de agendamento que os jobs do worker já usam garante uma execução por vez.
  - **Instante de gravação próprio:** `market_observation` ganha a coluna `recorded_at timestamptz NOT NULL DEFAULT clock_timestamp()` (expand-only). O `UPSERT_OBSERVATION` passa a gravar `recorded_at = clock_timestamp()` também no `DO UPDATE`. A marca d'água usa `recorded_at`, que é o relógio do banco, e nunca o `observed_at` informado pela fonte. Um relógio atrasado da fonte não afeta a escolha.
  - **Margem para commits atrasados:** o `clock_timestamp()` é o instante da instrução, e o commit da rodada de coleta pode vir depois. Por isso o refresher escolhe `recorded_at > :watermark - 5 min`. A transação de gravação de uma rodada de coleta passa a ter `statement_timeout` e tempo total limitados a 2 min, bem abaixo da margem. Reprocessar um token já resolvido só regrava o mesmo valor.
  - **Onde fica o estado:** a tabela `market_resolved_refresh_state` tem uma linha só (`id = 1`), com `watermark` (o maior `recorded_at` lido na última execução) e `live_sources` (lista dos `source_id` ativos e não `FAILED` usada nessa execução). As duas colunas são gravadas na mesma transação do último lote. Depois de reinício ou de troca de instância, o refresher continua da linha gravada; sem linha, faz o preenchimento completo.
  - **Mudança de status de fonte:** a cada execução, o refresher compara a lista atual de fontes ativas (`data_source where enabled and status <> 'FAILED'`) com `live_sources`. Para cada fonte que entrou ou saiu, ele resolve de novo todos os tokens que essa fonte observou nas últimas 24 horas.
  - **Campo que ficou velho:** a cada execução, o refresher também resolve de novo os tokens cujo valor resolvido cruzou a janela de `Freshness` desde a última execução.
  - **Varredura de segurança:** a cada 15 minutos, o refresher resolve de novo todos os tokens observados nas últimas 24 horas. Com 10.000 tokens, isso dá 20 lotes de 500. A varredura cobre qualquer caso que a marca d'água deixe passar, por exemplo um campo raro como holders, que ficaria `NULL` sem `<campo>_at` para envelhecer. Assim nenhuma linha fica errada por mais de 15 minutos.
  - **Resolução:** para cada token, o refresher lê as observações das fontes ativas, chama o `FieldResolver` com o relógio injetável, igual à tela e ao `decision`, e faz o upsert da linha. Os lotes de 500 tokens vão em ordem de `(chain, mint)`. A coleta não grava nesta tabela, então não há disputa de trava entre coletores. Uma observação `UNKNOWN` mais nova leva o campo a `NULL` pela própria resolução.
  - **Testes de integração** (`MarketTokenResolvedRefresherIT`, relógio injetável):
    - uma observação gravada com `recorded_at` anterior à marca d'água e confirmada depois de uma execução entra na execução seguinte, pela margem;
    - uma fonte que passa a `FAILED` faz os tokens dela serem resolvidos de novo na execução seguinte, e o campo cai para a outra fonte ou para `NULL`;
    - uma fonte com `observed_at` no passado não perde a linha;
    - o reinício continua da linha de `market_resolved_refresh_state`;
    - a varredura de 15 minutos corrige uma linha alterada à mão no teste.
- **Índice:** `market_token_resolved_liq_idx (liquidity DESC, mint COLLATE "C", chain COLLATE "C") WHERE liquidity IS NOT NULL`.
- **Leitura (`MarketListingQuery.select(SelectionRequest)`)**, esboço:

```sql
select r.*, ra.score, ra.weight_set_version
from market_token_resolved r
join risk_assessment ra on ra.chain = r.chain and ra.mint = r.mint and ra.status = 'AVAILABLE'
where r.liquidity >= :minLiquidity and r.liquidity_at >= :freshMarket
  and <demais regras GTE/LTE, cada campo NOT NULL e com o "_at" dentro do frescor>
order by r.liquidity desc, r.mint collate "C", r.chain collate "C"
limit 11
```

  As janelas de frescor vêm de `Freshness` (5 min para liquidez e volume, 2 h para holders e data de criação), calculadas em Java com o relógio injetável e passadas como parâmetro. Campo `NULL` (`unknown` ou divergente), velho, ou token sem avaliação `AVAILABLE`, fica de fora (BR2.3). Como o filtro padrão e toda regra de liquidez usam `GTE`, o `Index Scan` para no limite inferior da liquidez.
- **Atraso e autoridade:** a linha resolvida pode estar até cerca de 60 s atrás das observações. O `decision` continua sendo a autoridade (D-02): ele resolve de novo os até 10 candidatos com o `FieldResolver` no mesmo `snapshotAt`. A recusa por esse atraso é esperada e rara, e por isso o alerta de divergência usa uma razão, não qualquer ocorrência (OD-3).
- **Preenchimento e implantação rolling:** a migração cria `market_token_resolved` e `market_resolved_refresh_state` e acrescenta `recorded_at` a `market_observation` com valor padrão (expand-only, NFR10.1). As tarefas antigas, que não conhecem a coluna, gravam o valor padrão do banco no `INSERT` e deixam o valor antigo no `DO UPDATE`. A varredura de 15 minutos cobre essas linhas até a troca terminar. O primeiro ciclo do `MarketTokenResolvedRefresher` da tarefa nova faz o preenchimento completo (marca d'água vazia = todos os tokens observados nas últimas 24 horas). Durante a troca rolling, as tarefas antigas continuam gravando `market_observation` como hoje, e o refresher da tarefa nova alcança essas linhas pela marca d'água. Enquanto a tabela está vazia, a seleção devolve zero candidatos, o ciclo não compra nada novo (BR2.8) e nada fica errado.
- **Critério do plano (NFR4.7):** o `EXPLAIN (ANALYZE, BUFFERS)` no `DiscoveryListingMeasurementIT` mostra `Index Scan` em `market_token_resolved_liq_idx`, nenhum nó de agregação, `rows` devolvidas ≤ 11 e linhas examinadas ≤ 3.000 na semente de PD-4.

## PD-2 — Leitura prévia fora da transação do ciclo (NFR4.8, NFR5.7) [Q2]

`CycleRunner.run` já lê a posição própria do REAL antes da transação. A seleção segue o mesmo lugar: `DiscoverySelectionReader.read(bot, slotStart)` lê, numa transação própria `readOnly` com `SET LOCAL statement_timeout = '1s'`:

1. a linha do bot sem trava (versão, modo, seleção);
2. se `DISCOVERY`, `DefaultFilterQuery.current()` (uma leitura por chave primária, NFR4.5);
3. se há regras (do filtro padrão ou do bot), `select(...)`; `TOKENS` sem regras não chama (NFR4.6).

O resultado é um `SelectionSnapshot` (`Read(version, kind, filterVersion, candidates)` ou `Unavailable(reason)`), passado à transação do ciclo como hoje o `HoldingsSnapshot`.

## PD-3 — Medida do ciclo no `u5` (NFR4.1, NFR4.2, NFR4.13) [Q5]

- `CycleTimings.cycle(Duration, CycleResult)` ganha o tipo de seleção (`cycle(Duration, CycleResult, SelectionKind)`); o `CycleStopwatch` escreve `selection=<kind>` na linha `Loadtest cycle timing` e registra o timer com a tag `selection`.
- A semente do `u5` em `scripts/load/load-test.mjs` ganha 1 bot em descoberta por pessoa e 25 tokens sintéticos que passam no filtro padrão v1, observados a cada ciclo para não ficarem velhos.
- O relatório calcula, por grupo: ciclos medidos (mínimo 500), p95, e para a descoberta a fração de ciclos com pelo menos 1 token (mínimo 80%). Portão (a): p95 descoberta ≤ 1,2 × p95 `CUSTOM_RULES` do mesmo run. Limite absoluto: `U5_LIMITS.cycleS` = 2 s.
- Portão (b): no Build and Test, o `load-test` roda o `u5` no commit de `main` imediatamente anterior à U1 e no SHA da U1, na mesma classe de runner; o relatório `docs/perf/u1-discovery-paper-<data>.md` grava SHA, runner, semente e p95 de `CUSTOM_RULES` dos dois; (b) falha acima de 1,2 ×. Se só (b) falhar, os dois runs se repetem uma vez; se falhar de novo, o fundador decide. O limite nunca é afrouxado pela Code Generation.
- NFR4.13: a implantação que levar a U1 exige também um run verde do cenário `real` do mesmo SHA (`team.md`).

## PD-4 — Medida da consulta (NFR4.3, NFR4.4)

`DiscoveryListingMeasurementIT` (Failsafe, Testcontainers): semente de 10.000 tokens em `market_token_resolved` e `risk_assessment`, mints sintéticos. 20% dos tokens (2.000) têm liquidez ≥ 50.000 e os outros 80% ficam abaixo, então o `Index Scan` para depois deles. Os 1% que passam em todas as regras do filtro v1 (100 tokens) ficam espalhados por igual entre os 2.000. Entre esses 2.000, 20% têm algum campo `NULL`, velho ou sem avaliação. As linhas examinadas ficam, no pior caso, perto de 2.000, abaixo do teto de 3.000. Um segundo caso mede o pior arranjo: os 100 que passam no fim da faixa de liquidez, perto de 2.000 linhas examinadas. 50 consultas de aquecimento e 1.000 medidas; p95 pela 950ª menor; uma linha de log com p50, p95, linhas examinadas e o plano. Falha só por resultado errado, nunca pelo tempo.

## PD-5 — Bots `TOKENS` e filtro padrão (NFR4.5, NFR4.6)

Testes de unidade do `DiscoverySelectionReader` com contadores nos dublês de `DefaultFilterQuery` e `MarketListingQuery`: `DISCOVERY` → 1 e 1; `CUSTOM_RULES` → 0 e 1; `TOKENS` sem regras → 0 e 0; `TOKENS` com regras → 0 e 1.

## Sources

- `nfr-design-questions.md`: Q1, Q2, Q5 e o resumo confirmado [Q1, Q2, Q5].
- `nfr-requirements/performance-requirements.md`: NFR4.1 a NFR4.8, NFR4.13; `nfr-requirements/reviews/review-02.md` (pontos menores 1 e 4).
- `reviews/review-01.md` (revisão 1 do NFR Design).
- Código lido: `marketdata/infra/JdbcMarketListingQuery.java` (`build`, `pick`), `marketdata/infra/JdbcMarketStore.java` (`UPSERT_OBSERVATION`: uma linha por token, fonte e campo), `marketdata/domain/FieldResolver.java`, `marketdata/domain/Freshness.java`, `bots/worker/CycleRunner.java` (leitura prévia do `HoldingsSnapshot`), `bots/loadtest/CycleStopwatch.java`, `scripts/load/load-test.mjs`.

## Assumptions & Open Questions

1. [assumption] Os 25 tokens da semente do `u5` que passam no filtro v1 são escolha deste estágio, acima do mínimo de 20 de NFR4.1.
2. Desvio registrado em relação à resposta Q1: a resposta previa um modelo `market_token_latest` gravado na mesma transação da observação, com o vencedor por campo. A revisão 1 mostrou que essa regra não seguia o `FieldResolver` (observação `UNKNOWN`, fonte que sai do ar, divergência entre fontes) e criava disputa de trava entre coletores. A escolha da pessoa continua a mesma, um modelo de leitura do `marketdata` com índice por liquidez e parada em 11 linhas. Mudam só o nome (`market_token_resolved`), o valor guardado (o resolvido pelo próprio `FieldResolver`) e o escritor (um job do worker a cada 60 s).
