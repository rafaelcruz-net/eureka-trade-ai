# Requisitos de segurança — U2 `u2-scanner-painel`

Base: `nfr-requirements-questions.md` desta pasta (Q1, Q2 e Q4 com A; Q3 com B, decisão do fundador de 2026-12-14) [Q1] [Q2] [Q3] [Q4], `inception/requirements-analysis/requirements.md` (NFR6, NFR8, NFR12 a NFR15), `construction/u2-scanner-painel/functional-design/rules.md` (BR1.1 a BR1.10, BR2.3, BR2.6, BR2.7, BR4.4, BR4.5, BR6.4) e `functional-design-questions.md` (Q7, decisão do fundador), `inception/contract-design/contract-summary.md` (C1, C2, C6), `team.md` (Code Style; "Busca de token: testes obrigatórios por risco") e `project.md` (Forbidden e Mandated) [desc] [scope].

A superfície de segurança da U2 é nova no servidor: um parâmetro de texto livre (`search`) entra na rota autenticada da lista do scanner e chega a uma consulta SQL. No navegador, a Unit muda o retorno depois do login (`safeOrigin` com `/bots/new`, por decisão do fundador), mantém o termo da busca fora do endereço da página e do histórico (Q3, decisão do fundador) e acrescenta textos e estados novos. A busca lê só dado de mercado, que é público; não lê nem grava dado de cliente, não toca REAL, ledger, P&L nem a carteira. A autenticação, o tenant do contexto e o limite por pessoa ficam como hoje. O `apps/admin` não muda nesta Unit.

## Sources

- [desc] Initial description: "Deixar os apps apps/web e apps/admin exatamente iguais ao protótipo do canvas da reestilização v2 (docs/design/reestilizacao-v2/canvas/*.dc.html): fontes, textos, links, layouts e a tela de login (painel de apresentação), inclusive os textos que os specs e os testes Jest leem, que mudam junto com os testes. Ponto de partida: a comparação em docs/design/reestilizacao-v2/comparacao-app-canvas-2026-12-13.md. O que o protótipo mostra e o produto não tem (busca de token, Criar bot PAPER com este token, intervalo de 5 min, a frase Ao entrar você aceita os Termos) vira pergunta do plano."
- [scope] Workflow-selected scope: `mvp`.
- [Q1], [Q2], [Q3] e [Q4]: as perguntas de `nfr-requirements-questions.md`, nesta pasta; a Q3 foi respondida pelo fundador (B, "Tirar search da URL").

## Entrada `search` no servidor (NFR8)

| ID | Requisito | Como é conferido |
|---|---|---|
| NFR8.1 | `search` entra na lista fechada `ACCEPTED` do `ScannerQueryParser`, no `openapi-guest.yaml` (sem `pattern` nem `maxLength`, porque a validação é depois de aparar) e nos tipos gerados do `apps/web`, no mesmo commit; qualquer outro parâmetro continua recusado com 400 (BR1.1, BR1.9). | `GuestOpenApiContractTest`, `U7ContractsTest`, `RouteRegistryTest`, `check:api` e teste do parser com parâmetro desconhecido |
| NFR8.5 | O servidor apara o termo e só então valida: de 1 a 44 caracteres, só `^[A-Za-z0-9$._-]+$`, presente uma vez. Vazio depois de aparar, longo demais, fora do formato ou repetido dá `400 VALIDATION_FAILED` no `ProblemDetail` de hoje, com `search` na lista de campos ao lado dos demais campos inválidos do mesmo pedido. A violação leva só o nome do campo e uma mensagem fixa, nunca o valor recebido; a resposta não traz stack trace nem SQL (BR1.2; C1). | testes do parser (cada caso de recusa, inclusive `search` repetido e com espaço no meio) e teste de contrato da resposta 400 |
| NFR8.3 | A consulta usa `starts_with(lower(t.symbol), lower(:searchPrefix))` e `t.mint = :searchMint` com parâmetros ligados do `JdbcClient`; nenhum `LIKE`, expressão regular nem SQL montado com o termo. Os sinais `$`, `.`, `_` e `-` só casam com eles mesmos (BR1.5). | testes de integração com resultado conhecido (`a_` casa só com `A_B`, `w.` só com `W.IF`, `$` no começo só com símbolo que começa por `$`) e revisão do código |
| NFR8.2 | O prefixo casa sem diferenciar caixa e nunca com o símbolo `unknown`; o mint casa só inteiro e com a caixa original, quando o termo tem de 32 a 44 caracteres Base58 (BR1.3, BR1.4). | testes de integração com resultado conhecido (`BONK` casa com `bo` e não com `onk`; mint com uma letra trocada de caixa não casa pelo mint) |
| NFR8.4 | Os dois lados do termo vazio: sem `search`, a API devolve a lista, os contadores e o cursor de hoje, byte a byte; o app com o campo vazio ou só com espaços não envia `search` (BR1.1, BR2.3). | teste do parser e do digest sem busca; teste Jest de `filters.ts` |
| NFR8.6 | O termo entra no `filtersDigest` do cursor (`|search=<prefixo em minúsculas>|mint=<mint ou vazio>`, só quando há busca); um cursor de outra busca, ou sem busca, é recusado como os cursores de hoje (BR1.6). | teste do digest com os casos (a) a (d) de BR1.6 e teste da página seguinte |
| NFR8.7 | O tenant continua vindo do contexto de autenticação; um `tenantId` na query é ignorado; a rota com `search` continua no `tenancy/route-registry.yml` com o seu `negativeTest`, e a resposta com busca é a mesma para duas contas no mesmo instante (BR1.8). | teste de isolamento da rota com `search` e `RouteRegistryTest` |
| NFR8.8 | Casar com a busca nunca faz de um token com campo `unknown` um achado: com filtro, ele continua fora da página e contado em `excludedByUnknown`; sem filtro, aparece com "desconhecido" no selo neutro e sem score quando a cobertura é insuficiente (BR1.7; `project.md`, Forbidden). | teste de busca com filtro e campo `unknown`, e teste Jest da célula |
| NFR8.9 | O termo mostrado no estado sem resultado ("Nenhum token encontrado para "<termo>".") é o termo aparado e válido, renderizado como texto do React, nunca como HTML; nenhum `dangerouslySetInnerHTML` novo entra (BR2.6). | teste Jest do estado sem resultado e o teste de guarda do script do tema (único arquivo com `dangerouslySetInnerHTML`) |
| NFR8.14 | Pela Q3 (B, decisão do fundador de 2026-12-14), o termo da busca nunca é escrito no endereço da página nem no histórico do navegador: ele vive só no estado da tela do scanner; o `toSearchParams` nunca escreve `search` e o `router.replace` leva só os demais filtros, a ordem e o sentido, como hoje; um `search` que chegue no endereço (link antigo ou digitado) é ignorado pelo `fromSearchParams` (não preenche o campo nem vai ao pedido) e sai do endereço no `router.replace` seguinte. Recarregar a página ou abrir um link perde a busca. Só o pedido à API leva `search` (C1 sem mudança). É um desvio do FR7.5 e da AC2.1.4 decidido pelo fundador (BR2.4). | testes Jest de `filters.ts` (`toSearchParams` com termo não escreve `search`; `fromSearchParams` com `search` não o lê), da `ScannerScreen` (depois de "Aplicar" com termo válido, o `router.replace` não leva `search` e o `listTokens` leva; a página seguinte leva o mesmo termo; montar a tela de novo começa com o campo vazio e o pedido sem `search`) e o spec da fatia (depois da busca, `page.url()` sem `search=`) |

## Limite de leituras (NFR6)

| ID | Requisito | Como é conferido |
|---|---|---|
| NFR6.1 | O `ScannerRateLimitFilter` não muda: 60 leituras por pessoa em 60 s no grupo `scanner` (`SCANNER_RATE_LIMIT_PER_MINUTE`), um balde para a lista, a tendência e a série de preço, depois da autenticação (401 nunca conta); acima disso, `429 RATE_LIMITED` com `Retry-After` e sem contagem no corpo. A leitura do cartão "Do scanner" cai no mesmo balde (BR1.10, BR5.8). | `ScannerRateLimitFilterTest` sem mudança e teste Jest do painel com 429 |

## Retorno depois do login (NFR15)

| ID | Requisito | Como é conferido |
|---|---|---|
| NFR15.2 | Pela Q7 do desenho funcional (decisão registrada do fundador, 2026-12-14), só o caminho exato `/bots/new` entra em `GUEST_ROUTES` de `apps/web/src/features/auth/origin.ts`. O resto do `safeOrigin` não muda: recusa caracteres de controle e barra invertida, exige começar por exatamente uma `/`, decodifica uma vez e repete as conferências, compara o caminho sem query nem fragmento pela igualdade exata e devolve o valor recebido, sem montagem. `/bots/new/<botId>` e `/bots/<botId>` continuam indo ao painel (BR4.5). | `origin.test.ts`: a lista esperada com `/bots/new`; `/bots/new` e `/bots/new?chain=solana&mint=<mint de teste>` aceitos sem mudança; `//exemplo.com`, `/\exemplo.com`, `/%2F%2Fexemplo.com`, `/%2f%2fexemplo.com`, `/bots/new/../admin` e `/bots/newx` indo ao painel; nenhum caso de hoje apagado |
| NFR15.4 | O `BotCreate` guarda na origem só `chain` e `mint`, codificados pelo `URLSearchParams`, quando a sessão falta ou expirou; depois do login, os dois valores voltam como dado não confiável: o `BotCreate` só os repassa na query ao assistente e a API valida o mint ao entrar na seleção, como hoje. O link "Criar bot PAPER com este token" aponta só para o próprio app (`/bots/new?chain=&mint=`) (BR4.4, BR4.5; C6). | testes Jest de `useRequireSession` ou `BotCreate` (sessão ausente e expirada) e da `LoginScreen` com `origem` codificada; teste Jest do `href` do link |

## Navegador: CSP, estilo e texto (NFR12, NFR14)

| ID | Requisito | Como é conferido |
|---|---|---|
| NFR12.1 | A CSP do `apps/web` não muda: `style-src 'self' 'nonce-…'`, `font-src 'self'`, sem `'unsafe-inline'`; o `Referrer-Policy: no-referrer` continua. Afrouxar a CSP exige decisão registrada do fundador (`project.md`, Forbidden). | teste da CSP do middleware, sem mudança |
| NFR12.2 | Nenhum componente novo ou mudado (`ScannerFiltersForm` com a busca e "Mais filtros", `ScannerTable`, `AssessmentPanel` fixo, o cartão "Do scanner", a tabela de `BotsCard`, `PnlChartCard`) usa ou gera o atributo `style`; a linha escolhida, o `xl:sticky` do detalhe e os estados ficam em classes e atributos `data-*` (BR6.4). | ESLint (`react/forbid-dom-props`, `react/forbid-component-props`) e um teste Jest por componente novo com `querySelectorAll('[style]')` vazio |
| NFR12.3 | O spec da fatia coleta as violações de CSP do começo ao fim, com a busca, o estado sem resultado e o detalhe, nos dois temas, e falha em qualquer uma (BR6.2). | spec `canvas-fidelity-slice` |
| NFR14.1 | Todo texto novo fica no catálogo do scanner ou do painel, inclusive `aria-label` ("Detalhe do token", "Tabela de tokens"), a ajuda "Símbolo ou endereço", os erros do campo, "Mais filtros", "Limpar busca", "Escolha um token na lista.", "Criar bot PAPER com este token" e os textos do cartão "Do scanner"; a varredura de termos proibidos lê esses catálogos e nenhum texto promete lucro nem garantia (BR6.4; `project.md`, Forbidden). | `prohibited-terms.test.ts` do `apps/web` |

## Dependências, guardas e segredos (NFR13, NFR15)

| ID | Requisito | Como é conferido |
|---|---|---|
| NFR13.2 | Nenhum pacote novo de produção nos dois apps nem dependência nova na API; a lista fechada do `real-lint.test.ts` não muda; o `pom.xml` não ganha dependência (BR6.4). | `real-lint.test.ts`, enforcer do Maven e diff dos `package.json` e do `pom.xml` |
| NFR15.1 | `real-lint.test.ts`, `lint-rules.test.ts` e `guest-bundle-test.mjs` continuam verdes e sem mudança; a única mudança num teste de segurança nesta Unit é a do `origin.test.ts` (NFR15.2), por decisão registrada do fundador (AC1.6.13). | CI |
| NFR15.3 | Nenhum segredo entra no repositório nem em `NEXT_PUBLIC_*`. A API nunca grava o valor de `search` em log, rótulo de métrica nem trilha de auditoria; a métrica `http.server.requests` usa o modelo da rota, sem a query [Q2]. O app valida o termo antes de pedir: um termo recusado (com espaço, como uma frase mnemônica, ou com mais de 44 caracteres, como a chave de 64 bytes exportada por carteira, com cerca de 88 caracteres Base58) nunca vai à rede (BR2.3). Um termo aceito nunca vai ao endereço da página nem ao histórico (NFR8.14); ele vai só no pedido à API. A validação não distingue de um mint uma chave secreta de 32 bytes (a semente, 43 ou 44 caracteres Base58), que por isso chega ao pedido; o risco que sobra está na tabela de ameaças [Q3]. | Gitleaks; revisão do código do parser e do controlador; teste Jest de que um termo inválido não chama `listTokens`, e os testes do NFR8.14 |

## Ameaças consideradas

| Ameaça | Controle | Risco que sobra |
|---|---|---|
| Injeção de SQL pelo termo | formato fechado depois de aparar, `starts_with` com parâmetro ligado, sem `LIKE` nem texto montado (NFR8.5, NFR8.3) | nenhum conhecido |
| Curinga que amplia a busca (`%`, `_` do `LIKE`) | `starts_with` trata todo sinal como literal; testes de resultado conhecido (NFR8.3) | nenhum conhecido |
| Varredura ou abuso de leitura com a busca | busca por envio, não por tecla; limite de 60 leituras por pessoa em 60 s sem mudança; rota só autenticada (NFR6.1; NFR6.2 em `scalability-requirements.md`) | uma pessoa autenticada pode fazer até 60 leituras por minuto, como hoje |
| Mistura de páginas entre buscas pelo cursor | termo no `filtersDigest` (NFR8.6) | nenhum conhecido |
| Vazamento entre contas | tenant do contexto, rota no registro com teste negativo; a busca não lê dado de cliente (NFR8.7) | nenhum conhecido |
| Token `unknown` apresentado como achado por casar com a busca | NFR8.8 | nenhum conhecido |
| XSS pelo termo mostrado na tela | só termo válido, como texto do React, sem HTML; CSP estrita (NFR8.9, NFR12.1) | nenhum conhecido |
| Redirecionamento aberto depois do login | `/bots/new` exato em `GUEST_ROUTES`; demais conferências do `safeOrigin` sem mudança; casos de ataque no `origin.test.ts` (NFR15.2) | nenhum conhecido |
| `chain` e `mint` adulterados na origem ou no link | repassados só como query ao assistente; a API valida o mint (NFR15.4) | nenhum conhecido |
| Texto sensível colado por engano no campo | só frases com espaço (frase mnemônica) e chaves de 64 bytes (cerca de 88 caracteres Base58) são recusadas no navegador; uma chave secreta de 32 bytes em Base58 (43 ou 44 caracteres) é indistinguível de um mint e passa. Pela Q3 (B, decisão do fundador), o termo nunca vai ao endereço da página nem ao histórico do navegador e se perde ao recarregar (NFR8.14); a API nunca grava o valor em log, métrica nem trilha (NFR15.3) | risco aceito pelo fundador na Q3: o pedido à API continua com `?search=` (C1), então o log de acesso do balanceador na AWS (`alb.tf`, 90 dias) grava o termo, inclusive uma chave de 32 bytes colada por engano; mascarar a query nesse log (opção C) é mudança de infraestrutura, fora deste intent |
| Erro 400 que expõe detalhe interno | `ProblemDetail` com nome do campo e mensagem fixa, sem valor, stack trace nem SQL (NFR8.5) | nenhum conhecido |

## Assumptions & Open Questions

- A Q3 de `nfr-requirements-questions.md` foi respondida pelo fundador em 2026-12-14 com B ("Tirar search da URL"), com a premissa corrigida (uma chave de 32 bytes em Base58 tem 43 ou 44 caracteres e é indistinguível de um mint). O termo sai do endereço da página e do histórico (NFR8.14); o rastro no log de acesso do balanceador fica como risco aceito, na tabela de ameaças. A mudança é um desvio do FR7.5 e da AC2.1.4, levado à BR2.4 do desenho funcional.
