## Review

**Verdict:** READY
**Reviewer:** aidlc-architecture-reviewer-agent
**Date:** 2026-12-14
**Iteration:** 1
**Verdict Dictated:** no

### Findings

| ID | Severity | Location | Finding | Required action | Status |
|---|---|---|---|---|---|
| R-01 | Minor | apps/web/src/features/scanner/ScannerFiltersForm.tsx > função `submit` e bloco `scanner-more-filters-block` | O bloco "Mais filtros" começa fechado (`hidden={!open}`) e `validateFilters` pode devolver erro de um campo dele (por exemplo, `minHolders` inválido digitado e depois recolhido). O envio então não faz nada visível: o erro está num campo escondido e o foco não vai a lugar nenhum. | Em `submit`, abrir o bloco (`setOpen(true)`) quando `found` tiver chave de um dos campos de `MORE_FILTER_NAMES`, e levar o foco ao primeiro campo com erro. Cobrir com um caso em `ScannerFiltersForm.test.tsx`. | New |
| R-02 | Minor | apps/web/e2e/zz-pnl-chart/pnl-chart.spec.ts > caso "the card opens on 1D, the line, the gap of the unknown hour and its legend" | O título do caso diz que o cartão abre no 1D, mas o cartão agora abre no 7D (BR5.6) e o caso confere o 7D e clica em "1D" antes do resto. O título ficou desatualizado. O comportamento conferido continua equivalente e o ajuste está listado no `code-summary.md`. | Atualizar o título do caso (ou registrar no resumo que o título foi mantido de propósito para o rastro do caso) quando o fundador acrescentar o spec ao `verify.sh`, sem apagar nem dividir o caso. | New |
| R-03 | Minor | apps/web/src/features/dashboard/ScannerTokensCard.tsx > função `read` | Quando o desfecho é `unauthenticated`, a `view` continua em `loading` (cartão com `aria-busy` e esqueleto). Na prática a sessão expira e a tela sai, mas o estado não é terminal. | Tratar `unauthenticated` como estado terminal (por exemplo, não renderizar o esqueleto) ou documentar com um comentário que a saída da tela é imediata. | New |
| R-04 | Minor | aidlc/spaces/default/intents/261213-canvas-fidelity/construction/u2-scanner-painel/code-generation/code-summary.md > Resultados locais, linha "API, suíte inteira" | O `mvnw verify` completo (JaCoCo 80%) não rodou localmente (memória). Julguei o risco pelo diff: o código novo da API (`ScannerQueryParser.search`, `JdbcMarketListingQuery.search`, `filtersDigest`, `TokenSearch`, `ListingRequest` com seis argumentos) é exercido por `ScannerQueryParserTest` (34), `ScannerCursorTest`, `JdbcMarketListingQueryBuildTest` (5), `GuestOpenApiContractTest` (26) e `ScannerSearchIT` (7 de 7). Só o `throw` de prefixo vazio no construtor de `TokenSearch` parece sem caso direto. O risco de queda abaixo de 80% é baixo, mas não está provado por execução. | Antes de aprovar o ponto de controle, conferir o job `backend` verde na CI do commit (JaCoCo, ArchUnit, `U7ContractsTest`, `RouteRegistryTest`). Opcional: um caso unitário para o prefixo vazio de `TokenSearch`. | New |

### Validation Tool Results

| Tool | Result | Interpretation |
|---|---|---|
| Jest focado (`src/features/auth`, `scanner`, `dashboard`, `bots/bot-create-origin`, `src/lib`) | PASS: 51 suítes, 567 testes | Busca, `origin.ts`, detalhe fixo, cartão "Do scanner", fallback de 5 s e 429 verdes. Avisos de `act()` em `session-real.ts` já existiam. |
| Jest `src/content` (`prohibited-terms`), `src/features/real` (`real-lint`), `middleware` | PASS: 21 suítes, 277 testes | Varredura de termos proibidos, lista fechada de dependências e CSP sem mudança e verdes. |
| `tsc --noEmit`, `eslint` (scanner, dashboard, auth, bots), `prettier --check` | PASS, sem saída de erro | Sem `style=` nem texto solto em `aria-label`, `title` ou `placeholder` nas telas tocadas (grep sem ocorrência). |
| `node --test 'scripts/load/*.test.mjs'` | PASS: 149 testes | Mistura por `n`, `CH`/`PR` fixos, cruzamentos, duração mínima de 270 s, sonda e portões cobertos. |
| `git status` em `middleware`, `package.json`, `.github/`, `scripts/verify.sh`, `apps/admin` | sem mudança | Regras duras respeitadas: CSP, dependências, workflows e `verify.sh` intactos. |
| Contagem de casos do `verify.sh` (111) | não reexecutada | Informada no resumo (`playwright test --list`); nenhum caso apagado no diff (`it`, `test`, `@Test`: só renomeações listadas). Conferir na CI. |
| `mvnw verify`, e2e, `verify.sh` | não executados | Proibidos pelo pedido; a prova é a CI (ver o último achado). |

### Summary

A busca no servidor respeita C1 e C2: aparo, 1 a 44 caracteres, mensagem fixa sem eco do valor, `starts_with(lower(symbol), lower(:searchPrefix))` sem `unknown` ou `t.mint = :searchMint`, tudo com parâmetros ligados, e `filtersDigest` só muda com busca. No web, o termo nunca vai ao endereço nem ao histórico, o campo não tem `name`, o envio sempre cancela a navegação, o `?search=` do endereço sai por `router.replace`, o 429 respeita o `Retry-After`, e `origin.ts` só ganhou o caminho exato `/bots/new`, com os recusados antigos (`//`, `\`, `%2F%2F`) mantidos no teste. O painel faz uma leitura única `limit=4` com fallback de 5 s sem soma de modos, e a carga e a política de ajuste de testes estão em ordem. Restam só achados menores, e a prova de cobertura e do `verify.sh` depende do run verde da CI.
