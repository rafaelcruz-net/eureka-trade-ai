# Requisitos de desempenho — U4 `u4-real-close-delete`

## Metas de tempo

As metas são medidas sem portão de tempo, como nas outras Units [Q2]. O portão para implantar é o run verde do `load-test` `real` do mesmo SHA, porque a U4 toca o REAL.

| ID | O que se mede | Meta | Como se mede |
|---|---|---|---|
| NFR4.1 | `POST /position-close-requests` de bot REAL | p95 ≤ 1 s | `RealCloseRequestTimingIT`, com o pool de blocos do P&L livre antes de medir; o cenário `real` registra o mesmo valor |
| NFR4.2 | `DELETE /bots/{botId}` de bot REAL parado sem posição | p95 ≤ 1 s | mesmo IT e cenário `real` |
| NFR4.3 | Leitura das posições do bot na API (`RealBotHoldings`) | orçamento de 1 s; acima disso, `Unavailable` (503) | teste de integração com o orçamento estourado, que confere o 503 sem gravação |
| NFR4.4 | Pedido com 10 tokens, sem espera, no validador local | termina em até 15 min | IT de ponta a ponta do job, com o relógio do job controlado; o cenário `real` registra o tempo de cada pedido |
| NFR4.5 | Ciclo do worker dos bots REAL ativos | sem piora acima dos limites atuais do cenário `real` | o cenário `real` compara com o run anterior; o job de encerramento roda separado do ciclo |

## Recursos

- **NFR4.6** O job de encerramento é um método `@Scheduled` novo no worker, separado do ciclo dos bots.
  - **Passagem:** roda a cada 5 s e trata no máximo 50 pedidos abertos.
  - **Trava entre instâncias:** trava de linha com `SKIP LOCKED` por pedido.
  - **Conexão:** não segura conexão enquanto espera a cotação ou a assinatura, que ficam no caminho atual da ordem.
  - **Pool do agendador:** sobe de 30 para 31 threads. A faixa do `RuntimeSettingsGuard` e o `RuntimeSettingsGuardWorkerCountTest` são atualizados na mesma Unit, e o pool do banco do worker continua na faixa atual.

  Com passagem de 5 s, a espera de 10 minutos (NFR4.13) e os 15 minutos de um pedido com 10 tokens (NFR4.4) são verificáveis com o relógio injetável.
- **NFR4.17** O limite do intent para o ciclo (no máximo 20% de aumento, NFR4 do intent) é da descoberta (U1 e U3). A U4 não muda o ciclo, e o cenário `real` confere que os limites atuais continuam.
- **NFR4.7** A leitura das posições na API usa transação própria só de leitura, fora da transação do comando. Ela nunca segura a trava do bot enquanto lê.
- **NFR4.8** As consultas novas usam índices:
  - pedido aberto por bot;
  - itens por pedido;
  - ordem em andamento por bot (o índice da 0019 já existe).

  `RealCloseRequestPlanIT` confere o plano com 10.000 pedidos, sem portão de tempo.

## Sources

- **Perguntas:** `nfr-requirements-questions.md` (Q2, Q4).
- **Desenho funcional:** `functional-design/rules.md` (BR1.7, BR1.8, BR2.1) e `functional-spec.md` (F1, F2, F4).
- **Requisitos:** `inception/requirements-analysis/requirements.md` (NFR4).
- **Regras do time:** `team.md` (Desempenho) e `project.md` (pausas do GC no relatório de carga).

## Assumptions & Open Questions

1. [assumption] O tempo de uma venda no validador local é o das vendas REAL atuais do cenário `real`. Os 15 minutos para 10 tokens incluem as vendas feitas uma de cada vez (BR1.8).
