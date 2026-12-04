# Requisitos de desempenho — U3 `u3-real-discovery`

A U3 acrescenta ao ciclo de um bot REAL em descoberta a leitura da lista de bloqueio e a exclusão dos mints bloqueados na consulta dos candidatos, com uma contagem (BR2.1, BR2.2). Ela também acrescenta a gravação do aceite à validação do rascunho e à edição da seleção (BR1.1 a BR1.4). As metas seguem a Q1 e a Q2.

## Metas de tempo

| ID | Caminho | Meta | Condição | Como é medido | Portão |
|---|---|---|---|---|---|
| NFR4.1 | Ciclo de bot REAL em descoberta | p95 do ciclo REAL em descoberta ≤ 1,2 × p95 do ciclo REAL com regra própria, com pelo menos 500 ciclos em cada grupo, como no `DISCOVERY_LIMITS` da U1 | cenário `real` com um dos 3 bots de cada carteira em descoberta e uma lista de bloqueio de 50 mints, parte deles passando no filtro | workflow manual `load-test` com `LOAD_SCENARIO=real`. A regra de comparação vem do `DISCOVERY_LIMITS` de `scripts/load/u5-discovery.mjs`. A U3 entrega a instrumentação que falta: `real.mjs` semeia o bot em descoberta e os 50 mints bloqueados; `real-stats.mjs` ganha os dois grupos e o portão da razão 1,2 com 500 ciclos; `CycleStopwatch` passa a escrever o tipo da seleção na linha do ciclo, sem mudar a série que os relatórios anteriores leem | **Sim, na implantação:** a mudança toca o REAL, então implantar na mainnet exige um run verde do `load-test` `real` do mesmo SHA [Q1] |
| NFR4.2 | Todos os alvos atuais do cenário `real` | os limites que `scripts/load/real-stats.mjs` já tem, inclusive o `CICLO-WORKER` (p95 ≤ 2.000 ms) | o mesmo cenário da NFR4.1 | workflow manual `load-test`, relatório `docs/perf/real-trading-<data>.md` | Sim, junto com a NFR4.1 [Q1] |
| NFR4.3 | Ciclo de bot PAPER e de bot REAL fora da descoberta | sem mudança: os limites atuais dos cenários `u5` e `real` | os cenários atuais | os mesmos relatórios | Sim, pelo mesmo run da implantação; a U3 não lê nada novo nesses ciclos (BR2.5) |
| NFR4.4 | Etapa 3 de `PUT /api/v1/bots/{botId}/draft` e `PUT /api/v1/bots/{botId}/selection` com o aceite | p95 ≤ 300 ms | teste de integração com PostgreSQL real (Testcontainers), 20 aquecimentos descartados e 200 medidas por rota, bot REAL em descoberta | o teste registra o p95 no log | **Não:** só registrado. O teste falha só quando a resposta está errada, nunca pelo tempo [Q1] |

## Recursos

| ID | Requisito | Critério de aceite mensurável |
|---|---|---|
| NFR4.5 | A lista de bloqueio é lida uma vez por ciclo de bot REAL em descoberta, por um método novo e só de leitura de `riskcontrol.api.RealRiskGate`. O método devolve só os mints da rede `solana`, sem motivo nem autor, e participa da transação de quem chama: a transação de leitura da U1, sob o prazo de 1 s. A leitura nunca acontece dentro da transação do ciclo nem sob a trava do bot. O `blockedTokens()` atual, do administrador, não muda. | Um teste de integração conta uma leitura da lista por ciclo e nenhuma na transação de escrita do ciclo. Chamado sem transação, o método novo falha. |
| NFR4.6 | Os mints lidos vão como um parâmetro de array para a consulta dos candidatos do `marketdata`. A exclusão e a contagem são uma única consulta, que nunca lê a tabela da lista de outro módulo e respeita o prazo de 1 s da leitura (`memetrade.discovery.selection-read-timeout`). | Um teste de integração com a lista de 1.000 mints (NFR4.7) mostra uma consulta só para candidatos e contagem. Com o prazo forçado a um valor mínimo, mostra `LISTING_UNAVAILABLE` e nenhuma compra. |
| NFR4.7 | A leitura do ciclo cabe no prazo de 1 s com até 1.000 mints bloqueados. | Um teste de integração com 1.000 mints bloqueados e a semente de candidatos do cenário registra o tempo da leitura e o `EXPLAIN` da consulta. O plano mostra o array tratado como conjunto (por exemplo, `<> ALL` ou anti-junção com `unnest`), sem repetir a varredura dos candidatos por mint. O teste não tem portão de tempo [Q2]. |

## Sources

- `nfr-requirements-questions.md`, Q1 e Q2 [Q1] [Q2].
- `construction/u3-real-discovery/functional-design/rules.md`: BR1.1 a BR1.4, BR2.1, BR2.2 e BR2.5.
- `inception/requirements-analysis/requirements.md`: NFR4 (o ciclo não fica mais lento).
- Código lido: `scripts/load/real.mjs`, `scripts/load/real-stats.mjs` (`CICLO-WORKER`) e `scripts/load/u5-discovery.mjs` (`DISCOVERY_LIMITS`).
- `aidlc/spaces/default/memory/team.md`: Testing Posture, seção Desempenho.

## Assumptions & Open Questions

1. [assumption] A lista de 50 mints no cenário é uma escolha deste estágio, para que parte dos candidatos seja de fato excluída. O NFR Design pode aumentá-la, nunca diminuí-la.
