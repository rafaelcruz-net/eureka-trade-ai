# Requisitos de confiabilidade — U2 `u2-scanner-painel`

Base: `nfr-requirements-questions.md` desta pasta (Q1, Q2 e Q4 com A) [Q1] [Q2] [Q4], `inception/requirements-analysis/requirements.md` (NFR6, NFR8), `construction/u2-scanner-painel/functional-design/rules.md` (BR2.5 a BR2.7, BR3.5, BR4.1, BR4.2, BR5.3, BR5.8), `functional-spec.md` (F2, F4 e os diagramas de estado), `inception/contract-design/contract-summary.md` (C1: 400, 429 e 503) o código de hoje conferido na revisão 1 (`JdbcMarketListingQuery.list`, `application.yml` com o HikariCP e o `trend-read-timeout`, `ProblemDetailsHandler`, `JdbcPriceHistoryQuery` e `apps/web/src/lib/api/client.ts`) e `team.md` (Code Style: "Erros da API", "Sem falha silenciosa", "`unknown` como tipo explícito"; Deployment: "Estratégia" e "Rollback") [desc] [scope].

A U2 não implanta nada e não traz meta nova de disponibilidade: quando o código for publicado, valem a atualização rolling no ECS, o circuit breaker com volta automática, o smoke e a janela de observação de hoje (`team.md`, Deployment). Como a U2 não cria tabela nem migração, o rollback volta só a imagem. Os requisitos abaixo tratam das falhas parciais que a busca e o cartão "Do scanner" criam e dos estados `unknown`.

## Sources

- [desc] Initial description: "Deixar os apps apps/web e apps/admin exatamente iguais ao protótipo do canvas da reestilização v2 (docs/design/reestilizacao-v2/canvas/*.dc.html): fontes, textos, links, layouts e a tela de login (painel de apresentação), inclusive os textos que os specs e os testes Jest leem, que mudam junto com os testes. Ponto de partida: a comparação em docs/design/reestilizacao-v2/comparacao-app-canvas-2026-12-13.md. O que o protótipo mostra e o produto não tem (busca de token, Criar bot PAPER com este token, intervalo de 5 min, a frase Ao entrar você aceita os Termos) vira pergunta do plano."
- [scope] Workflow-selected scope: `mvp`.
- [Q1], [Q2] e [Q4]: as perguntas de `nfr-requirements-questions.md`, nesta pasta.

## Erros da lista com busca (NFR8, NFR6)

| ID | Requisito | Como é conferido |
|---|---|---|
| NFR8.10 | Na tela do scanner: um 400 com `search` na lista de campos não é repetido e mostra abaixo do campo a mensagem de formato do catálogo, nunca o texto do servidor; um 503 `SOURCE_UNAVAILABLE` mostra o estado de fonte indisponível de hoje; uma falha de rede mostra o erro de hoje com "Tentar de novo". Nenhum erro é engolido em silêncio (BR2.7; C1). | testes Jest de erros da `ScannerScreen` (400, 503, rede) |
| NFR6.4 | Um 429 na lista respeita o `Retry-After`, como hoje: o app não repete antes do prazo nem em laço (BR2.7; C1). | teste Jest com 429 e `Retry-After` |
| NFR8.15 | Consulta lenta e pool cheio (revisão 1, R-05): a lista com busca usa os limites de hoje, sem `statement_timeout` próprio, e a U2 não cria propriedade de configuração nova. Conferido no código: `JdbcMarketListingQuery.list` roda em `@Transactional(readOnly = true)` sem `set local statement_timeout` (ao contrário de `JdbcPriceHistoryQuery`, da tendência, que usa `memetrade.marketdata.trend-read-timeout`, 2 s, no `application.yml`); o pool do HikariCP tem `maximum-pool-size` 20 (`DB_POOL_MAX_SIZE`) e `connection-timeout: 2000`. Com o pool cheio, o pedido espera até 2 s por uma conexão e a `CannotGetJdbcConnectionException` vira `503 SERVICE_UNAVAILABLE` ("Service temporarily unavailable.") no `ProblemDetailsHandler`, que trata do mesmo jeito `DataAccessResourceFailureException`, `QueryTimeoutException` e `TransientDataAccessException`; nenhum stack trace nem SQL vai à resposta, e o log registra só o nome da exceção, nunca o termo. No app, o cliente (`client.ts`) corta o pedido em 10 s e repete um GET até 2 vezes, só em 503 ou tempo esgotado, com espera crescente; depois disso, a tela mostra o erro de hoje com "Tentar de novo", distinto do 503 `SOURCE_UNAVAILABLE` (fontes indisponíveis) e do erro do campo (400). Uma consulta lenta não é cortada pelo banco: a guarda é o portão de carga (NFR5.3, com a lista sem busca sobre o universo do run e o prefixo largo `PR` do NFR5.6; correção da revisão 1 do desenho NFR, R-01) e, se ele não passar, a decisão volta ao fundador com os números (NFR5.2), com um `statement_timeout` da lista no padrão do `trend-read-timeout` entre as opções. | revisão do código (`JdbcMarketListingQuery.list` sem `statement_timeout` novo e `application.yml` sem propriedade nova); `ProblemDetailsHandlerTest` de hoje (`CannotGetJdbcConnectionException` dá 503), sem mudança; teste Jest da `ScannerScreen` com 503 sem `sources` mostrando o erro com "Tentar de novo" e sem o estado de fonte indisponível; o p95 do run de carga |
| NFR8.11 | Durante a carga da lista, a região da tabela mantém o lugar e o detalhe continua com o último token escolhido; uma busca sem resultado devolve o detalhe a "Escolha um token na lista." sem chamada nenhuma; trocar de token descarta a resposta da avaliação antiga. Uma falha da avaliação ou da série de preço do detalhe mostra os estados de hoje (`assessment-error`, `assessment-not-found`) sem derrubar a lista (BR2.5, BR2.6, BR4.1, BR4.2). | testes Jest da tela e do detalhe |

## Cartão "Do scanner" e o fallback das fontes (NFR6)

| ID | Requisito | Como é conferido |
|---|---|---|
| NFR6.5 | Um 429 na leitura do cartão mostra o `CardError` do cartão com "Tentar de novo"; o fallback das fontes não faz uma segunda leitura imediata no mesmo balde e dá `SOURCES_FAILED`; os cartões por modo, o gráfico e "Seus bots" continuam (BR5.3, BR5.8). | caso novo no `dashboard-state.test.ts` e teste Jest do painel com 429 |
| NFR6.6 | Uma falha da leitura do cartão por outro motivo (500, rede) mostra o `CardError` do cartão; o fallback das fontes faz a própria leitura com `limit=1`, como hoje, e uma falha dela dá `SOURCES_FAILED`. Um 503 `SOURCE_UNAVAILABLE` dá as fontes do erro, como hoje. Um 401 segue o fluxo de sessão expirada de hoje. Se a leitura do cartão ainda está em voo quando o prazo de 5 s do fallback vence, o fallback não espera: faz a própria leitura com `limit=1` na hora, como hoje, e o aviso das fontes continua saindo em 5 s no total (correção da revisão 1 do desenho NFR, R-05). No máximo duas leituras da lista por abertura (BR5.8). | casos do `dashboard-state.test.ts` (cartão 200, 500, 503 e ainda pendente) e teste Jest do painel (cartão pendente: chamada `limit: 1` aos 5 000 ms) |
| NFR6.7 | No cartão, um preço ou uma variação de 24 h com status `UNKNOWN` mostra "desconhecido" no selo neutro com `data-status="UNKNOWN"` só naquela célula, nunca zero, e o resto da linha e do cartão continua; a fonte da linha é a do preço, ou "desconhecido" quando o preço é `UNKNOWN`; lista vazia mostra o texto de vazio do catálogo. O cartão não lê a tendência, então não existe falha parcial entre lista e tendência (BR5.3; `project.md`, Mandated). | testes Jest do cartão (preço e variação `UNKNOWN`, vazio, erro e "Tentar de novo", nenhuma chamada de `getScannerTrends`) |

## Estados `unknown` na lista e no detalhe (NFR8)

| ID | Requisito | Como é conferido |
|---|---|---|
| NFR8.12 | Toda célula da tabela e todo campo do detalhe com dado ausente mostram "desconhecido" no selo neutro e mantêm `data-status="UNKNOWN"`, nunca um zero; a liquidez informada como 0 continua `KNOWN` e mostra 0. Carregando, erro e `unknown` são estados visíveis distintos (BR3.5, BR4.2; `team.md`, "`unknown` como tipo explícito"). | testes Jest das células e do detalhe; smoke da U1 do MVP e fatia (Holders `UNKNOWN` no detalhe, pela Q2 do desenho funcional) |

## Assumptions & Open Questions

None.
