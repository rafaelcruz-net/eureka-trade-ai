# Desenho de escalabilidade — U2 `u2-scanner-painel`

Base: `construction/u2-scanner-painel/nfr-requirements/scalability-requirements.md` (NFR5.8, NFR5.9, NFR6.2, NFR6.3 e os gatilhos de revisão), `performance-requirements.md` (NFR5.3 a NFR5.5), `functional-design/rules.md` (BR1.10, BR2.2, BR5.8, BR7.1), `nfr-design-questions.md` desta pasta (Q2 com A) e o código de hoje (`application.yml` com o HikariCP, `ScannerRateLimitFilter.java`, `ScannerScreen.tsx`, `dashboard-loader.ts`, `concurrency.ts`) [desc] [scope].

A forma de escalar não muda: a API continua sem estado entre pedidos, com o mesmo pool e a mesma instância, sem cache, fila, job nem índice. O desenho limita o número de leituras que a tela e o painel geram e mostra a conta da capacidade para o beta de 20 pessoas.

## Sources

- [desc] Initial description: "Deixar os apps apps/web e apps/admin exatamente iguais ao protótipo do canvas da reestilização v2 (docs/design/reestilizacao-v2/canvas/*.dc.html): fontes, textos, links, layouts e a tela de login (painel de apresentação), inclusive os textos que os specs e os testes Jest leem, que mudam junto com os testes. Ponto de partida: a comparação em docs/design/reestilizacao-v2/comparacao-app-canvas-2026-12-13.md. O que o protótipo mostra e o produto não tem (busca de token, Criar bot PAPER com este token, intervalo de 5 min, a frase Ao entrar você aceita os Termos) vira pergunta do plano."
- [scope] Workflow-selected scope: `mvp`.

## Leituras geradas pelo app

| Requisito | Desenho | Controle |
|---|---|---|
| NFR6.2 | O campo "Buscar token" é um `<input>` controlado só pelo formulário (`ScannerFiltersForm`); o `onChange` não chama a API. O envio do `<form>` (botão "Aplicar" ou Enter) chama primeiro `event.preventDefault()` (já é assim hoje) e o campo não tem atributo `name`, então o envio nunca vira navegação do navegador (`security-design.md`, NFR8.14, correção R-02); depois chama `validateSearch` e `validateFilters` e, sem erro, chama `apply` uma vez, que zera os cursores e dispara uma leitura. Não existe busca enquanto se digita, `debounce` nem repetição de falha. A releitura silenciosa de 15 s de hoje continua e leva o termo (Q2 desta pasta); ela já existia e é a leitura que o cenário `charts` modela. | teste Jest: digitar 10 caracteres não chama `listTokens`; um envio chama uma vez; um envio inválido não chama; o envio é cancelado (`defaultPrevented`) e nenhuma navegação leva `search` |
| NFR6.3 | Uma leitura do cartão por abertura do painel, em voo único (`singleFlight`), sem `setInterval` e sem ligação com o canal ao vivo; "Tentar de novo" do cartão chama a mesma função em voo único. O fallback das fontes aguarda essa leitura em vez de fazer outra (`reliability-design.md`). | testes Jest do loader e do painel: uma chamada `listTokens({ cursor: null, limit: 4 })` na abertura; nenhuma segunda chamada no fallback com 200 ou 503 `SOURCE_UNAVAILABLE`; o canal ao vivo não chama `listTokens` |

## Capacidade para o beta (NFR5.8, NFR5.9)

| Item | Conta | Folga |
|---|---|---|
| Leituras do grupo `scanner` por pessoa | 4 da lista + 1 do painel + 1 da tendência + 6 da série de preço = 12 por minuto | 48 de 60 por minuto |
| Leituras da lista (com e sem busca) e do painel, 20 pessoas | 20 × 5 = 100 por minuto, cerca de 1,7 por segundo | — |
| Conexões do pool por leitura da lista | 1, pela duração da consulta única (`@Transactional(readOnly = true)`), mais a leitura das observações da página na mesma transação | pool fixo de 20 (`DB_POOL_MAX_SIZE`), `connection-timeout` de 2 s |
| Custo da consulta com busca | proporcional aos candidatos que casam (os `pick` por token rodam só sobre eles); pior caso é a lista sem busca no mesmo universo (um prefixo largo custa o mesmo mais um `starts_with` por token) | universo esperado do beta de cerca de 400 tokens; o run mede mais de 5 100 (5 000 `PRCE`, 100 `CHRT` e os tokens das fontes simuladas), conferido por uma sonda antes da medida (`performance-design.md`, "Universo do run") |

| Requisito | Desenho | Controle |
|---|---|---|
| NFR5.8 | As metas valem para 20 pessoas e o universo do beta. Mais de 20 pessoas ou uma fonte real que aumente muito o universo exige um run novo do `charts` antes (regra do `team.md`). O cenário mantém `people = 20` por padrão e o relatório registra o número de pessoas, o universo do run (total sem busca) e o total de tokens casados por `CH`, `PR` e pelos termos tirados, para a decisão do fundador. | relatório do run; regra do `team.md` |
| NFR5.9 | Nada novo para escalar: `application.yml` sem mudança no `spring.datasource.hikari`; nenhum `@Cacheable`, `Executor`, `@Scheduled`, fila ou processo novo; nenhum changeset novo. Qualquer escala (índice funcional em `lower(symbol)` com migração, `statement_timeout` da lista, cache) é decisão do fundador com os números do run. | revisão do diff de `application.yml` e do código; contagem de changesets dos `Migration00xxIT` |

## Gatilhos de revisão

- Um p95 do `charts` acima de 1 s (lista sem busca, com busca, `CH`, `PR` ou painel) ou um contêiner a partir de 900 MB.
- Mais de 20 pessoas no beta ou uma fonte de mercado que mude o universo de tokens.
- Um 429 frequente no grupo `scanner` em produção, visto pela `http.server.requests` com `status="429"`.

Em todos os casos a decisão volta ao fundador com os números; nada muda sozinho.

## Assumptions & Open Questions

- A releitura silenciosa de 15 s leva a busca do estado (Q2 de `nfr-design-questions.md`, resposta recomendada A, preenchida).
