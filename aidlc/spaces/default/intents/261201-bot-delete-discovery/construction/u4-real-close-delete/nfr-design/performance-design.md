# Desenho de desempenho — U4 `u4-real-close-delete`

## PD-1 — Leitura das posições na API

- O `RealBotHoldingsReader` passa a valer nos dois processos. O cálculo continua o mesmo.
  - **Anotação.** O `@ProcessRole(WORKER)` sai do leitor, porque ele não é um job e a anotação aceita um único papel.
  - **Dependências.** A Code Generation confere que `RealLedger`, `RealStateQuery` e `RealCostMethod` existem no processo da API. Se alguma for só do worker, ela também passa a valer nos dois processos.
  - **Teste.** O `ProcessRoleContextIT` ganha a verificação de que o leitor existe nos dois contextos.
- Cada processo tem o próprio orçamento:
  - API: `memetrade.real.close.holdings-budget = 1s`;
  - worker: os 500 ms atuais.
- A leitura roda em transação própria, `REQUIRES_NEW`, só de leitura e `REPEATABLE READ`, antes da transação do comando. Ela nunca roda sob a trava do bot.
- Orçamento estourado ou falha dão `Unavailable` e respondem 503 `POSITIONS_UNAVAILABLE`, sem gravar nada.

(NFR4.3, NFR4.7)

## PD-2 — Tempos do pedido e da exclusão

O pedido e a exclusão fazem o mesmo caminho:
1. uma leitura de posições;
2. uma transação curta com a trava do bot e duas perguntas por índice ao `realexecution`;
3. as gravações.

`RealCloseRequestTimingIT` mede o p95 de cada um, sem portão de tempo. Antes de medir, espera o pool de blocos do P&L ficar livre. (NFR4.1, NFR4.2)

## PD-3 — Job e encerramento inteiro

- **Ritmo do job.** O `CloseRequestJob` roda a cada 5 s e trata até 50 itens por passagem. Cada item passa pela concessão em coluna e por dois passos curtos (RD-2).
- **Uma ordem por vez.** Cada pedido tem no máximo uma ordem em andamento, pela regra de uma ordem por bot. Em cada passagem, o job cria a ordem do próximo item só quando a anterior terminou.
- **Teste de tempo.** `RealCloseTenTokensIT` usa o TxSigner simulado e a Jupiter gravada, com o relógio do job controlado. Ele registra o tempo de um pedido com 10 tokens, sem portão. O cenário `real` registra o tempo real no validador local.

(NFR4.4, NFR4.6)

## PD-4 — Índices

| Consulta | Índice |
|---|---|
| Pedidos de um bot | `bot_position_close_request (bot_id, requested_at desc)` |
| Item aberto por bot | `real_close_item (bot_id) WHERE ended_at IS NULL` |
| Itens de um pedido | chave `(request_id, mint)` |
| Ordens de um pedido | `real_order (close_request_id) WHERE close_request_id IS NOT NULL` |
| Ordem do bot em andamento | índice da 0019 |

`RealCloseRequestPlanIT` confere o plano com 10.000 pedidos, sem portão de tempo. (NFR4.8)

## PD-5 — Ciclo do worker

- O job novo não toca o ciclo dos bots.
- Ele roda numa thread própria do agendador; o pool passa de 30 para 31 (SC-2).
- O cenário `real` confere que os limites atuais do ciclo continuam.

(NFR4.5, NFR4.17)

## Sources

- `nfr-requirements/performance-requirements.md` (NFR4.1 a NFR4.8, NFR4.17).
- `nfr-design/reliability-design.md` (RD-2).
- Código atual: `RealBotHoldingsReader`, `OwnHoldingsStep` (orçamento de 500 ms).

## Assumptions & Open Questions

None.
