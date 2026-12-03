# NFR Requirements U1 (u1-discovery-paper) — Perguntas

Estas perguntas fecham as metas não funcionais da descoberta no PAPER, conferidas no código atual: o ciclo lê hoje uma página de 100 tokens do scanner (`CycleMarketReader.listed`, com `Filters.none()`) e filtra em memória; o cenário de carga `u5` mede o ciclo pelo `CycleStopwatch` (`loadtest.bots.cycle`, limite de 2 s); `MarketListingQuery.Filters` só tem liquidez mínima, idade máxima, volume mínimo, holders mínimo, risco máximo e fonte; as métricas seguem nomes em `snake_case` com sufixo, como `real_own_holdings_stuck_bots`, e os alertas ficam em `infra/observability/*.yml`.

Respostas preenchidas com a opção recomendada, pela instrução permanente do responsável do projeto de seguir as recomendações; a confirmação do resumo continua com ele.

## Q1. [Desempenho] Como provamos o NFR4 (a descoberta não aumenta em mais de 20% o tempo do ciclo)?

A. O cenário de carga `u5` ganha bots em descoberta ao lado dos bots com tokens, no mesmo run com 20 usuários; o relatório compara o p95 de `loadtest.bots.cycle` dos dois grupos, e o run falha se o p95 dos bots em descoberta passar de 1,2 vez o dos bots com tokens. Um teste de integração mede também a consulta da listagem sozinha, só registrando o tempo, sem portão na CI
B. Só um teste de integração, sem mexer no cenário de carga
X. Other (please specify)

[Answer]: A

## Q2. [Desempenho/Escala] Qual universo do scanner a consulta filtrada no banco precisa aguentar, e com que meta?

A. Semente de 10.000 tokens listados (com 20% de campos `unknown` ou velhos); a consulta filtrada devolve os 10 primeiros com p95 ≤ 100 ms no teste de integração, registrado sem portão; os índices que faltarem entram por migração expand-contract
B. O universo atual de 100 tokens, sem meta própria
X. Other (please specify)

[Answer]: A

## Q3. [Confiabilidade] O que o ciclo faz quando a leitura do filtro padrão ou da listagem falha?

A. O ciclo não compra nada novo, mas continua avaliando as posições abertas para saída (`EXIT_ONLY`); grava o registro do ciclo com lista vazia e o motivo (`FILTER_UNAVAILABLE` ou `LISTING_UNAVAILABLE`), conta numa métrica e tenta de novo no ciclo seguinte; não há cache do filtro entre ciclos
B. O ciclo inteiro é pulado, inclusive a avaliação das posições
X. Other (please specify)

[Answer]: A

## Q4. [Observabilidade] Como o alerta de 24 horas sem token (NFR5) é medido sem uma série por bot?

A. O worker publica um gauge `discovery_bots_without_selection_24h` (quantos bots `ACTIVE` em descoberta não tiveram nenhum token selecionado nas últimas 24 horas, calculado dos registros de ciclo), e a regra de alerta dispara quando ele fica acima de 0 por 30 minutos; as métricas por ciclo levam só o rótulo `mode`, nunca o id do bot, no padrão de `real_own_holdings_stuck_bots`
B. Uma série por bot com o id no rótulo
X. Other (please specify)

[Answer]: A

## Q5. [Segurança] Que garantias valem para as rotas novas da seleção?

A. Tenant sempre do contexto de autenticação; bot de outra conta responde 404 sem dado; a troca de seleção (`PUT /selection` e a seleção no `PUT /draft`) gera um evento de auditoria `BOT_SELECTION_CHANGED` com o tipo antigo e o novo, sem dado pessoal; `GET /discovery/default-filter` exige login de usuário; os valores do filtro e das regras são validados no servidor (não negativos, no máximo 5 regras)
B. As mesmas garantias, sem o evento de auditoria
X. Other (please specify)

[Answer]: A

## Q6. [Confiabilidade] Qual filtro manda quando a consulta no banco e a conferência no domínio discordam (ponto aberto da revisão do Functional Design)?

A. O filtro do banco só reduz o volume lido; a conferência no `decision` (BR2.1, BR2.3) é a que decide. Um token que o banco devolveu e o domínio recusou fica de fora, é registrado como erro e conta em `discovery_filter_mismatch`; `MarketListingQuery.Filters` ganha idade mínima, os operadores nos cinco campos e a exclusão de `unknown`, velho e sem avaliação, declarado como mudança do `marketdata.api`
B. O banco decide e o domínio não confere de novo
X. Other (please specify)

[Answer]: A

## Consolidated Summary Confirmation

- O cenário de carga `u5` ganha bots em descoberta; o run falha se o p95 do ciclo deles passar de 1,2 vez o dos bots com tokens; a consulta da listagem é medida num teste de integração, sem portão na CI (Q1)
- A consulta filtrada aguenta 10.000 tokens (20% `unknown` ou velhos) com p95 ≤ 100 ms, registrado sem portão; índices novos por migração expand-contract (Q2)
- Falha na leitura do filtro ou da listagem: nenhuma compra nova, posições abertas seguem avaliadas para saída, registro do ciclo vazio com o motivo, métrica e nova tentativa no ciclo seguinte, sem cache (Q3)
- Alerta de 24 horas sem token pelo gauge `discovery_bots_without_selection_24h`, disparando acima de 0 por 30 minutos; métricas só com o rótulo `mode`, nunca o id do bot (Q4)
- Rotas da seleção: tenant do contexto, 404 para bot de outra conta, auditoria `BOT_SELECTION_CHANGED` sem dado pessoal, filtro padrão só com login, validação no servidor (Q5)
- O banco só reduz o volume lido; a conferência no `decision` decide, a divergência é registrada e contada em `discovery_filter_mismatch`; `MarketListingQuery.Filters` ganha idade mínima, operadores nos cinco campos e a exclusão de `unknown`, velho e sem avaliação, declarado como mudança do `marketdata.api` (Q6)

Does this all look correct before I generate the artifact?

- Looks correct
- Request changes

[Answer]: Looks correct
