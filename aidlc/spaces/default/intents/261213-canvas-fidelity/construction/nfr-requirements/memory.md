<!-- INVARIANT: examples are single-line HTML comments so a fresh template parses to total=0 (MEMORY_EMPTY). Do NOT un-comment or split across lines. t100 guards this. -->
> This file is kept up to date automatically while the stage runs. Add observations at the review step, not by editing here directly.

## Interpretations
<!-- example: 2026-05-29T10:14:32Z — chose REST over GraphQL; the consuming team only needs CRUD, revisit if subscriptions land -->
- 2026-12-14T19:23:24Z — u2-scanner-painel: reaproveitei os IDs que requirements.md já define (NFR1.1, NFR1.3, NFR5.1, NFR5.2) e numerei os novos depois deles, seguindo o achado R-04 da revisão da U1; os de B1 (NFR1.2, NFR4.1, NFR4.2, NFR10.1 a NFR10.3) ficam na nota do traceability.json.
- 2026-12-14T19:23:24Z — u2-scanner-painel: o traceability.json segue o formato do estágio e da U1 (alvo = IDs NFRx.y) e ganhou o campo note com o arquivo de cada ID, em vez de um arquivo de código por alvo, que é o formato da geração de código.
- 2026-12-14T19:23:24Z — u2-scanner-painel: os requisitos de falha parcial do cartão Do scanner ficaram em NFR6.x, porque a leitura do cartão é a do grupo scanner do limitador (BR5.8 cita NFR6).
- 2026-12-14T19:34:00Z — u2-scanner-painel (reparação da revisão 1, R-05): li o código e mantive a lista com busca nos limites de hoje (NFR8.15): `JdbcMarketListingQuery.list` sem `statement_timeout`, HikariCP com 20 conexões e `connection-timeout` de 2 s, `CannotGetJdbcConnectionException` e `QueryTimeoutException` viram `503 SERVICE_UNAVAILABLE` no `ProblemDetailsHandler`; o `statement_timeout` no padrão do `trend-read-timeout` fica como opção para o fundador se o portão de carga não passar.
- 2026-12-14T19:34:00Z — u2-scanner-painel (reparação da revisão 1, R-04): o pior caso `CH` é lido na primeira leitura com prefixo medida de cada pessoa, com p95 à parte e portão de 1 s, em vez de só registrar o total casado.

## Deviations
<!-- example: 2026-05-29T10:14:32Z — skipped the optional caching layer the stage prose suggested; the dataset is small enough that it adds risk -->
- 2026-12-14T19:23:24Z — u2-scanner-painel: o NFR5.1 de requirements.md pede o load-test-charts.test.mjs verde na CI, mas nenhum job do ci.yml roda os testes de scripts/load/; o NFR5.1 da Unit passou a node --test antes do push, com proposta de passo no ci.yml para o fundador (Q4, resposta A).
- 2026-12-14T19:34:00Z — u2-scanner-painel: pela Q3 (B, decisão do fundador de 2026-12-14, "Tirar search da URL"), o termo da busca sai do endereço da página e do histórico (NFR8.14), desvio do FR7.5 e da AC2.1.4; o pedido à API continua com `?search=`, e o rastro no log do balanceador (90 dias) ficou como risco aceito na tabela de ameaças. A premissa da Q3 foi corrigida antes da decisão: uma chave de 32 bytes em Base58 (43 ou 44 caracteres) é indistinguível de um mint.
- 2026-12-14T19:34:00Z — u2-scanner-painel (revisão 1, R-03): o NFR5.1 registra que relaxa o "verde na CI" do NFR5.1 de requirements.md e da BR7.3; o `node --test` antes do push vale só como prova local até o fundador aplicar o passo do `ci.yml`.
- 2026-12-14T20:02:53Z — u2-scanner-painel (revisão 1 do desenho NFR, R-01 e R-04): o parágrafo de metas do NFR5, o NFR5.6, a nota de duração do NFR5.5, o universo de scalability-requirements.md, o índice de tech-stack-decisions.md e o NFR8.15 deixam a premissa "CH é o pior caso" e os "100 CHRT" como universo do run: CH vira controle (com a semente dos CHRT em `market_observation`), PR o pior caso da busca, a sonda do universo (mais de 5 100) dá medida inválida, e `DURATION_S` abaixo de 270 s é recusado.
- 2026-12-14T20:02:53Z — u2-scanner-painel (revisão 1 do desenho NFR, R-05): o NFR6.6 passa a dizer que, com a leitura do cartão ainda em voo aos 5 s, o fallback lê `limit=1` na hora, e o aviso das fontes continua em 5 s no total.

## Tradeoffs
<!-- example: 2026-05-29T10:14:32Z — picked TDD over BDD this run; the team is unit-first and the domain is well-understood -->
- 2026-12-14T19:23:24Z — u2-scanner-painel: sem métrica nem alerta novos para a busca (Q2, A); a http.server.requests de hoje mede a rota pelo modelo de URI e o relatório de carga separa os três p95.
- 2026-12-14T19:23:24Z — u2-scanner-painel: sem teto numérico de bundle (Q1, A); o controle é estrutural (sem pacote nem fonte nova).
- 2026-12-14T19:34:00Z — u2-scanner-painel (revisão 1, R-01): `minLiquidity` alterna dentro de cada tipo pela paridade de `floor(n / 4)` (tabela de 0 a 15 no NFR5.5), e um cruzamento sem leitura medida deixa o run vermelho; a regra anterior, por `floor(n / 2)`, nunca cruzava prefixo com o filtro nem mint sem ele.

## Open questions
<!-- example: 2026-05-29T10:14:32Z — confirm the retention window with compliance before the next stage hardens the schema -->
- 2026-12-14T19:23:24Z — u2-scanner-painel: Q3 (segurança) em branco com o fundador: um texto Base58 de 32 a 44 caracteres colado por engano passa como mint e fica no endereço da página e no log de acesso do ALB (alb.tf, 90 dias); a recomendação é aceitar o risco e registrá-lo.
- 2026-12-14T19:34:00Z — u2-scanner-painel: a Q3 deixou de estar em aberto (B, decisão do fundador); mascarar a query no log de acesso do balanceador (opção C) fica fora deste intent.
