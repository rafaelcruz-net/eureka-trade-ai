# Requisitos de desempenho — U2 `u2-bot-deletion`

A U2 acrescenta a marca de exclusão às leituras de produto do `bots`: a lista, as contagens, o despacho dos ciclos e a contagem de quem usa o filtro padrão (BR4.1). Ela também acrescenta a marca às linhas por bot do P&L (BR6.1, BR6.2) e cria duas rotas novas, excluir e desfazer. As metas seguem a Q1.

## Metas de tempo

| ID | Caminho | Meta | Condição | Como é medido | Portão |
|---|---|---|---|---|---|
| NFR4.1 | Leituras do P&L (`GET /api/v1/pnl/by-mode` e linhas por bot) com bots marcados | os limites que o cenário `pnl-by-mode` já tem: p95 de `GET /api/v1/pnl/by-mode` ≤ 1 s e os demais `PNL_LIMITS` | cenário `pnl-by-mode` com **30% dos bots de cada pessoa marcados como excluídos**, metade deles com ordens | workflow manual `load-test`, relatório do cenário | **Sim, na implantação:** a mudança toca o P&L, uma leitura pesada pelo `team.md`, então implantar na mainnet exige um run verde do `load-test` do mesmo SHA [Q1] |
| NFR4.2 | Lista de bots, contagens e despacho dos ciclos com bots marcados | os limites do cenário `u5` que já existem (`U5_LIMITS`, inclusive o ciclo de 2 s) | cenário `u5` com 30% dos bots de cada pessoa marcados | workflow manual `load-test`, cenário `u5` | Sim, junto com o NFR4.1 na implantação [Q1] |
| NFR4.3 | `DELETE /api/v1/bots/{botId}` e `POST /api/v1/bots/{botId}/deletion/undo` | p95 ≤ 300 ms | teste de integração com PostgreSQL real (Testcontainers): 20 aquecimentos descartados e 200 medidas por rota; bots PAPER em `STOPPED` com ordens | `BotDeletionTimingIT` registra o p95 no log | **Não:** só registrado. O teste falha só quando a resposta está errada, nunca pelo tempo [Q1] |

## Recursos

| ID | Requisito | Critério de aceite mensurável |
|---|---|---|
| NFR4.4 | A exclusão e o desfazer seguram a trava do bot só durante a própria transação e nunca esperam por ela (BR2.2). | Um teste de integração com um ciclo segurando a trava mostra o 409 `BOT_CONFLICT` em menos de 500 ms, sem esperar o `lock_timeout` de 2 s. |
| NFR4.5 | A conferência da marca nas leituras de produto é feita por chave primária ou junção pela chave do bot, nunca por varredura da tabela inteira de marcas. | O `EXPLAIN` das consultas de lista e de contagem, numa semente com 10.000 bots e 3.000 marcados, não mostra `Seq Scan` em `bot_deletion` com mais de 3.000 linhas lidas por pessoa. Fica registrado no IT, sem portão de tempo. |

## Sources

- `nfr-requirements-questions.md`, Q1 [Q1].
- `construction/u2-bot-deletion/functional-design/rules.md`: BR2.2, BR4.1, BR6.1 e BR6.2.
- `inception/requirements-analysis/requirements.md`: NFR4 (o ciclo não fica mais lento).
- Código lido: `scripts/load/pnl-by-mode.mjs` (`PNL_LIMITS`) e `scripts/load/load-test.mjs` (`U5_LIMITS`).
- `aidlc/spaces/default/memory/team.md`: Testing Posture, seção Desempenho.

## Assumptions & Open Questions

1. [assumption] A proporção de 30% de bots marcados é uma escolha deste estágio. Ela representa a lista de quem limpou os bots antigos. O NFR Design pode aumentá-la, nunca diminuí-la.
