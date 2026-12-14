# Requisitos de observabilidade — U2 `u2-scanner-painel`

Base: `nfr-requirements-questions.md` desta pasta (Q1, Q2 e Q4 com A) [Q1] [Q2] [Q4], `inception/requirements-analysis/requirements.md` (NFR5, NFR6, NFR8), `construction/u2-scanner-painel/functional-design/rules.md` (BR7.1, BR7.2), o código de hoje (`application.yml` com o histograma de `http.server.requests`, `application-loadtest.yml` com os SLOs de 250 ms a 1 s, `ScannerMetrics.java`, `ScannerRateLimitFilter.java`, `scripts/load/charts.mjs` com a seção "Memória, GC e heap"), `infra/observability/` e `project.md` (GC e heap nos relatórios de carga; CloudWatch Agent a cada 120 s) [desc] [scope].

A busca não cria job, fila, recurso nem processo novo, e a fase de operação fica fora do escopo `mvp`. Por isso a U2 não acrescenta métrica nem alerta [Q2]: a medida fina fica no relatório do cenário de carga, e a produção vê a rota pela métrica HTTP de hoje.

## Sources

- [desc] Initial description: "Deixar os apps apps/web e apps/admin exatamente iguais ao protótipo do canvas da reestilização v2 (docs/design/reestilizacao-v2/canvas/*.dc.html): fontes, textos, links, layouts e a tela de login (painel de apresentação), inclusive os textos que os specs e os testes Jest leem, que mudam junto com os testes. Ponto de partida: a comparação em docs/design/reestilizacao-v2/comparacao-app-canvas-2026-12-13.md. O que o protótipo mostra e o produto não tem (busca de token, Criar bot PAPER com este token, intervalo de 5 min, a frase Ao entrar você aceita os Termos) vira pergunta do plano."
- [scope] Workflow-selected scope: `mvp`.
- [Q1], [Q2] e [Q4]: as perguntas de `nfr-requirements-questions.md`, nesta pasta.

## Relatório do cenário de carga

O relatório do `charts` (`load-test-report.json` e o resumo em Markdown) passa a trazer os campos abaixo. Os campos e as metas estão definidos no NFR5.3 a NFR5.6 de `performance-requirements.md`; aqui fica o que o relatório mostra.

| Campo | Conteúdo | Portão |
|---|---|---|
| Lista sem busca | leituras, p50, p95 e p99 em segundos | p95 até 1 s |
| Lista com prefixo e com mint, juntas | leituras, p50, p95 e p99, mais a contagem com e sem `minLiquidity` | p95 até 1 s |
| Leitura do painel (`limit=4`) | leituras, p50, p95 e p99 | p95 até 1 s |
| Termos usados | o prefixo e o mint tirados da primeira página, e o total que cada um casou | sem portão |
| Memória por contêiner | pico em MB da `api` e do `worker` | abaixo de 900 MB |
| GC e heap da `api` | pausas, soma das pausas, maior pausa e maior heap em uso | sem portão |

## Requisitos

| ID | Requisito | Como é conferido |
|---|---|---|
| NFR5.10 | Em produção, a latência e os códigos da lista com e sem busca aparecem na métrica `http.server.requests` de hoje (histograma ligado), pelo rótulo `uri` no modelo `/api/v1/scanner/tokens` e pelo rótulo `status`; nenhuma métrica nova é criada, e o termo, o mint, a lista pedida e a conta nunca viram rótulo [Q2]. Os contadores de hoje do `ScannerMetrics` (`scanner.trend.reads`, `scanner.change24h`, `scanner.trend.directions`, `charts.price.reads`) não mudam. | revisão do código (nenhum `meters.counter` ou `Timer` novo com o termo) e `/actuator/prometheus` no ambiente local |
| NFR5.11 | Nenhuma regra de alerta nova nem mudada em `infra/observability/`; os alertas e o painel do CloudWatch de hoje não mudam [Q2]. Se o run de carga mostrar um p95 perto de 1 s, a proposta de alerta volta ao fundador com os números, na fase de operação de outro intent. | `promtool check rules` sem diff em `infra/observability/` |
| NFR6.8 | Os 429 do grupo `scanner` continuam visíveis pela `http.server.requests` com `status="429"` e, na tendência, pelo `scanner.trend.reads{result="rate_limited"}` de hoje; o filtro não muda a sua forma de registrar (sem contagem no corpo nem no log por pedido). | `ScannerRateLimitFilterTest` sem mudança |
| NFR8.13 | As recusas da busca (400) aparecem pela `http.server.requests` com `status="400"`; nenhum log por pedido grava o valor de `search` (NFR15.3); um erro técnico na consulta é registrado com o `correlationId`, sem SQL nem o termo, como os erros de hoje (`team.md`, "Erros da API"). | revisão do código do parser, do controlador e do tratador de erros |

## Assumptions & Open Questions

None.
