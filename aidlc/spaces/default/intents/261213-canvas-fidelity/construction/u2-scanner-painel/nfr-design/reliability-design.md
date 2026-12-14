# Desenho de confiabilidade — U2 `u2-scanner-painel`

Base: `construction/u2-scanner-painel/nfr-requirements/reliability-requirements.md` (NFR6.4 a NFR6.7, NFR8.10 a NFR8.12, NFR8.15), `functional-design/functional-spec.md` (F2, F4 e os diagramas de estado), `rules.md` (BR2.5 a BR2.7, BR3.5, BR4.1, BR4.2, BR5.3, BR5.8), `inception/contract-design/contract-summary.md` (C1: 400, 429 e 503), `nfr-design-questions.md` desta pasta (Q1 com A) e o código de hoje (`JdbcMarketListingQuery.list`, `application.yml`, `ProblemDetailsHandler.java`, `apps/web/src/lib/api/client.ts`, `ScannerScreen.tsx`, `dashboard-loader.ts`, `DashboardProvider.tsx`, `concurrency.ts`) [desc] [scope].

A U2 não muda a implantação nem a disponibilidade: valem a atualização rolling no ECS, o circuit breaker com volta automática, o smoke e a janela de observação de hoje; sem migração, o rollback volta só a imagem. O desenho trata de três coisas: cada erro da lista vira um estado visível distinto e nunca é repetido fora das regras; o painel faz uma leitura e a reaproveita sem duplicar tráfego; um dado ausente nunca vira zero.

## Sources

- [desc] Initial description: "Deixar os apps apps/web e apps/admin exatamente iguais ao protótipo do canvas da reestilização v2 (docs/design/reestilizacao-v2/canvas/*.dc.html): fontes, textos, links, layouts e a tela de login (painel de apresentação), inclusive os textos que os specs e os testes Jest leem, que mudam junto com os testes. Ponto de partida: a comparação em docs/design/reestilizacao-v2/comparacao-app-canvas-2026-12-13.md. O que o protótipo mostra e o produto não tem (busca de token, Criar bot PAPER com este token, intervalo de 5 min, a frase Ao entrar você aceita os Termos) vira pergunta do plano."
- [scope] Workflow-selected scope: `mvp`.

## Repetição e tempo, por camada

| Camada | Tempo | Repetição | Fonte |
|---|---|---|---|
| Banco (lista) | sem `statement_timeout` próprio (como hoje) | nenhuma | `JdbcMarketListingQuery.list` |
| Pool | espera até 2 s por conexão; depois, `CannotGetJdbcConnectionException` → `503 SERVICE_UNAVAILABLE` | nenhuma | `application.yml`, `ProblemDetailsHandler` |
| Cliente web (`client.ts`) | corta em 10 s | GET: até 2 repetições, com espera crescente, só em 503 ou tempo esgotado; nunca 400 nem 429 | `createApiClient` |
| Tela do scanner | releitura silenciosa a cada 15 s | nenhuma repetição de falha; depois de um 429, a releitura espera o prazo (Q1) | `ScannerScreen` |
| Painel | uma leitura por abertura | só "Tentar de novo" da pessoa | loader do painel |

## Erros da lista com busca (NFR8.10, NFR6.4, NFR8.15)

O `catch` do `fetchPage` da `ScannerScreen` passa a tratar os casos nesta ordem; nenhum termina em silêncio.

| Resposta | Estado da tela | Requisito |
|---|---|---|
| 401 | `expire()`, fluxo de sessão expirada de hoje | — |
| 503 `SOURCE_UNAVAILABLE` | `allFailed` com as fontes, como hoje | NFR8.10 |
| 400 com `search` em `fields` | erro do campo "Buscar token" com o texto do catálogo (`messages.scanner.search.invalid`), nunca o texto do servidor; `load` vai a `invalid`; nada é repetido | NFR8.10 |
| 400 com outros campos | os erros de campo de hoje (`text.filters.rejected`) | — |
| 429 | erro de hoje com "Tentar de novo"; a tela guarda `rateLimitedUntil = agora + retryAfterSeconds` (60 s sem o cabeçalho), e a releitura silenciosa pula as voltas até lá; as ações da pessoa continuam (Q1) | NFR6.4 |
| 503 sem `sources` ou tempo esgotado (depois das repetições do cliente) | erro de hoje com "Tentar de novo", distinto de `allFailed` e do erro do campo | NFR8.15 |
| rede | erro de hoje com "Tentar de novo" | NFR8.10 |

| Requisito | Desenho | Controle |
|---|---|---|
| NFR8.10 | Tabela acima. **Onde fica o erro do campo `search` (correção da revisão 1 do desenho, R-03):** conferido no código, a `ScannerScreen` guarda os erros do servidor em `FieldErrors = Partial<Record<keyof ScannerFilters, string>>` (cerca da linha 43) e o ramo do 400 escreve `errors[field.field as keyof ScannerFilters]` (cerca da linha 129); `search` não é chave de `ScannerFilters`, e o termo também não mora no `FilterState` (NFR8.14). Por isso o erro do campo fica num **estado próprio**, ao lado do estado do termo: `const [searchError, setSearchError] = useState<string \| null>(null)`. O tipo `FieldErrors` não muda. No ramo do 400, a tela separa `failure.fields`: um item com `field === 'search'` dá `setSearchError(text.search.invalid)` (o texto do catálogo, nunca a mensagem do servidor); os demais seguem para `FieldErrors` como hoje, e só os que são de `FILTER_NAMES` (um nome desconhecido não vira chave); `load` vai a `invalid` nos dois casos. `searchError` é limpo quando uma leitura volta 200 (onde hoje se chama `setServerErrors({})`) e a cada novo envio. O `ScannerFiltersForm` recebe a propriedade nova `searchError: string \| null` e a mostra junto com o erro local de `validateSearch` (o local vale primeiro, como `shown = { ...serverErrors, ...errors }` faz hoje para os filtros), com `aria-invalid` no campo e o texto em `scanner-search-error`, ligado por `aria-describedby`. | testes Jest da `ScannerScreen`: 400 com `fields: [{ field: 'search' }]` mostra `scanner-search-error` com o texto do catálogo, `aria-invalid="true"` no campo "Buscar token", nenhum erro nos seis filtros, uma chamada só de `listTokens` e nenhuma repetição pelo relógio de 15 s; 400 com `search` e `minLiquidity` mostra os dois erros, cada um no seu campo; depois de um envio válido que volta 200, o erro some; 503 `SOURCE_UNAVAILABLE`; rede |
| NFR6.4 | O 429 usa o `retryAfterSeconds` que o `ApiError` já traz; o relógio de 15 s confere `Date.now() < rateLimitedUntil` antes de ler. | teste Jest com relógio falso: 429 com `Retry-After: 30`, nenhuma leitura do relógio aos 15 s, uma leitura aos 45 s |
| NFR8.15 | Nenhuma mudança na API: sem `set local statement_timeout` na lista, sem propriedade nova; o pool cheio vira 503 pelo `ProblemDetailsHandler` de hoje, que registra só o nome da exceção. A guarda da consulta lenta é o portão do `charts` com a lista sem busca sobre o universo do run e o prefixo largo `PR` (os dois piores casos; o `CH` é o controle), conferido por uma sonda antes da medida (`performance-design.md`, correção R-01); se ele reprovar, a opção de um `statement_timeout` da lista no padrão do `trend-read-timeout` vai ao fundador com os números. | revisão do diff (`JdbcMarketListingQuery.list` e `application.yml`); `ProblemDetailsHandlerTest` sem mudança; teste Jest com 503 sem `sources` |

## Lista e detalhe durante a carga (NFR8.11)

| Requisito | Desenho | Controle |
|---|---|---|
| NFR8.11 | A região da tabela fica montada durante `loading` (mesmo lugar, "Carregando a lista…" anunciado). Um contador `listRequest` (`useRef`) marca cada leitura; só a resposta da leitura mais recente muda o estado, então uma resposta antiga de outra busca nunca sobrepõe a nova. A escolha do detalhe (`TokenSelection`) não muda com a carga; uma resposta 200 sem itens com busca limpa a escolha sem chamada. A avaliação e a série de preço do detalhe usam um `AbortController` por token escolhido: trocar de token aborta o pedido anterior (`RequestCancelled`, nunca mostrado). As falhas do detalhe usam os estados de hoje (`assessment-error`, `assessment-not-found`) dentro do `aside`, sem tocar na lista. | testes Jest: duas buscas seguidas com respostas fora de ordem (vale a segunda); carga com token escolhido (detalhe mantido); busca vazia (detalhe "Escolha um token na lista." e nenhuma chamada da avaliação); troca de token (pedido anterior abortado); falha da avaliação com a lista intacta |

## Cartão "Do scanner" e o fallback das fontes (NFR6.5 a NFR6.7)

O loader do painel guarda o resultado da leitura do cartão como uma união fechada e o reaproveita no fallback de 5 s. O prazo do aviso das fontes continua de **5 s no total** (`SOURCES_FALLBACK_MS`, sem mudança): o fallback não espera mais pela leitura do cartão (correção da revisão 1 do desenho, R-05; ver "Prazo do fallback" abaixo).

```ts
// Esboço: ScannerPage e SourceStatus vêm de lib/api/guest-api.ts no código real.
type SourceStatus = { sourceId: string };
type ScannerPage = { items: unknown[]; sources: SourceStatus[] };

export type ScannerCardRead =
  | { kind: 'ok'; page: ScannerPage }
  | { kind: 'sourceUnavailable'; sources: SourceStatus[] }
  | { kind: 'rateLimited' }
  | { kind: 'failed' } // 500, 503 sem sources, rede, tempo esgotado
  | { kind: 'unauthenticated' };
// loadSources(): sem leitura do cartão, limit=1 como hoje;
// com ela já terminada, decide pela tabela abaixo, sem pedido novo;
// com ela ainda em voo aos 5 s, não espera: faz a própria leitura limit=1, como hoje.
```

| Resultado do cartão | Cartão | Fallback das fontes (`loadSources`) | Requisito |
|---|---|---|---|
| `ok` | 4 linhas | `SOURCES_LOADED` com `page.sources`, sem pedido novo | NFR6.3 |
| `sourceUnavailable` | `CardError` com "Tentar de novo" | `SOURCES_LOADED` com as fontes do erro, sem pedido novo | NFR6.6 |
| `rateLimited` | `CardError` com "Tentar de novo" | `SOURCES_FAILED`, sem pedido novo | NFR6.5 |
| `failed` | `CardError` com "Tentar de novo" | leitura própria `limit=1`, como hoje; falha dela → `SOURCES_FAILED` | NFR6.6 |
| leitura do cartão ainda em voo aos 5 s | o cartão continua carregando e mostra o resultado quando ele chegar | leitura própria `limit=1` na hora, como hoje, sem esperar; o resultado do cartão que chega depois não despacha `SOURCES_*` (só o `loadSources` despacha as fontes) | NFR6.6 |
| `unauthenticated` | fluxo de sessão expirada de hoje | nada | NFR6.6 |

### Prazo do fallback (correção da revisão 1 do desenho, R-05)

A versão anterior fazia o `loadSources` aguardar a leitura do cartão "no máximo 5 s a mais", o que levava o aviso das fontes a até 10 s. Foram avaliadas duas opções: (a) aceitar até 10 s e ajustar os testes que leem o prazo; (b) manter os 5 s no total, sem a espera extra. Ficou a **(b)**, porque é a que muda menos testes e nenhuma meta. Conferido no código, os testes e specs que leem o prazo de 5 s do fallback são:

| Teste | O que lê | Com a opção (b) |
|---|---|---|
| `apps/web/src/features/dashboard/DashboardScreen.test.tsx`, "without data.status in 5 s, the sources come from the scanner list" (cerca da linha 622) | nenhuma chamada a `listTokens` aos 4 999 ms; aos 5 000 ms, `listTokens({ cursor: null, limit: 1 })` e o aviso "Fonte A sem atualização" | muda só pela leitura nova do cartão (que já obrigava o ajuste, BR5.8 do desenho funcional): uma chamada `listTokens({ cursor: null, limit: 4 })` na abertura, o aviso ainda ausente aos 4 999 ms e presente aos 5 000 ms, e nenhuma chamada com `limit: 1`. O prazo de 5 s que o teste confere não muda. |
| `apps/web/src/features/dashboard/dashboard-state.test.ts`, "reads the sources from the scanner list of one row" (cerca da linha 722) | chama `loader.loadSources()` direto, sem relógio | sem mudança: o loader sozinho, sem a leitura do cartão, lê `limit=1` como hoje |
| `DashboardScreen.test.tsx`, os casos com `data.status` do canal (cerca das linhas 600 a 680) e o de `dashboard-sources-loading` (cerca da linha 137) | o aviso pelo canal, antes do prazo | sem mudança |
| specs de `apps/web/e2e` e `apps/web/e2e-captures` | nenhum lê `dashboard-source-notices`, `dashboard-sources-*` nem `SOURCES_FALLBACK_MS` (busca no código) | sem mudança |

Com a opção (a), o mesmo teste da linha 622 mudaria do mesmo jeito (o cartão simulado responde na hora) e seria preciso um caso novo de 10 s e uma segunda espera no `DashboardProvider`; a (b) não traz temporizador novo, e `SOURCES_FALLBACK_MS` continua sendo o único prazo. Casos novos da (b): no `dashboard-state.test.ts`, cartão 200 e depois `loadSources` sem pedido novo; cartão 500 e depois `loadSources` com `limit=1`; cartão 429 e depois `SOURCES_FAILED` sem pedido novo; cartão ainda pendente e depois `loadSources` com `limit=1` na hora, e o 200 do cartão que chega depois não despacha `SOURCES_LOADED`. No `DashboardScreen.test.tsx`, com o cartão pendente, uma chamada `limit: 1` exatamente aos 5 000 ms.

No máximo duas leituras da lista (chamadas de `listTokens`) por abertura. Cada uma pode virar até 3 pedidos HTTP só quando o cliente repete um 503 ou tempo esgotado; o 429 nunca é repetido pelo cliente. Os cartões por modo, o gráfico e "Seus bots" carregam de forma independente e não esperam o cartão.

| Requisito | Desenho | Controle |
|---|---|---|
| NFR6.5 | Linha `rateLimited` da tabela. | caso novo no `dashboard-state.test.ts`; teste Jest do painel com 429 (resto do painel visível) |
| NFR6.6 | Linhas `sourceUnavailable`, `failed` e `unauthenticated`. | casos do `dashboard-state.test.ts` (cartão 200, 500 e 503) e teste Jest do painel |
| NFR6.7 | Cada linha do cartão usa a célula de valor de mercado de hoje (`MarketValueCell`) para o preço e a de variação (`Change24hCell`), que já mostram "desconhecido" no selo neutro com `data-status="UNKNOWN"` só na célula; a fonte da linha é a do preço, ou "desconhecido" quando o preço é `UNKNOWN`; lista vazia mostra o texto de vazio do catálogo. O cartão não chama `getScannerTrends`. | testes Jest do cartão (preço e variação `UNKNOWN`, vazio, erro com "Tentar de novo", nenhuma chamada de `getScannerTrends`) |

## Estados `unknown` na lista e no detalhe (NFR8.12)

| Requisito | Desenho | Controle |
|---|---|---|
| NFR8.12 | A tabela de 7 colunas e o detalhe usam as células de hoje (`MarketValueCell`, `RiskCell`, `Change24hCell`, `TrendCell`) com o texto "desconhecido" da U1 e `data-status`; liquidez 0 informada continua `KNOWN` e mostra 0. Carregando, erro e `unknown` continuam três estados visíveis distintos (texto e `data-status` diferentes). | testes Jest das células e do detalhe; smoke da U1 do MVP e fatia (Holders `UNKNOWN` no detalhe) |

## Assumptions & Open Questions

- O 429 da lista suspende a releitura silenciosa até o prazo do `Retry-After` (Q1 de `nfr-design-questions.md`, resposta recomendada A, preenchida). O NFR6.4 dizia "como hoje", mas a `ScannerScreen` de hoje não lê o `Retry-After`; o desenho fecha essa lacuna sem texto novo.
- O guarda de ordem das respostas da lista (`listRequest`) é acréscimo de desenho para cumprir o NFR8.11 com duas buscas seguidas; não muda nenhum texto nem contrato.
- Revisão 1 do desenho (R-03): o erro do campo `search` fica num estado próprio (`searchError`), e o tipo `FieldErrors` não muda; é escolha de desenho, coerente com o termo fora do `FilterState` (NFR8.14).
- Revisão 1 do desenho (R-05): o fallback das fontes fica em 5 s no total, sem esperar a leitura do cartão em voo; a BR5.8 e a F4 do desenho funcional foram corrigidas junto ("aguardada por no máximo 5 s a mais" saiu).
