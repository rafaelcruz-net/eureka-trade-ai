# Desenho de observabilidade — U2 `u2-scanner-painel`

Base: `construction/u2-scanner-painel/nfr-requirements/observability-requirements.md` (NFR5.10, NFR5.11, NFR6.8, NFR8.13 e a tabela do relatório), `nfr-requirements-questions.md` (Q2 com A: nenhuma métrica nem alerta novo), `performance-requirements.md` (NFR5.3 a NFR5.6), `functional-design/rules.md` (BR7.1, BR7.2) e o código de hoje (`application.yml` com o histograma de `http.server.requests`, `application-loadtest.yml` com os SLOs, `ScannerMetrics.java`, `ScannerController.java`, `ScannerRateLimitFilter.java`, `ProblemDetailsHandler.java`, `CorrelationIdFilter.java`, `scripts/load/charts.mjs`, `infra/observability/`) [desc] [scope].

A U2 não cria métrica, alerta, painel, rótulo nem log novo [Q2]. A produção vê a busca pela métrica HTTP de hoje; a medida fina fica no relatório do cenário `charts`. O desenho garante que o termo nunca vira rótulo nem linha de log.

## Sources

- [desc] Initial description: "Deixar os apps apps/web e apps/admin exatamente iguais ao protótipo do canvas da reestilização v2 (docs/design/reestilizacao-v2/canvas/*.dc.html): fontes, textos, links, layouts e a tela de login (painel de apresentação), inclusive os textos que os specs e os testes Jest leem, que mudam junto com os testes. Ponto de partida: a comparação em docs/design/reestilizacao-v2/comparacao-app-canvas-2026-12-13.md. O que o protótipo mostra e o produto não tem (busca de token, Criar bot PAPER com este token, intervalo de 5 min, a frase Ao entrar você aceita os Termos) vira pergunta do plano."
- [scope] Workflow-selected scope: `mvp`.

## Métricas em produção

| Sinal | Origem | Rótulos | O que mostra |
|---|---|---|---|
| `http.server.requests` (histograma ligado) | Spring MVC + Micrometer de hoje | `uri="/api/v1/scanner/tokens"` (modelo da rota, sem a query), `status`, `method`, `outcome` | latência e códigos da lista com e sem busca, juntas; 400 das recusas; 429 do limitador; 503 |
| `scanner.trend.reads{result="rate_limited"}` | `ScannerMetrics` de hoje | sem mudança | 429 na tendência |
| `scanner_excluded_by_unknown` (`DistributionSummary` do `ScannerController`, via `excluded.record`) | de hoje | sem mudança | só quando um dos seis filtros está ativo; a busca sozinha não é filtro (`Filters.anyActive()` não muda) |

| Requisito | Desenho | Controle |
|---|---|---|
| NFR5.10 | Nenhum `meters.counter`, `Timer` nem `Gauge` novo; o controlador não acrescenta rótulo. O modelo da rota vem do `HandlerMapping`, então a query (com `search`) nunca entra no `uri`. Lista com e sem busca não se separam em produção; a separação existe só no relatório de carga. | revisão do diff; `/actuator/prometheus` no ambiente local depois de uma busca: nenhuma série com o termo |
| NFR5.11 | Nenhum arquivo de `infra/observability/` muda; nenhum alarme nem painel do CloudWatch muda. Um p95 perto de 1 s no relatório vira proposta de alerta ao fundador, noutro intent. | `promtool check rules` sem diff; diff da Unit |
| NFR6.8 | `ScannerRateLimitFilter` sem mudança: o 429 aparece em `http.server.requests{status="429"}`; sem contagem no corpo nem log por pedido. | `ScannerRateLimitFilterTest` sem mudança |

## Logs (NFR8.13)

| Caso | O que vai ao log | O que nunca vai |
|---|---|---|
| 400 da busca | nada por pedido (o `handleApi` responde sem registrar uma linha por recusa de validação) | o valor de `search` |
| 503 por banco ou pool | `log.error("Database unavailable: {}", <nome simples da exceção>)` do `ProblemDetailsHandler`, com o `correlationId` do MDC (`CorrelationIdFilter`) | SQL, termo, stack trace na resposta |
| erro inesperado | `log.error("Unexpected error: {}", <nome da classe>)` de hoje, com o `correlationId` | SQL, termo |

| Requisito | Desenho | Controle |
|---|---|---|
| NFR8.13 | O parser e o controlador não ganham linha de log. A mensagem do `FieldViolation` de `search` é fixa. As linhas de erro de hoje levam o `correlationId` e só o nome da exceção. | teste do controlador (o corpo do 400 sem o valor); revisão do diff (nenhum `log.` novo no parser, no controlador, no `JdbcMarketListingQuery`) |

## Relatório do cenário de carga

Campos do `load-test-report.json` e do Markdown do `charts`, definidos em `performance-design.md` (seção "Relatório"):

| Campo | Conteúdo | Portão |
|---|---|---|
| `scanner.listPlain` | count, p50, p95, p99 (s) | p95 até 1 s |
| `scanner.universe` | `matched` da sonda sem busca antes da medida (o universo do run) | medida inválida abaixo de 5 100 |
| `scanner.probe` | `matched` da sonda de `CH` e de `PR` antes da medida | medida inválida com `CH` abaixo de 100 ou `PR` abaixo de 5 000 |
| `scanner.listSearch` | count, p50, p95, p99, com `CH` e `PR` dentro | p95 até 1 s |
| `scanner.listCh` | count, p50, p95, p99 das leituras com o prefixo de controle `CH` | p95 até 1 s; ao menos uma leitura |
| `scanner.listBroad` | count, p50, p95, p99 das leituras com o prefixo largo `PR` (pior caso da busca) | p95 até 1 s; ao menos uma leitura |
| `scanner.matchedMin` | menor `matched` medido de `CH` e de `PR` | medida inválida abaixo de 100 e de 5 000 |
| `scanner.invalidMeasure` | motivo da medida inválida, ou `null` | run vermelho quando não é `null` |
| `scanner.dashboard` | count, p50, p95, p99 da leitura `limit=4` | p95 até 1 s |
| `scanner.crossings` | `prefixPlain`, `prefixLiquidity`, `mintPlain`, `mintLiquidity` | cada um maior que 0 |
| `scanner.terms` | prefixo e mint tirados da primeira página, total casado de cada um | sem portão |
| `scanner.trend` | como hoje | p95 até 1 s; 100 itens |
| `maxMemoryMb` | pico de `api` e `worker` | abaixo de 900 MB |
| `gc` | pausas, soma, maior pausa, maior heap em uso da `api` | sem portão |

Nos níveis de SLO do perfil `loadtest` (`application-loadtest.yml`, de 250 ms a 1 s), o `/actuator/prometheus` da `api` continua disponível durante o run, como hoje, para conferência manual; o portão é o tempo medido pelo cliente.

## Assumptions & Open Questions

None.
