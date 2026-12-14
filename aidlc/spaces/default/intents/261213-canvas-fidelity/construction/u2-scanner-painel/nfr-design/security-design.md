# Desenho de segurança — U2 `u2-scanner-painel`

Base: `construction/u2-scanner-painel/nfr-requirements/security-requirements.md` (NFR6.1, NFR8.1 a NFR8.9, NFR8.14, NFR12.1 a NFR12.3, NFR13.2, NFR14.1, NFR15.1 a NFR15.4 e a tabela de ameaças), `nfr-requirements-questions.md` (Q3 com B, decisão do fundador de 2026-12-14: o termo fica fora do endereço da página), `functional-design/rules.md` (BR1.1 a BR1.10, BR2.3, BR2.4, BR2.6, BR4.4, BR4.5, BR6.4) e `functional-design-questions.md` (Q7, decisão do fundador: `/bots/new` em `GUEST_ROUTES`), `inception/contract-design/contract-summary.md` (C1, C2, C6) e o código de hoje (`ScannerQueryParser.java`, `ScannerQuery.java`, `ScannerCursor.java`, `ScannerController.java`, `JdbcMarketListingQuery.java`, `ProblemDetailsHandler.java`, `tenancy/route-registry.yml`, `GuestOpenApiContractTest.java`, `apps/web/src/features/scanner/filters.ts`, `ScannerScreen.tsx`, `lib/api/guest-api.ts`, `features/auth/origin.ts` e `origin.test.ts`, `useRequireSession.ts`, `BotCreate.tsx`) [desc] [scope].

A superfície nova é um texto livre (`search`) que vai do navegador a uma consulta SQL, numa rota autenticada que lê só dado de mercado (público, sem dado de cliente). A defesa é em camadas: o app valida e nunca põe o termo no endereço; o servidor apara, valida por lista fechada de caracteres e liga o termo como parâmetro; a consulta usa `starts_with` e igualdade, sem `LIKE`; o cursor leva o termo; nenhuma resposta, log ou métrica leva o valor. No navegador, a única mudança de autorização é o retorno a `/bots/new` depois do login, por decisão do fundador. A CSP, as dependências e os testes de segurança que leem o código não mudam.

## Sources

- [desc] Initial description: "Deixar os apps apps/web e apps/admin exatamente iguais ao protótipo do canvas da reestilização v2 (docs/design/reestilizacao-v2/canvas/*.dc.html): fontes, textos, links, layouts e a tela de login (painel de apresentação), inclusive os textos que os specs e os testes Jest leem, que mudam junto com os testes. Ponto de partida: a comparação em docs/design/reestilizacao-v2/comparacao-app-canvas-2026-12-13.md. O que o protótipo mostra e o produto não tem (busca de token, Criar bot PAPER com este token, intervalo de 5 min, a frase Ao entrar você aceita os Termos) vira pergunta do plano."
- [scope] Workflow-selected scope: `mvp`.

## Camadas do termo, do navegador ao banco

```mermaid
flowchart LR
  A[Campo Buscar token] -->|validateSearch: apara, 1-44, formato| B[estado da ScannerScreen]
  B -->|listQuery: search só no pedido| C[GET /api/v1/scanner/tokens]
  C --> D[ScannerRateLimitFilter: 60/min, depois da autenticação]
  D --> E[ScannerQueryParser: ACCEPTED, strip, formato, uma vez]
  E -->|TokenSearch| F[ScannerQuery.filtersDigest com o termo]
  F --> G[JdbcMarketListingQuery: starts_with e igualdade, parâmetros ligados]
  B -.->|nunca| H[endereço da página e histórico]
```

Texto: o termo é validado no app e guardado só no estado da tela; o pedido à API leva `search`; o limitador e a autenticação vêm antes do parser; o parser valida de novo e gera o `TokenSearch`; o termo entra no digest do cursor; a consulta liga o termo como parâmetro. O endereço da página e o histórico nunca recebem o termo.

## Entrada `search` no servidor (NFR8.1 a NFR8.8)

| Requisito | Desenho | Controle |
|---|---|---|
| NFR8.1 | `ScannerQueryParser.ACCEPTED` ganha `"search"`. O `ScannerController.list` ganha `@Parameter(schema = @Schema(type = "string")) @RequestParam(required = false) String search`, só para o springdoc publicar o parâmetro (a validação continua no parser, que lê o `MultiValueMap`); o `openapi-guest.yaml` é gerado de novo, sem `pattern` nem `maxLength` no parâmetro, e o `apps/web` roda `gen:api` no mesmo commit. Qualquer outro parâmetro continua recusado. | `GuestOpenApiContractTest` ganha a asserção do parâmetro `search` (presente, `type: string`, sem `pattern` nem `maxLength`); `check:api`; `ScannerQueryParserTest` com parâmetro desconhecido (de hoje) |
| NFR8.5 | `Reader.search()` novo no parser (abaixo): lê o valor, apara com `strip()`, confere `[A-Za-z0-9$._-]{1,44}` com `matches()` e, fora disso, acrescenta `FieldViolation("search", SEARCH_MESSAGE)`, com mensagem fixa em inglês como as de hoje ("Must be 1 to 44 characters: letters, digits, $ . _ or -."), sem o valor. Quando `search` vem repetido, a violação é só a de hoje ("Parameter must appear once.") e o valor não é lido. A resposta é o `400 VALIDATION_FAILED` de hoje (`ApiException` → `ProblemDetailsHandler.handleApi`), com todos os campos inválidos do pedido. | `ScannerQueryParserTest`: vazio, só espaços, 45 caracteres, espaço no meio, `%`, `'`, `;`, caractere fora do ASCII, repetido, e `search` inválido junto com `minLiquidity` inválido (os dois campos); teste do controlador: o corpo do 400 não contém nenhum trecho do valor enviado |
| NFR8.2 | `TokenSearch(symbolPrefix, mint)` em `MarketListingQuery` (C2): `mint` presente só quando o termo aparado casa com `[1-9A-HJ-NP-Za-km-z]{32,44}`. Na consulta, o prefixo compara `lower(t.symbol)` com `lower(:searchPrefix)` e exclui `lower(t.symbol) <> 'unknown'`; o mint compara `t.mint = :searchMint`, com a caixa original. | `ScannerSearchIT` com resultado conhecido: `bo` casa `BONK`; `onk` não casa; `unk` não casa um símbolo `unknown`; mint com uma letra trocada de caixa não casa pelo mint |
| NFR8.3 | A condição entra na CTE `cand` (ver `performance-design.md`) com `:searchPrefix` e `:searchMint` no mapa `params`, ligados pelo `JdbcClient` como os de hoje. Nenhum `LIKE`, `~`, `similar to` nem concatenação do termo no texto do SQL. | teste de unidade do `build`: o texto nunca contém o termo e nunca contém `like`; `ScannerSearchIT`: `a_` casa só `A_B`, `w.` só `W.IF`, `$` só símbolo que começa por `$` |
| NFR8.4 | Sem `search`, `parse` devolve `Optional.empty()`, o `ListingRequest` usa o construtor de 6 argumentos de hoje, o SQL é o de hoje e o `filtersDigest` é o de hoje, byte a byte. No app, `listQuery` só põe `search` quando o termo aparado não é vazio. | `ScannerCursorTest`: digest sem busca igual ao valor fixo de hoje; teste do `build` sem busca igual ao texto de hoje; teste Jest de `listQuery` |
| NFR8.6 | `ScannerQuery` ganha `Optional<TokenSearch> search` (com construtor secundário de 5 argumentos). `filtersDigest()` acrescenta `"|search=" + symbolPrefix.toLowerCase(Locale.ROOT) + "|mint=" + mint.orElse("")` ao texto canônico só quando há busca. O `ScannerCursor.requireFor` de hoje recusa um cursor cujo digest difere (`400`, campo `cursor`). | `ScannerCursorTest`: (a) cursor sem busca num pedido com busca, (b) com busca num pedido sem, (c) de outra busca, recusados; (d) mesma busca em outra caixa aceita; página seguinte com o mesmo termo |
| NFR8.7 | A autenticação (`auth.current()`) e o limitador vêm antes do parser, como hoje; `tenantId` continua em `ACCEPTED` só para ser ignorado; a busca não lê tabela com tenant. A entrada `GET /api/v1/scanner/tokens` do `route-registry.yml` continua `scope: GLOBAL`, sem mudança; por ser `GLOBAL`, ela não tem `negativeTest` (o registro só exige um nas entradas `CLIENT`). A prova de isolamento é a de dado global: a mesma resposta para duas contas. | `ScannerSearchIT`: duas contas com o mesmo `search` no mesmo instante recebem o mesmo corpo, e `tenantId` na query não muda nada; `RouteRegistryTest` e `U7ContractsTest` verdes sem mudança |
| NFR8.8 | A busca só estreita os candidatos; `fails`, `unknowns`, `excluded` e a página continuam como hoje. Com filtro, um token que casa e tem o campo `unknown` fica fora da página e conta em `excludedByUnknown`; sem filtro, aparece com "desconhecido" e sem score quando a cobertura é insuficiente. | `ScannerSearchIT` (busca com `minLiquidity` e token sem liquidez: fora da página e em `excludedByUnknown`); teste Jest da célula e do `RiskCell` |

Esboço do leitor (interface, não código final):

```java
static final Pattern SEARCH = Pattern.compile("[A-Za-z0-9$._-]{1,44}");
static final Pattern BASE58_MINT = Pattern.compile("[1-9A-HJ-NP-Za-km-z]{32,44}");

Optional<TokenSearch> search(boolean repeated) {
    Optional<String> raw = raw("search");
    if (raw.isEmpty() || repeated) return Optional.empty();   // repetido: só a violação de hoje
    String term = raw.get().strip();
    if (!SEARCH.matcher(term).matches()) return invalid("search", SEARCH_MESSAGE);
    Optional<String> mint = BASE58_MINT.matcher(term).matches() ? Optional.of(term) : Optional.empty();
    return Optional.of(new TokenSearch(term, mint));
}
```

## O termo no navegador (NFR8.9, NFR8.14, NFR15.3)

| Requisito | Desenho | Controle |
|---|---|---|
| NFR8.14 | O termo vive num estado próprio da `ScannerScreen` (`useState<string>`), separado do `FilterState`, que continua só com os seis filtros, a ordem e o sentido. `toSearchParams` e `fromSearchParams` não mudam: os dois só percorrem `FILTER_NAMES`, `sort` e `order`, então nunca escrevem nem leem `search`. `apply` grava o termo no estado e chama `router.replace` só com `toSearchParams(next)`. Na montagem, se o endereço tem `search` (link antigo ou digitado), a tela faz um `router.replace` sem ele, antes da primeira leitura, e não preenche o campo; `replace` não cria entrada no histórico. O termo nunca vai a `localStorage`, `sessionStorage` nem cookie. **Envio do formulário (correção da revisão 1 do desenho, R-02):** um `<form>` sem `method` envia por `GET` e, sem `preventDefault` (por exemplo, um Enter antes da hidratação), o navegador navega para o próprio endereço com os campos que têm `name`. Conferido no código: o `submit` do `ScannerFiltersForm` já chama `event.preventDefault()` como primeira linha, e nenhum campo de hoje tem `name`. O desenho fixa as duas coisas para o campo novo: (1) o `submit` continua chamando `event.preventDefault()` antes de qualquer validação, inclusive quando `validateSearch` recusa o termo; (2) o `<input type="search">` "Buscar token" **não tem** o atributo `name` (só `id`, `data-testid`, `aria-*` e `value`), então um envio nativo antes da hidratação nunca leva o termo ao endereço nem ao histórico; no pior caso ele recarrega o próprio `/scanner` sem parâmetro de busca. Não usamos `action` nem `method` para isso: a ausência de `name` basta e não muda o comportamento hidratado. | teste Jest do `ScannerFiltersForm`: o campo "Buscar token" não tem atributo `name` (`not.toHaveAttribute('name')`); `fireEvent.submit` do formulário com termo válido e com termo inválido devolve `false` (o evento foi cancelado, `defaultPrevented`) e o `router` simulado nunca recebe `push`, `replace` nem `prefetch` com `search`; testes Jest de `filters.ts` (`toSearchParams` de um estado com termo não tem `search`; `fromSearchParams` de `?search=x` não o lê); da `ScannerScreen` (depois de "Aplicar" com termo, o `router.replace` sem `search` e o `listTokens` com `search`; a página seguinte com o mesmo termo; montar de novo começa vazio; montar com `?search=x` chama `router.replace` sem `search` e pede sem `search`); spec da fatia (`page.url()` sem `search=` depois da busca) |
| NFR15.3 | `validateSearch(raw)` novo em `filters.ts`: apara com `trim()`, vazio → sem termo; fora de `^[A-Za-z0-9$._-]{1,44}$` → o erro do catálogo e nenhum pedido. Assim uma frase com espaços (frase mnemônica) e uma chave de 64 bytes (cerca de 88 caracteres Base58) nunca saem do navegador. Na API, nenhum `log.*` recebe os parâmetros da lista; o único leitor de `getQueryString` de hoje (`ModeGuardFilter`) lê só `mode` e não registra; a mensagem do 400 é fixa; a métrica HTTP usa o modelo da rota. Nenhum segredo nem `NEXT_PUBLIC_*` novo. | teste Jest: termo com espaço e termo de 88 caracteres não chamam `listTokens`; teste do controlador (400 sem o valor); revisão do código; Gitleaks |
| NFR8.9 | O estado sem resultado mostra `messages.scanner.search.empty(term)`, uma função do catálogo que devolve texto, renderizada como filho de texto do React (escapado); o termo mostrado é o aparado e válido que foi enviado. Nenhum `dangerouslySetInnerHTML` novo: o `ThemeScript.tsx` continua o único arquivo com ele. | teste Jest com termo `a$b.c_d-e` mostrado literalmente; `theme-script-guard.test.ts` sem mudança |

O pedido continua `GET` com `?search=` (C1 sem mudança). O `Referrer-Policy: no-referrer` de hoje e o endereço sem o termo garantem que o termo não vaza por cabeçalho `Referer`.

## Limite de leituras (NFR6.1)

| Requisito | Desenho | Controle |
|---|---|---|
| NFR6.1 | `ScannerRateLimitFilter` sem mudança: 60 leituras por pessoa em 60 s no grupo `scanner`, depois da autenticação, `429 RATE_LIMITED` com `Retry-After`. A leitura `limit=4` do cartão "Do scanner" cai no mesmo balde, porque usa a mesma rota. O app nunca repete um 429 sozinho: o cliente (`client.ts`) só repete 503 e tempo esgotado; a releitura silenciosa da tela respeita o prazo (Q1 de `nfr-design-questions.md`, em `reliability-design.md`). | `ScannerRateLimitFilterTest` sem mudança; teste Jest do painel com 429 |

## Retorno depois do login (NFR15.2, NFR15.4)

| Requisito | Desenho | Controle |
|---|---|---|
| NFR15.2 | `GUEST_ROUTES` passa a `['/', '/scanner', '/conta', '/bots', '/pnl', '/bots/new']`. O resto do `safeOrigin` não muda: recusa controle e `\`, exige uma `/` só no começo, decodifica uma vez e repete, compara o caminho sem `?` nem `#` por igualdade exata e devolve o valor recebido. | `origin.test.ts`: a lista esperada com `/bots/new`; aceitos sem mudança `/bots/new` e `/bots/new?chain=solana&mint=<mint de teste>`; ao painel `//exemplo.com`, `/\exemplo.com`, `/%2F%2Fexemplo.com`, `/%2f%2fexemplo.com`, `/bots/new/../admin`, `/bots/newx`, `/bots/new/<botId>`; nenhum caso de hoje apagado (única mudança num teste de segurança, decisão do fundador) |
| NFR15.4 | `BotCreate` lê `chain` e `mint` da query e passa a `useRequireSession` a origem `'/bots/new'` mais `'?' + new URLSearchParams({ chain, mint })` quando os dois existem (senão, `'/bots/new'`, como hoje); o `useRequireSession` já codifica a origem com `URLSearchParams({ origem })`. Depois do login, os dois valores são dado não confiável: o `BotCreate` só os repassa na query do assistente depois de "Criar rascunho", e a API valida o mint ao entrar na seleção, como hoje. O link do detalhe é `href={'/bots/new?' + new URLSearchParams({ chain, mint })}`, sempre interno. | testes Jest do `BotCreate` (sessão ausente e expirada levam a origem com a query), da `LoginScreen` (origem codificada volta a `/bots/new?…`) e do `AssessmentPanel` (`href` de `assessment-create-bot`) |

## Navegador: CSP, estilo, texto e dependências (NFR12, NFR13.2, NFR14.1, NFR15.1)

| Requisito | Desenho | Controle |
|---|---|---|
| NFR12.1 | `apps/web/src/middleware.ts` não muda (`style-src 'self' 'nonce-…'`, `font-src 'self'`, sem `'unsafe-inline'`, `Referrer-Policy: no-referrer`). | teste da CSP inteira do `middleware.test.ts` (criado na U1), sem mudança |
| NFR12.2 | Linha escolhida por `aria-selected` e `data-selected` com classe do tema; detalhe com `xl:sticky` por classe; estados por `data-*`. Nenhum `style`. | ESLint (`react/forbid-dom-props`, `react/forbid-component-props`); um teste Jest por componente novo ou mudado (`ScannerFiltersForm`, `ScannerTable`, `AssessmentPanel`, cartão "Do scanner", `BotsCard`, `PnlChartCard`) com `container.querySelectorAll('[style]')` vazio |
| NFR12.3 | O spec `canvas-fidelity-slice` já coleta `securitypolicyviolation` e as mensagens de CSP do console; os passos novos (busca, sem resultado, detalhe) rodam dentro dessa coleta, nos dois temas. | spec da fatia |
| NFR14.1 | Todos os textos novos (rótulo, ajuda, erros, "Mais filtros", "Limpar busca", "Escolha um token na lista.", "Criar bot PAPER com este token", `aria-label` "Detalhe do token" e "Tabela de tokens", textos do cartão) ficam em `lib/i18n/messages.ts` (seção `scanner`) e em `features/dashboard/messages.ts`; nada escrito direto nos componentes. | `prohibited-terms.test.ts` do `apps/web` (lê todos os catálogos desde a U1) |
| NFR13.2 | Nenhuma linha nova em `dependencies` dos dois `package.json` nem no `pom.xml`. | `real-lint.test.ts`; enforcer do Maven; diff |
| NFR15.1 | `real-lint.test.ts`, `lint-rules.test.ts` e `guest-bundle-test.mjs` sem mudança; a única mudança num teste de segurança é a do `origin.test.ts`. | CI; diff |

## Ameaças e controles

| Ameaça | Controle desenhado | Risco que sobra |
|---|---|---|
| Injeção de SQL | lista fechada de caracteres no parser; parâmetro ligado; teste do `build` sem o termo no texto | nenhum conhecido |
| Curinga ampliando a busca | `starts_with` e igualdade; testes com `_`, `.`, `$` | nenhum conhecido |
| Varredura com a busca | envio por clique ou Enter; 60 leituras por minuto sem mudança | até 60 leituras por minuto por pessoa, como hoje |
| Página de outra busca pelo cursor | termo no digest; `requireFor` recusa | nenhum conhecido |
| Vazamento entre contas | dado global; mesma resposta para duas contas; tenant do contexto | nenhum conhecido |
| `unknown` virando achado | busca só estreita os candidatos | nenhum conhecido |
| XSS pelo termo | só termo válido, como texto do React; CSP estrita | nenhum conhecido |
| Redirecionamento aberto | `/bots/new` exato; demais conferências sem mudança; casos de ataque | nenhum conhecido |
| Termo sensível colado | recusa de frase com espaço e de chave de 64 bytes no app; termo fora do endereço, do histórico, de log, métrica e trilha | risco aceito pelo fundador (Q3): uma chave de 32 bytes em Base58 (43 ou 44 caracteres) passa como mint e chega ao log de acesso do balanceador (`alb.tf`, 90 dias) pela query do pedido; mascarar esse log é infraestrutura, fora deste intent |
| 400 com detalhe interno | mensagem fixa, sem valor, stack trace nem SQL | nenhum conhecido |

## Assumptions & Open Questions

- Correção de premissa, conferida no código: o NFR8.7 cita "o seu `negativeTest`" para a rota da lista, mas a entrada `GET /api/v1/scanner/tokens` do `route-registry.yml` é `scope: GLOBAL` e não tem `negativeTest` (o `RouteRegistryTest` só exige um nas entradas `CLIENT`). O desenho mantém a entrada como está e prova o isolamento como nas outras rotas globais de mercado (`ScannerTrendsControllerIT`): duas contas, a mesma resposta. Nenhuma pergunta ao fundador, porque nada muda na classificação.
- O `U7ContractsTest` não filtra rotas do scanner; ele continua verde sem mudança e roda antes do push só como guarda (NFR1.3).
