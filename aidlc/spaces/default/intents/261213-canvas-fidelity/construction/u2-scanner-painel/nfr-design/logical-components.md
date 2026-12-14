# Componentes lógicos — U2 `u2-scanner-painel`

Base: `inception/units-generation/unit-of-work.md` (U2: `ScannerListing`, `MarketListing`, `WebScannerScreen`, `WebDashboardScreen`, `ScannerLoadScenario`, captura do detalhe), `inception/domain-design/components.md`, `inception/contract-design/contract-summary.md` (C1, C2, C6), os demais arquivos desta pasta e o código de hoje [desc] [scope].

A U2 não cria processo, serviço, tabela nem recurso de infraestrutura: tudo roda dentro da API (`apps/api`, módulos `scanner` e `marketdata`), do `apps/web` e dos scripts de carga. Este arquivo diz onde cada padrão não funcional se aplica, qual é o alcance de uma falha e qual teste guarda cada controle.

## Sources

- [desc] Initial description: "Deixar os apps apps/web e apps/admin exatamente iguais ao protótipo do canvas da reestilização v2 (docs/design/reestilizacao-v2/canvas/*.dc.html): fontes, textos, links, layouts e a tela de login (painel de apresentação), inclusive os textos que os specs e os testes Jest leem, que mudam junto com os testes. Ponto de partida: a comparação em docs/design/reestilizacao-v2/comparacao-app-canvas-2026-12-13.md. O que o protótipo mostra e o produto não tem (busca de token, Criar bot PAPER com este token, intervalo de 5 min, a frase Ao entrar você aceita os Termos) vira pergunta do plano."
- [scope] Workflow-selected scope: `mvp`.

## Inventário

| Componente lógico | Onde | Muda na U2 | Padrões NFR que se aplicam |
|---|---|---|---|
| `ScannerRateLimitFilter` | API, `scanner.web` | não | limite de 60 por minuto no grupo `scanner`; 429 com `Retry-After` |
| `ScannerController.list` | API, `scanner.web` | parâmetro `search` só para o OpenAPI | autenticação antes do parser; sem log por pedido |
| `ScannerQueryParser` | API, `scanner.domain` | `search` em `ACCEPTED`; `Reader.search()` | validação por lista fechada depois de aparar; 400 com mensagem fixa |
| `ScannerQuery` e `ScannerCursor` | API, `scanner.domain` | `Optional<TokenSearch> search`; digest com o termo | cursor preso à busca |
| `ScannerService` | API, `scanner.domain` | repassa o `TokenSearch` ao `ListingRequest` | sem mudança de transação |
| `MarketListingQuery` (C2) | API, `marketdata.api` | `TokenSearch`; `ListingRequest.search` com construtor de 6 argumentos | contrato interno estável |
| `JdbcMarketListingQuery` | API, `marketdata.infra` | condição na CTE `cand` | consulta única; parâmetros ligados; sem índice |
| `ProblemDetailsHandler` | API, `shared.error` | não | 400, 503, `correlationId`, sem SQL nem valor |
| `openapi-guest.yaml` e `schema.d.ts` | contrato | parâmetro `search` | tipos gerados, nunca à mão |
| `guest-api.ts` (`ListRequest`, `listQuery`) | `apps/web` | `search?` separado de `filters` | `search` só no pedido |
| `filters.ts` | `apps/web` | `validateSearch`; `toSearchParams` e `fromSearchParams` sem mudança | termo fora do endereço |
| `ScannerScreen` e `ScannerFiltersForm` | `apps/web` | termo no estado; "Mais filtros"; guarda de ordem; prazo do 429 | uma leitura por envio; erros distintos |
| `ScannerTable` e `AssessmentPanel` (detalhe fixo) | `apps/web` | 7 colunas; `aside`; Esc; link | `unknown` como "desconhecido"; abortar ao trocar de token |
| `origin.ts`, `useRequireSession`, `BotCreate` | `apps/web` | `/bots/new` em `GUEST_ROUTES`; origem com `chain` e `mint` | retorno só a rota interna exata |
| Loader do painel e cartão "Do scanner" | `apps/web`, `features/dashboard` | leitura `limit=4` em voo único, reaproveitada | uma leitura por abertura; falha isolada no cartão |
| `charts.mjs`, `load-test.mjs`, `load-test-charts.test.mjs` | `scripts/load` | mistura com busca, semente da busca (`market_observation` dos `CHRT`), termos fixos `CH` (controle) e `PR` (pior caso da busca), sonda do universo, duração mínima de 270 s, leitura do painel, relatório | portões de p95 e memória; medida inválida pela sonda e pelo menor total casado; run curto recusado; GC e heap sem portão |
| `captures.spec.ts` | `apps/web/e2e-captures` | captura do detalhe | espera `assessment-detail` |

## Domínios de falha e alcance

```mermaid
flowchart TB
  subgraph API[Processo api]
    RL[ScannerRateLimitFilter] --> P[ScannerQueryParser]
    P --> Q[JdbcMarketListingQuery]
    Q --> DB[(PostgreSQL, pool de 20)]
  end
  subgraph WEB[apps/web no navegador]
    S[ScannerScreen] --> D[detalhe fixo]
    PNL[painel] --> CARD[cartão Do scanner]
    PNL --> OUT[cartões por modo, gráfico, Seus bots]
  end
  S -->|GET lista| RL
  CARD -->|GET limit=4| RL
```

Texto: a tela do scanner e o cartão do painel chamam a mesma rota, que passa pelo limitador, pelo parser e pela consulta única sobre o pool de 20 conexões. No navegador, o detalhe depende da tela do scanner, e o cartão é um ramo isolado do painel.

| Falha | Alcance | Contenção |
|---|---|---|
| Termo inválido | só o pedido daquela pessoa | 400 no parser, antes do banco; erro junto do campo |
| Consulta lenta (prefixo que casa com tudo) | as leituras da lista de todos, pelo pool | candidatos limitados pela presença recente; portão do `charts` com a lista sem busca sobre o universo do run e com o prefixo largo `PR`; decisão ao fundador |
| Pool cheio | todas as rotas da API que usam o banco | 503 em 2 s, sem SQL; o cliente repete GET duas vezes |
| 429 no grupo `scanner` | só aquela pessoa, por até 60 s | tela não relê antes do prazo; cartão com `CardError`; resto do painel continua |
| Falha da leitura do cartão | só o cartão (e o aviso das fontes) | `CardError` com "Tentar de novo"; cartões por modo, gráfico e bots independentes |
| Falha da avaliação no detalhe | só o detalhe | estados de hoje dentro do `aside`; lista intacta |
| Origem adulterada depois do login | a navegação daquela pessoa | `safeOrigin` volta ao painel; `chain` e `mint` são dado não confiável |

PAPER e REAL não são tocados: a busca e o cartão leem só dado de mercado; os cartões por modo do painel continuam separados, sem soma, como hoje.

## Guardas por controle

| Controle | Teste ou regra que o guarda | Muda na U2 |
|---|---|---|
| Lista fechada de parâmetros e contrato | `ScannerQueryParserTest`, `GuestOpenApiContractTest`, `check:api` | sim (`search`) |
| Rotas e escopo | `RouteRegistryTest`, `U7ContractsTest` | não (rodam antes do push) |
| Consulta sem o termo no texto, sem `LIKE` | teste de unidade do `build`; `ScannerSearchIT` | novos |
| Cursor preso à busca | `ScannerCursorTest` | sim |
| Isolamento entre contas | `ScannerSearchIT` (duas contas, a mesma resposta) | novo |
| `unknown` nunca achado | `ScannerSearchIT`; testes Jest das células | novos |
| Termo fora do endereço | testes Jest de `filters.ts` e da `ScannerScreen`; spec da fatia | sim |
| Retorno depois do login | `origin.test.ts` | sim (decisão do fundador) |
| CSP | teste da CSP inteira do `middleware.test.ts` | não |
| Sem estilo inline | ESLint; teste `[style]` por componente | testes novos |
| Textos só no catálogo | `prohibited-terms.test.ts` | não (lê os catálogos desde a U1) |
| Dependências | `real-lint.test.ts`, enforcer do Maven | não |
| Script do tema único com `dangerouslySetInnerHTML` | `theme-script-guard.test.ts` | não |
| Sem migração | contagem de changesets dos `Migration00xxIT` | não |
| Carga | `load-test-charts.test.mjs` (`node --test` local) e o run do `charts` | sim |
| Paridade entre apps | `lib/theme/parity.test.ts` | não (roda antes do push) |

## Assumptions & Open Questions

None.
