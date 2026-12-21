## Review

**Verdict:** READY
**Reviewer:** aidlc-architecture-reviewer-agent
**Date:** 2026-12-17T17:33:29Z
**Iteration:** 1
**Verdict Dictated:** no

### Findings

| ID | Severity | Location | Finding | Required action | Status |
|---|---|---|---|---|---|
| R-01 | Major | aidlc/spaces/default/intents/261216-web-canvas-fidelity/construction/u3-resto-paper/nfr-design/performance-design.md > Símbolo no ledger; security-design.md > Falha e registro | O desenho diz que a chamada a `MarketDataQuery.symbolsOf` roda num `GuardedRead` de 300 ms e que, na falha, o contador `ledger_token_symbol_unknown` sobe. Mas `JdbcMarketDataQuery.symbolsOf` captura `DataAccessException`, registra o log e devolve o mapa parcial ou vazio, sem relançar. O `GuardedRead.run` só desfaz o savepoint e lança `Failed` quando a exceção sai do `Supplier`. Com a captura interna, a leitura que falhou ou estourou o tempo não chega ao `GuardedRead`. O contador nunca sobe e o motivo do tempo-limite se perde. Pior, a transação do chamador fica abortada (25P02) dentro de um savepoint que foi liberado em vez de desfeito, e as leituras seguintes da rota do ledger podem falhar. | Definir como a falha chega ao `GuardedRead`. Opções: uma variante de `symbolsOf` do `marketdata.api` que lance a falha, ou o `ledger` chamar `symbolsOf` por uma porta que não capture a exceção. Registrar no desenho que o `ledger_token_symbol_unknown` conta tanto o token ausente quanto a falha, e acrescentar um teste de integração que força o timeout e confere o `UNKNOWN`, o contador e que a leitura seguinte da mesma transação continua funcionando. | New |
| R-02 | Minor | aidlc/spaces/default/intents/261216-web-canvas-fidelity/construction/u3-resto-paper/nfr-design/performance-design.md > Carga | O desenho fala em `U5_ROUTES` ganhar duas leituras, mas o nome real em `scripts/load/u5-dashboard.mjs` é `U5_DASHBOARD_ROUTES` (hoje `/api/v1/pnl/paper/equity` e `/api/v1/pnl/by-mode`), e a lista usada pelo laço é montada pela função da linha 31. Quem implementar pode mexer só na constante e deixar as rotas fora do laço da pessoa. | Citar o nome real da constante e da função que monta o laço, e dizer que o teste `node:test` confere as duas rotas nas duas. | New |
| R-03 | Minor | aidlc/spaces/default/intents/261216-web-canvas-fidelity/construction/u3-resto-paper/nfr-design/security-design.md > Janela anterior | O desenho diz que `PnlWindows` valida a janela anterior com o relógio injetável, mas `PnlWindows.read(QueryParameters)` é estático e não recebe relógio. Os casos `PREVIOUS_WINDOW_FUTURE` e `PREVIOUS_WINDOW_OUT_OF_RETENTION` dependem do instante atual. O desenho também não diz como um início que cai no limite de 31 dias e já foi purgado se distingue de `BEFORE_HISTORY` ou `MISSING_SNAPSHOT`. | Dizer por onde o relógio entra em `PnlWindows` (parâmetro novo ou instância) e registrar qual motivo vale no limite da retenção, com um cenário de teste de resultado conhecido. | New |

### Validation Tool Results

| Tool | Result | Interpretation |
|---|---|---|
| Verificação manual no código (`GuardedRead`, `JdbcMarketDataQuery.symbolsOf`, `JdbcPnlSnapshotStore`, `fill_owner_filled_idx`, `pnl_snapshot`, `u5-dashboard.mjs`) | `pointsAt` ainda não existe e é novo, como o desenho declara. `firstSnapshotAt`, `fill_owner_filled_idx`, a chave `(tenant_id, user_id, hour_start)` e `GuardedRead` existem como descritos. `symbolsOf` captura a exceção. A constante de carga tem outro nome. | Sustenta a Major e as duas Minor. O resto das referências resolve. |

### Summary

O desenho cobre os NFR8.15 a NFR8.27 com referências válidas, fronteiras de módulo corretas e dois pontos de consulta indexados. O único risco real é a falha de `symbolsOf`, que fica engolida abaixo do `GuardedRead` e quebra a promessa de `UNKNOWN` com contador e de transação ainda utilizável. Com uma Major e duas Minor, o veredito é READY, e a Major deve ser fechada antes da geração de código.
