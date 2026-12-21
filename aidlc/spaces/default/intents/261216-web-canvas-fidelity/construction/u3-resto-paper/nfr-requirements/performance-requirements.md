# Requisitos de desempenho da U3 (u3-resto-paper)

Entradas:
- `construction/u3-resto-paper/functional-design/functional-spec.md`, `rules.md` e `frontend-components.md`;
- `inception/requirements-analysis/requirements.md` (NFR4, NFR8);
- `inception/contract-design/contract-summary.md` (C2);
- as práticas de desempenho do `team.md` e do `project.md`;
- as respostas de `nfr-requirements-questions.md`.

| ID | Requisito | Como se confere |
|---|---|---|
| NFR8.15 | Três rotas entram no cenário de carga `u5` do painel, com 20 pessoas, p95 de até 1 s por rota e o contêiner da API abaixo de 900 MB: `GET /api/v1/pnl` com `from`, `to`, `previousFrom` e `previousTo`; `GET /api/v1/pnl/by-mode` com a contagem de ordens PAPER; `GET /api/v1/ledger` com o símbolo do token. Hoje o cenário tem `/api/v1/pnl/paper/equity` e `/api/v1/pnl/by-mode`; `GET /api/v1/pnl` com a janela anterior e `GET /api/v1/ledger` são trabalho novo do cenário, e a semeadura passa a criar retratos horários e execuções PAPER para que as leituras novas sejam medidas de fato. A duração do run com as rotas novas é medida e registrada no relatório; se passar do limite do job, a forma de dividir volta ao fundador com o tempo medido | relatório do cenário `u5` (`docs/perf/`) e o seu teste `node:test`, que confere as rotas e a semeadura |
| NFR8.16 | O relatório do cenário registra as pausas do GC e o heap usado, sem portão | relatório do cenário |
| NFR8.17 | Uma publicação com a U3 só sai com um run verde do cenário `u5` no mesmo SHA, porque a U3 muda leituras pesadas do servidor; o run verde do cenário `charts` no mesmo SHA, que o `team.md` já exige para a publicação, continua valendo | portão de implantação do `team.md` |
| NFR8.18 | A comparação lê os retratos das duas janelas em no máximo duas consultas, qualquer que seja o tamanho da janela: um método novo do `JdbcPnlSnapshotStore` lê só os retratos das quatro pontas (`hour_start = any(:horas)`, no máximo 4 linhas) pela chave `(tenant, user, hour_start)` da `pnl_snapshot`, e o `firstSnapshotAt` de hoje lê o primeiro retrato da conta. O `range` de hoje, que lê a janela inteira, não é usado na comparação | teste de integração que conta as consultas com o `DataSource` de contagem da U2 |
| NFR8.19 | A contagem de ordens PAPER do período é uma única consulta agregada sobre `fill`, filtrada por pessoa e janela pelo índice `fill_owner_filled_idx (owner_user_id, filled_at)`, que já existe; o tenant e o modo (`fill.mode = 'PAPER'`, a coluna do próprio lançamento) são filtro residual sobre as linhas do índice; nenhuma migração nova | teste de integração que conta as consultas; plano da consulta conferido no teste de carga |
| NFR8.20 | O símbolo do token no ledger é lido em lote, uma vez por página (até o tamanho máximo da página de hoje), nunca uma leitura por lançamento | teste de integração que conta as consultas com uma página de 1 e de 100 lançamentos |
| NFR4.4 | Em 360 px, nenhuma tela da U3 rola para o lado (bots, novo bot, detalhe, P&L, conta, convite, página não encontrada, novo aceite, termos e privacidade); as tabelas rolam na própria região (`TableScroll`) | specs de 320 e 360 px de hoje (`zz-u2-screen-width` e os demais), ajustados aos textos novos |
| NFR4.5 | A partir de 1280 px, cada tela segue a sua prancheta; abaixo disso, os mesmos cartões se empilham | run do `captures` no fim do intent |

## Assumptions & Open Questions

None.
