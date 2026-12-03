# Desenho de desempenho — U2 `u2-bot-deletion`

Base: `nfr-requirements/performance-requirements.md` (NFR4.1 a NFR4.5).

## PD-1 — Leituras de produto com a marca (NFR4.1, NFR4.2, NFR4.5)

- **Lista e contagens do `bots`:**
  - acrescentam `and not exists (select 1 from bot_deletion d where d.bot_id = b.bot_id)`;
  - a junção é pela chave primária da marca;
  - o índice por tenant de `bot` continua guiando o plano.
- **Despacho dos ciclos (`SlotDispatcher`):**
  - usa a mesma condição;
  - a contagem de quem usa o filtro padrão (C8, U5) também.
- **Diretório do P&L (`BotDirectoryImpl.botsOf` e `botOf`):**
  - faz `left join bot_deletion d on d.bot_id = b.bot_id` e devolve `deletedAt` no `BotEntry`;
  - a omissão do excluído sem ordem (BR6.2) é feita no `pnl`, onde as linhas por bot já são montadas a partir das ordens: um bot com `deletedAt` e sem linha de resultado não gera linha.
- **IT de plano (`BotDeletionPlanIT`):**
  - semente de 10.000 bots, 3.000 marcados, 100 pessoas;
  - grava o `EXPLAIN (ANALYZE, BUFFERS)` da lista, da contagem e do despacho;
  - falha se houver `Seq Scan` em `bot_deletion` com mais de 3.000 linhas lidas por consulta de uma pessoa;
  - o tempo só é registrado.

## PD-2 — Carga (NFR4.1, NFR4.2)

- **Semente.** `scripts/load/pnl-by-mode.mjs` e o cenário `u5` (`scripts/load/load-test.mjs`) ganham `DELETED_SHARE = 0.3`. Depois de criar os bots, a semente marca 30% de cada pessoa pela rota `DELETE` real, metade com ordens e metade sem.
- **Limites e portão.** Os limites (`PNL_LIMITS`, `U5_LIMITS`) não mudam. Os testes do `node:test` do cenário (`load-test-pnl-by-mode.test.mjs` e `load-test-u5-slices.test.mjs`) conferem que a semente marca a fração pedida. Na implantação, o portão é o run verde do mesmo SHA.

## PD-3 — Rotas novas (NFR4.3, NFR4.4)

- **Trava.** A exclusão e o desfazer travam só o bot, com `select ... for update nowait` (método novo `LockOrder.lockBotNoWait`, passo `BOT` da ordem global). Não travam a pausa do sistema nem o dono, porque não mudam nada que dependa deles. Um `55P03` vira `BotRuleViolation(CONFLICT)` e responde 409 na hora.
- **Transação.** Uma só, com três leituras pela chave (o bot, a marca e a existência de ordem PAPER ou REAL, com `exists`). Para o PAPER, há também a contagem de posições `OPEN` ou `CLOSE_PENDING` pela interface pública `ledger.api.LedgerReadModel`, que já serve o `ClosingCheckJob`.
- **Medição.** `BotDeletionTimingIT` registra o p95 com 20 aquecimentos e 200 medidas por rota.
- **Teste de espera.** `BotDeletionLockIT` segura a trava numa outra conexão e confere a resposta 409 em menos de 500 ms.

## Sources

- `nfr-requirements/performance-requirements.md`.
- Código lido: `bots/infra/LockOrder.java`, `scripts/load/pnl-by-mode.mjs` e `scripts/load/load-test.mjs`.

## Assumptions & Open Questions

None.
