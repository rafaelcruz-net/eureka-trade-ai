## Review

**Verdict:** READY
**Reviewer:** aidlc-architecture-reviewer-agent
**Date:** 2026-12-14
**Iteration:** 1
**Verdict Dictated:** no

### Findings

| ID | Severity | Location | Finding | Required action | Status |
|---|---|---|---|---|---|
| R-01 | Minor | aidlc/spaces/default/intents/261213-canvas-fidelity/construction/u3-resto-paper/nfr-design/performance-design.md > "Leituras e gravações por tela", linha "NFR13.2 — detalhe" | A leitura `listBotTrades` sai do `TradesPanel` para o `BotDetail`. Hoje o `TradesPanel` recebe `key={`trades-${revision}`}` (BotDetail.tsx linha 439) e por isso lê de novo depois de cada comando. O desenho não diz quando o `BotDetail` repete essa leitura. Se ela ficar só na abertura, o cartão "Ordens PAPER" e o painel de ordens ficam velhos depois de Retomar, Pausar ou Encerrar. Se ela entrar no `fetchBot`, a contagem "chamada uma vez" do teste precisa dizer que vale por abertura. | Escrever que `fetchBot` (ou um efeito atrelado a `revision`) repete `listBotTrades` e que o retry do cartão chama `fetchTrades`. Acrescentar ao `BotDetail.test.tsx` um caso: depois de um comando, `listBotTrades` é chamada de novo e o total é atualizado. | New |
| R-02 | Minor | aidlc/spaces/default/intents/261213-canvas-fidelity/construction/u3-resto-paper/nfr-design/logical-components.md > "Isolamento e raio de impacto" e security-design.md > "Campo `selectionKind`: do servidor à tela" | O desenho fala em três serializações do `BotSummary` (lista, canal ao vivo, corpo idempotente). `BotSummaryView.of` tem mais dois chamadores: `BotDeletionService` linha 435 (resposta de exclusão e desfazer) e `BotDtos.BotDetailDto.of` linha 409. Os dois ficam fora do raio de impacto e do teste. O `BotDetailDto` copia campo a campo e não leva `selectionKind`, o que é correto porque o detalhe usa `tokenSelection`, mas isso não está escrito. | Listar os cinco chamadores. Registrar que o detalhe não ganha o campo de propósito. Fazer o `BotSummaryModeTest` ou o `BotDeletionControllerIT` cobrir a resposta de exclusão e de desfazer com o campo presente. | New |
| R-03 | Minor | aidlc/spaces/default/intents/261213-canvas-fidelity/construction/u3-resto-paper/nfr-design/security-design.md > NFR15.4 "lista" | `apps/web/src/lib/api/guest-api.ts` já exporta `SelectionKind = NonNullable<BotTokenSelection['kind']>` e o `BotWizard` já tem `kindOf`. O desenho cria `SELECTION_KINDS` e `selectionKindLabel` sem dizer como se relacionam com eles. Existiriam duas listas fechadas do mesmo enum, e uma delas pode divergir. | Dizer que `SELECTION_KINDS` reaproveita o tipo `SelectionKind` e que o wizard e a lista usam a mesma função. Ou justificar por que são separados, já que um vem do `BotSummary` e o outro do `TokenSelection`. | New |
| R-04 | Minor | aidlc/spaces/default/intents/261213-canvas-fidelity/construction/u3-resto-paper/nfr-design/performance-design.md > "Leitura única do rascunho no assistente", item 1 | `entryQuery` num `useRef` inicializado na primeira renderização fica velho se o componente for reaproveitado com outro `botId`, porque `botId` continua nas dependências de `fetchDraft` e o `ref` não é refeito. Além disso, o texto fala "Etapa 3 continua aberta" sem lembrar que, no REAL, a etapa 3 é "Limites REAL da conta" (rules.md linha 199). | Reiniciar `entryQuery.current` quando `botId` muda, ou registrar que a rota remonta o componente. Trocar "Etapa 3" por "a etapa seguinte à de seleção" ou citar os dois modos. | New |

### Validation Tool Results

| Tool | Result | Interpretation |
|---|---|---|
| Cobertura de `traceability.json` contra os NFR de `nfr-requirements` (performance, security, tech-stack) | PASS: os 34 IDs (NFR1.1, 1.3, 1.4, 2.1, 3.1, 3.2, 4.3, 7.1 a 7.3, 9.1, 10.4 a 10.6, 11.1, 12.1 a 12.4, 13.1 a 13.4, 14.1 a 14.3, 15.1 a 15.8) constam, todos `OK`, e cada linha aponta uma seção que existe | Nenhum NFR sem controle. Cada controle tem um teste nomeado, ou está na lista "Controles só de revisão". |
| Conferência com o código de `abaf309` | PASS com ressalvas | `BotSummaryView.of(Bot, Instant)` é pura. `Bot` troca seleção nula por `TokenSelection.empty()`. `SelectionKind` tem DISCOVERY, CUSTOM_RULES e TOKENS. `BotCommandService:995` serializa `BotSummaryView.of`. O `CATALOGS` do `prohibited-terms.test.ts` tem os 11 catálogos citados e o teste de lista fechada trava um catálogo novo. `TradesPanel` só roda no PAPER (`!real`, linha 439). O `catch { setPositions([]) }` existe nas linhas 180 e 191. `fetchDraft` depende de `scanQuery` na linha 174. `ThemeScript` continua sendo o único `dangerouslySetInnerHTML` previsto. Os textos legais do convite já aparecem por extenso antes das caixas. As ressalvas são os achados acima. |
| Alterações de pacote, CSP e estilo | PASS | O desenho não muda `middleware.ts`, `package.json`, `pom.xml`, `.github/workflows/` nem os quatro guardas de segurança. Mantém `forbid-dom-props` e a checagem de `[style]` nos testes novos. |

### Summary

O desenho é implementável e cobre todos os NFR da U3. O `selectionKind` custa zero consultas, o contrato é fechado por teste (reflexão contra o enum e `GuestOpenApiContractTest`), `unknown` é tratado em cada cartão e PAPER e REAL ficam em ramos separados. Os quatro achados são Minor, sem bloqueio: o refresh de `listBotTrades` depois de um comando, os dois chamadores de `BotSummaryView.of` que o desenho não lista, a duplicação da lista do enum no app web e o `useRef` do endereço do assistente.
