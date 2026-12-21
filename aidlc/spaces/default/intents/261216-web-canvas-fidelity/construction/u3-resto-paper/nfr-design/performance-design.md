# Design de desempenho da U3 (u3-resto-paper)

Entradas:
- `construction/u3-resto-paper/nfr-requirements/performance-requirements.md`, `security-requirements.md` e `tech-stack-decisions.md`;
- `construction/u3-resto-paper/functional-design/functional-spec.md`;
- `inception/contract-design/contract-summary.md` (C2);
- as respostas de `nfr-design-questions.md`.

## Comparação com o período anterior (NFR8.18)

- `JdbcPnlSnapshotStore` ganha `pointsAt(UUID tenant, UUID user, Set<Instant> hours) -> Map<Instant, PnlSnapshot>`, que lê `select ... from pnl_snapshot where tenant_id = :tenant and user_id = :user and hour_start = any(:hours)` pela chave `(tenant, user, hour_start)`. São no máximo 4 linhas, as pontas das duas janelas, cada uma arredondada para baixo até a hora cheia em UTC.
- `firstSnapshotAt` (já existe) dá o primeiro retrato da conta.
- São duas consultas por leitura, qualquer que seja o tamanho da janela; o `range` não é usado.
- Um serviço novo do `pnl`, `PaperPeriodComparison`, monta os dois totais com a calculadora pura `PeriodTotals`, sem banco, que os testes de resultado conhecido cobrem antes do código.
- `PeriodTotals` segue duas regras:
  - KNOWN = retrato(fim) − retrato(início), em `BigDecimal`;
  - `UNKNOWN` quando falta a ponta, quando a ponta é `unknown` ou quando o início é anterior ao primeiro retrato. Os motivos são `MISSING_SNAPSHOT`, `UNKNOWN_SNAPSHOT` e `BEFORE_HISTORY`.
- As duas consultas rodam juntas dentro de um `GuardedRead` de 300 ms. Um erro ou o tempo-limite deixa os dois totais `UNKNOWN` com o motivo `UNAVAILABLE`. Nesse caso:
  - o contador `pnl_period_comparison_unknown` sobe, com a etiqueta `reason`;
  - o WARN vai para o log com o `correlationId`;
  - a rota responde 200 com o relatório de hoje.
- `GET /api/v1/pnl` sem os dois parâmetros não faz nenhuma consulta a mais.

## Ordens PAPER do período (NFR8.19)

- `LedgerReadModel.paperExecutionCount(TenantId tenant, UUID owner, Optional<Instant> from, Optional<Instant> to) -> PaperCountRead` usa a consulta `select count(*) from fill where owner_user_id = :owner and tenant_id = :tenant and mode = 'PAPER' and filled_at >= :from and filled_at < :to`, pelo índice `fill_owner_filled_idx`. Em `ALL`, a consulta não leva os limites de data.
- `PaperCountRead` é um tipo selado do `ledger`: `Available(long)` ou `Unavailable(String code)`. A leitura roda num `GuardedRead` de 300 ms.
- O bloco PAPER de `by-mode` traz `paperOrders` como a união `KNOWN` com a contagem ou `UNKNOWN`. Na falha, o contador `pnl_paper_orders_unknown` sobe e o WARN vai para o log.
- O plano da consulta é registrado uma vez no relatório de carga (`EXPLAIN` no aquecimento do cenário).

## Símbolo no ledger (NFR8.20)

- `GET /api/v1/ledger` junta os `TokenId` dos lançamentos de token da página e faz uma só leitura de símbolos, num `GuardedRead` de 300 ms.
- O `symbolsOf` de hoje (`JdbcMarketDataQuery`, usado pela exportação fiscal) captura a falha e devolve um mapa parcial, o que esconderia a falha do `GuardedRead` e deixaria a transação abortada. Por isso, o `marketdata.api` ganha `MarketDataQuery.symbolsOfOrFail(Set<TokenId>)`, com a mesma consulta, mas que deixa a falha subir; o `symbolsOf` de hoje continua igual para a exportação fiscal.
- Cada lançamento de token recebe `tokenSymbol`: `KNOWN` com o símbolo do mapa, ou `UNKNOWN` quando o token não está no mapa ou a leitura falhou. O contador `ledger_token_symbol_unknown` conta só a falha da leitura, com a etiqueta `reason`; um token sem símbolo conhecido não conta como falha.
- Um teste de integração força o tempo-limite (57014) na leitura de símbolos e confere três coisas: o `UNKNOWN`, o contador e que a leitura seguinte na mesma transação da rota continua funcionando.
- Um lançamento em US$ não leva o campo.

## Tela de P&L no app

- As leituras de `/pnl` são três: `by-mode`, o ledger e, com a caixa marcada, a comparação. Cada uma tem o seu estado de carregando, erro e vazio, e a falha de uma não esconde as outras.
- Trocar o período ou a caixa cancela, com `AbortController`, as leituras em andamento antes de pedir as novas.
- O nome do bot no ledger vem da lista de bots que o app já lê, sem uma leitura por lançamento.

## Carga (NFR8.15 a NFR8.17)

- Em `scripts/load/u5-dashboard.mjs`, a constante `U5_DASHBOARD_ROUTES` e a função que monta o laço de cada pessoa ganham duas leituras:
  - `GET /api/v1/pnl` com a janela de 7 dias e a janela anterior;
  - `GET /api/v1/ledger` com a primeira página.

  O laço de cada pessoa lê também a tela de P&L.
- A semeadura cria execuções PAPER nos bots semeados e retratos horários da conta: o job de retratos roda antes do aquecimento, com o intervalo curto do perfil de teste.
- Metas: 20 pessoas, p95 ≤ 1 s por rota, contêiner da API abaixo de 900 MB. O relatório registra as pausas do GC, o heap e a duração do run.
- O teste `node:test` do cenário confere as duas rotas novas na constante e no laço, e a semeadura.

## Assumptions & Open Questions

None.
