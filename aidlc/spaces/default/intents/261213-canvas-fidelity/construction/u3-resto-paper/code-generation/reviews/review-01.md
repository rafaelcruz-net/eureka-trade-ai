## Review

**Verdict:** READY
**Reviewer:** aidlc-architecture-reviewer-agent
**Date:** 2026-12-15
**Iteration:** 1
**Verdict Dictated:** no

### Findings

| ID | Severity | Location | Finding | Required action | Status |
|---|---|---|---|---|---|
| R-01 | Minor | apps/web/src/features/bots/BotDetail.tsx > fetchBotPnl (ternários em setBotPnl, linhas ~128-130 e ~164-168) | Os dois ramos de `market === 'PAPER' ? {...} : {...}` são idênticos (`{ market, load: ... }`). Não há erro de comportamento, mas o ternário morto esconde a diferença real entre os dois modos e convida a um erro futuro de soma ou de unidade. | Trocar os ternários por uma única atribuição `setBotPnl({ market, load: ... })`. | New |
| R-02 | Minor | apps/web/e2e/zz-u2-screen-width/screen-width.spec.ts > caso W7 (`bot-shortcuts` com `toHaveCount(0)`) | O caso passou a afirmar a ausência da barra de atalhos e a presença de `bot-header` e `bot-summary-cards`. É coerente com Q7 e o caso não foi apagado, mas é uma troca de afirmação, não só de texto. | Manter a troca listada no resumo da Unit como mudança de comportamento decidida pelo fundador. Conferir no run do `ci` que a medida de 360 px continua cobrindo a tela. | New |
| R-03 | Minor | aidlc/spaces/default/intents/261213-canvas-fidelity/construction/u3-resto-paper/code-generation/code-summary.md > verificação | O Maven (`GuestOpenApiContractTest`, `BotSummaryModeTest`, `U7ContractsTest`, `RouteRegistryTest`) e o `verify.sh` não rodaram nesta revisão, por restrição do despacho. O diff de API é pequeno e coerente: o campo é opcional, o enum bate com o de `BotSummaryView` e a assinatura `of(Bot, Instant)` não mudou. Esse contrato só tem prova pelo run verde do `ci`. | Antes de aprovar o ponto de controle, exigir o run verde do `ci` do commit (jobs `backend`, `contract`, `smoke`, `e2e`). | New |

### Verificações feitas

- `selectionKind` (item 1): `BotSummaryView.of(Bot, Instant)` mantém a assinatura e lê `bot.selection().kind().name()` do bot já carregado, sem consulta nova. No OpenAPI o campo está em `BotSummary`, com enum `DISCOVERY|CUSTOM_RULES|TOKENS`, e não entra em `required`. `GuestOpenApiContractTest` e `BotSummaryModeTest` foram ajustados. `schema.d.ts` foi regenerado. O tipo `selection-kind.ts` tem o parse com queda segura e existe teste do `envelopes` descartando o campo. O isolamento de tenant não mudou.
- Assistente (item 2): `wizard-next-1` chama `saveSelection` (passo 1 do servidor) e só então faz `router.replace` quando a entrada tinha `kind`, `chain` ou `mint`. `wizard-next-2` chama `checkBalance`, que não salva. `wizard-next-3` chama `saveLimitsAndValidate`, que salva o passo 2 e, só se esse der certo, o passo 3. A ordem é preservada e uma falha do passo 3 mantém a tela. A `entryQuery` é lida uma vez por `botId` (`useRef` com a chave `botId`), e `fetchDraft` não depende mais de `scanQuery`, então o `replace` não relê o rascunho. O caminho REAL e o aceite continuam (`real-limits-continue` e `wizard-next-3` na revisão com aceite). O h2 `sr-only` mantém o `id` e o `data-testid`, e o foco vai ao primeiro campo ou ao h3 da revisão.
- Specs de ponta a ponta que dirigem o assistente (`u9-dashboard`, `zz-bot-deletion`, `zz-real-discovery`) seguem a sequência nova sem mudança. PAPER: next-1, next-2, next-3, start. REAL: next-1, `real-limits-continue`, aceite, next-3, start.
- Detalhe do bot (item 3): `getPnlByMode` falho ou `status !== 'AVAILABLE'` vira `kind: 'error'`, nunca zero. O REAL não chama `getPnl` nem `listBotTrades`. O PAPER lê `listBotTrades(botId, { limit: 1 })` e usa `total` da página. A leitura roda uma vez por `market` e por `revision`. Os 12 casos do `DetailShortcuts` foram para o `BotDetail.test.tsx`: o arquivo foi de 29 para 49 casos.
- P&L (item 4): os cartões de cada modo são separados (`PnlModeBlock`), sem soma entre modos. O REAL usa `SolAmount` (money.ts). O cartão "Taxas" do PAPER mostra "desconhecido" quando o texto não é decimal exato. A linha de taxas do REAL continua (Q20).
- Texto legal (item 5): a frase da entrada confere com o canvas (`neverAskSecret` e a linha 121 do catálogo, ambas "Nunca pedimos sua frase secreta nem sua chave privada."), conforme o fundador confirmou. Os testes da conta, da entrada, do novo aceite e dos dados pessoais passam.
- Política de testes (item 6): a contagem de `test()` dos 6 specs de ponta a ponta ajustados é igual à de HEAD (1/1/1/3/20/9), compatível com os 111 casos declarados. Nenhum arquivo de teste Jest perdeu caso: todos os alterados cresceram, e só o `DetailShortcuts.test.tsx` saiu, com os casos movidos. Nenhum spec lê "Abrir" ou "Retomar" da lista de bots. Os `data-testid` e os `id` foram mantidos, exceto os trocados de propósito e listados (`account-real-mode` e `bot-shortcuts` agora esperados ausentes).
- Regras duras (item 7): não há `style=` nos componentes tocados. Não há diff em `package.json`, lockfile, `pom.xml`, `scripts/`, `.github/` ou middleware. O `prohibited-terms-scan` e o `lint-rules` passam. Prettier limpo.

### Validation Tool Results

| Tool | Result | Interpretation |
|---|---|---|
| tsc --noEmit (apps/web) | PASS, sem erro | Tipos coerentes com o `schema.d.ts` regenerado. |
| jest (bots, pnl, account, auth, reacceptance, legal, data-requests, dashboard, lib) | PASS: 89 suítes, 1074 testes | Inclui `prohibited-terms-scan`, `lint-rules`, `real-lint` e os testes de contraste e paridade em `lib`. |
| eslint (bots, pnl, account, auth, reacceptance, lib/i18n) | PASS, sem saída | Regras de `style` e `no-danger` respeitadas. |
| prettier --check (arquivos alterados e novos) | PASS | Formatação conforme. |
| Maven, verify.sh, Playwright | Não rodados (restrição do despacho) | Ver o achado Minor sobre a prova pelo `ci`. |

### Summary

Não achei Critical nem Major. A Unit cumpre os contratos: `selectionKind` é opcional e calculado sem consulta nova, a ordem de gravação do assistente está correta, os modos nunca são somados, falhas aparecem como erro e não como zero, e nenhum caso foi apagado. Restam três pontos Minor, e o contrato Java só tem prova pelo run verde do `ci`.
