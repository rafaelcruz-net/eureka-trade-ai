# Requisitos de desempenho da U2 (u2-painel-scanner)

Entradas: `construction/u2-painel-scanner/functional-design/functional-spec.md`, `rules.md` e `frontend-components.md`; `inception/requirements-analysis/requirements.md` (NFR4, NFR8); `inception/contract-design/contract-summary.md` (C1, C3); as práticas de desempenho do `team.md` e do `project.md`; as respostas de `nfr-requirements-questions.md`.

| ID | Requisito | Como se confere |
|---|---|---|
| NFR8.1 | `GET /api/v1/bots` com `lastOrder`, a rota nova do patrimônio PAPER e `GET /api/v1/pnl/by-mode` no período RANGE entram no cenário de carga `u5` do painel, com 20 pessoas, p95 de até 1 s por rota e o contêiner da API abaixo de 900 MB. A lista `U5_ROUTES` e o laço de cada pessoa ganham as duas rotas, e a semeadura cria contas PAPER já marcadas e ordens REAL `CONFIRMED` para que a leitura nova seja medida de fato | relatório do cenário `u5` (`docs/perf/`) e o seu teste `node:test`, que confere as rotas na lista e a semeadura |
| NFR8.2 | O relatório do cenário registra as pausas do GC e o heap usado, sem portão | relatório do cenário |
| NFR8.3 | Uma publicação com a U2 só sai com um run verde do cenário `u5` no mesmo SHA, porque a U2 muda leituras pesadas do servidor | portão de implantação do `team.md` |
| NFR8.4 | A lista de bots faz no máximo duas consultas a mais por página (uma por modo, para a última ordem), qualquer que seja o tamanho da página (até 100) | teste de integração que conta as consultas com 1 e com 100 bots, por um `DataSource` de teste que conta os comandos (um `java.lang.reflect.Proxy` escrito no código de teste, sem biblioteca nova) |
| NFR8.5 | O patrimônio PAPER é calculado em no máximo duas consultas (as contas abertas pelo `ledger.api` e a marcação na tabela do `pnl`), qualquer que seja o número de contas, sem recálculo por bot | teste de integração que conta as consultas com várias contas PAPER, pelo mesmo `DataSource` de contagem |
| NFR8.14 | O patrimônio PAPER fica `UNKNOWN` quando alguma conta foi marcada há mais de 5 minutos (cinco vezes o intervalo de 60 s da marcação); o limite é conferido com o relógio injetável (4 min 59 s conta, 5 min 1 s vira `UNKNOWN`), junto com os cenários de `last_equity` vazio de conta de bot excluído ainda aberta na soma e de conta encerrada fora da soma | testes de resultado conhecido do patrimônio, escritos antes do código |
| NFR8.6 | A última ordem REAL usa um índice parcial novo `(bot_id, updated_at DESC) WHERE state = 'CONFIRMED'`, criado por migração aditiva, sem remover coluna nem índice; como a hora usada é `updated_at` da ordem `CONFIRMED`, nenhuma escrita depois da confirmação muda esse campo | teste da migração (contagem de changesets do `Migration00xxIT`); teste que passa uma ordem por `CONFIRMED` e pelos caminhos de escrita seguintes e confere que `updated_at` não muda (se mudar, o código usa a hora da transição e registra o desvio) |
| NFR4.1 | Em 360 px, o painel e o scanner não rolam para o lado; as tabelas "Seus bots" e "Tokens" rolam na própria região | specs de 320 e 360 px de hoje |
| NFR4.2 | A partir de 1280 px, o painel e o scanner seguem as pranchetas; abaixo disso, os mesmos cartões se empilham | run do `captures` no fim do intent |
| NFR4.3 | O painel deixa de fazer uma leitura por bot para a última operação (`listBotTrades`); a tabela usa `lastOrder` da lista | teste do carregador do painel (nenhuma chamada a `listBotTrades`) |

## Assumptions & Open Questions

None.
