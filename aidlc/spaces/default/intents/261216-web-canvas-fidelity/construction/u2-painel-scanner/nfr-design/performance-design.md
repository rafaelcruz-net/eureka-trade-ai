# Design de desempenho da U2 (u2-painel-scanner)

Entradas: `construction/u2-painel-scanner/nfr-requirements/performance-requirements.md`, `security-requirements.md` e `tech-stack-decisions.md`; `construction/u2-painel-scanner/functional-design/functional-spec.md`; `inception/contract-design/contract-summary.md`; as respostas de `nfr-design-questions.md`.

## Última ordem na lista de bots (NFR8.4, NFR8.6)

- `BotQueries.list` separa os bots da página por modo e faz no máximo duas leituras em lote, uma por modo, só quando há bots daquele modo na página.
- PAPER: `select ids.bot_id, f.filled_at from unnest(:ids) ids(bot_id) cross join lateral (select filled_at from fill where bot_id = ids.bot_id and mode = 'PAPER' and tenant_id = :tenant and owner_user_id = :owner order by filled_at desc limit 1) f`, pelo índice `fill_bot_filled_idx`.
- REAL: a mesma forma sobre `real_order` com `state = 'CONFIRMED'`, `tenant_id` e `user_id`, pelo índice parcial novo `real_order_bot_confirmed_idx (bot_id, updated_at DESC) WHERE state = 'CONFIRMED'` (migração aditiva `0037`, ver abaixo).
- Interfaces novas (nomes e tipos):
  - `ledger.api.LedgerReadModel.lastPaperExecutionByBot(TenantId tenant, UUID owner, Set<UUID> botIds) -> LastOrderRead`
  - `realexecution.api.RealExecutionPort.lastConfirmedRealOrderByBot(TenantId tenant, UUID user, Set<UUID> botIds) -> LastOrderRead`
  - `LastOrderRead` é um tipo selado de cada módulo dono: `Available(Map<UUID, Instant>)` (bot sem ordem fica fora do mapa) ou `Unavailable(String code)`; nunca lança exceção técnica para o `bots`.
- Tempo-limite de 300 ms no padrão que o código já usa (`RealEligibilityReader.forCreation` e `MismatchAuditWriter`): cada leitura roda num savepoint da transação de `BotQueries.list` (`@Transactional(propagation = NESTED)` no módulo dono), com `set local statement_timeout = 300` antes da consulta e `set local statement_timeout to default` depois. Um erro ou o tempo-limite (SQLState 57014) desfaz só o savepoint; a transação da lista continua válida, a outra leitura e as contagens seguem, e o método devolve `Unavailable` com o código.
- Quem conta: o módulo `bots`, que transforma `Unavailable` em `UNKNOWN` para os bots daquele modo, registra o WARN com o `correlationId` e incrementa o contador `bots_last_order_unknown` com a etiqueta `mode` (PAPER ou REAL), no padrão de nome dos contadores existentes (`audit_job_runs`, `audit_events_published`). A lista responde 200 (Q1).
- Um teste de integração força o tempo-limite (57014) na primeira leitura em lote e confere que a segunda leitura e as contagens da mesma requisição rodam com o tempo-limite padrão e respondem normalmente.

## Patrimônio PAPER (NFR8.5, NFR8.14)

- O `pnl` não lê `paper_account` (tabela do `ledger`): pede ao `ledger` as contas pela interface pública nova `LedgerReadModel.activePaperAccounts(TenantId tenant, UUID owner) -> Set<UUID>` (contas `OPEN` e `CLOSING` da pessoa, pelo índice `paper_account_owner_idx`), e depois lê a própria tabela: `select count(*) as marked, count(last_equity) as priced, sum(last_equity) as total, min(last_equity_at) as oldest from equity_peak where tenant_id = :tenant and owner_user_id = :owner and bot_id = any(:ids)`, pela chave primária. São duas consultas por leitura, qualquer que seja o número de contas, sem recálculo por bot.
- Entram as contas abertas e em fechamento, inclusive as de bots excluídos que ainda não fecharam; contas `CLOSED` ficam fora (não têm mais patrimônio em jogo), para que uma conta encerrada nunca deixe o valor `UNKNOWN` para sempre.
- As duas consultas rodam com `set local statement_timeout = 300` na transação de leitura da rota; erro ou tempo-limite vira `UNKNOWN` com o código, WARN com o `correlationId` e o contador `pnl_paper_equity_unknown` com a etiqueta `reason`.
- Sem índice novo em `equity_peak` (a leitura usa a chave primária) e sem cache.
- `UNKNOWN` quando `marked < contas` (conta ainda não marcada), `priced < marked` (conta sem preço confiável) ou `oldest` há mais de 5 minutos pelo relógio injetável; `US$ 0,00` quando a pessoa não tem conta aberta.
- Senão `AT` com a soma e `asOf` = a marcação mais antiga.

## Migração (NFR8.6, NFR8.13)

- Um arquivo novo `0037-u2-last-order-index.sql` (o último hoje é o `0036`), com um changeset: `memetrade:0037-real-order-bot-confirmed-idx` (índice parcial em `real_order`), com o seu `--rollback`; a contagem de changesets dos `Migration00xxIT` muda junto.

## Painel no app (NFR4.3)

- O carregador do painel deixa de chamar `listBotTrades` por bot; a tabela usa `lastOrder` da lista.
- Cada cartão carrega por conta própria: saldos (patrimônio PAPER e carteira do bot), P&L do período, gráfico, "Do scanner" e "Seus bots"; a falha de um não esconde os outros.
- Trocar o período do gráfico cancela a leitura anterior do P&L do período (`AbortController`) antes de pedir a nova.

## Carga (NFR8.1 a NFR8.3)

- O cenário `u5` ganha em `U5_ROUTES` a rota do patrimônio PAPER e `GET /api/v1/pnl/by-mode` com período RANGE; o laço de cada pessoa passa a ler as três rotas do painel (lista, patrimônio e P&L do período).
- A semeadura cria contas PAPER já marcadas (o job de marcação roda antes do aquecimento) e ordens REAL `CONFIRMED` nos bots REAL semeados.
- Metas: 20 pessoas, p95 ≤ 1 s por rota, contêiner da API abaixo de 900 MB; o relatório registra as pausas do GC e o heap.
- O teste `node:test` do cenário confere as rotas na lista e a semeadura.

## Assumptions & Open Questions

None.
