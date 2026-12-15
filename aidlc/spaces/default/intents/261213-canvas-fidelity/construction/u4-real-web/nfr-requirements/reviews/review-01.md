## Review

**Verdict:** READY
**Reviewer:** aidlc-architecture-reviewer-agent
**Date:** 2026-12-15
**Iteration:** 1
**Verdict Dictated:** no

### Findings

| ID | Severity | Location | Finding | Required action | Status |
|---|---|---|---|---|---|
| R-01 | Major | aidlc/spaces/default/intents/261213-canvas-fidelity/construction/u4-real-web/nfr-requirements/security-requirements.md > NFR15.6 (coluna "Como é conferido"); tech-stack-decisions.md > linha "Valores do REAL" | O requisito diz que `bigint` só existe dentro do `money.ts` e que o ESLint das pastas do REAL proíbe `BigInt` e literal `bigint` fora dele. Isso não bate com o código do commit `710a851`. O bloco do ESLint das pastas do REAL (`REAL_FILES` em `apps/web/eslint.config.mjs`) proíbe `Number(`, `+` unário, `toFixed`, `parseFloat`, `parseInt`, `Math.round/floor/ceil`, `localStorage`, `sessionStorage`, `console` e as bibliotecas de transação. A proibição de `BigInt` e de literal `bigint` (`NO_BIGINT_SYNTAX`) só vale para `features/pnl` e `app/pnl`. As telas do REAL já usam o tipo `bigint` (`DepositWithdrawScreen` em `Pending`, `OverviewScreen` em `cells`, `OrdersScreen`, `OrderStateBadge`, `realPnlColorClasses`). O requisito "valores só por `money.ts`, sem ponto flutuante" fica então sem um guarda nomeado na parte do `bigint`, e quem implementar pode copiar a frase errada para o resumo da Unit. | Reescrever NFR15.6 e a linha "Valores do REAL" com o que o código impõe de fato: formatar e ler SOL só por `money.ts`; nada de `Number(`, `+` unário, `toFixed`, `parseFloat`, `parseInt` nem `Math.round/floor/ceil` nas pastas do REAL (ESLint, `REAL_SYNTAX`/`REAL_PROPERTIES`); `BigInt(` e literal `bigint` não são proibidos nas telas do REAL. Nomear o guarda de cada parte. Para a seta, exigir um caso Jest que prove que o sinal vem de `signOfLamports`/`lamportsSign` (por exemplo, valor acima de 2^53). Se a intenção for proibir `BigInt` e literal `bigint` nas pastas do REAL, registrar como decisão do responsável, porque mexe em teste de segurança que lê o código. | New |
| R-02 | Minor | aidlc/spaces/default/intents/261213-canvas-fidelity/construction/u4-real-web/nfr-requirements/performance-requirements.md > NFR13.1 | Não há teto numérico para o JavaScript das telas do REAL; a Unit aponta só a ausência de pacote e de fonte novos (mesma decisão da U2 e da U3). A meta é estrutural e não mede peso. | Aceitável pelo precedente. Pedir que o resumo da Unit registre que nenhum pacote nem fonte entrou, em vez de uma medida. | New |
| R-03 | Minor | aidlc/spaces/default/intents/261213-canvas-fidelity/construction/u4-real-web/nfr-requirements/performance-requirements.md > NFR1.1 e traceability.json > NFR1 | A referência é "111 ou mais" (medida no fim da U2), enquanto `requirements.md` NFR1.1 diz "pelo menos 110". A diferença de 1 caso é explicável, mas o requisito de origem não foi atualizado. | Citar a medida do commit de partida da U4 (`playwright test --list`) no resumo da Unit, para que o 111 deixe de depender só da memória da U2. | New |

### Validation Tool Results

| Tool | Result | Interpretation |
|---|---|---|
| Conferência manual de `CATALOGS` em `apps/web/src/content/prohibited-terms.test.ts` | `features/real/messages.ts` está na lista fechada | O caminho do catálogo no NFR14.1 está correto, e o guarda de `*messages.ts` novo existe. |
| Conferência dos testes nomeados (AppShell "hides the item with the REAL off", DepositWithdrawScreen "works with the REAL off…" e "with the kill switch…", `money.test.ts` "+ for gains…", `real-lint.test.ts` "refuses a style…", `browserStorageText` em `test-support.tsx`) | Todos existem | As ligações invariante-teste de NFR15.1 a NFR15.5 e NFR15.8 resolvem. |
| Conferência do ESLint do REAL (`localStorage`, `sessionStorage`, `console`, `parseFloat`, `toFixed`, bibliotecas de transação) | Presentes em `REAL_FILES` | Confirma NFR15.1; refuta apenas a parte de `BigInt` e literal `bigint` (achado Major). |
| Conferência de rastreabilidade (`traceability.json`) | NFR1 a NFR15 cobertos ou N/A com justificativa; sub-IDs explicados | Sem ID órfão. |

### Summary

A Unit é só visual, e os invariantes do REAL (desligado por padrão, saque sempre disponível, sem soma de modos, `unknown` nunca zero, sem armazenamento, sem pacote nem servidor novo) estão ligados a testes nomeados que existem no código. O único defeito relevante é a afirmação de que o ESLint proíbe `bigint` fora do `money.ts` nas pastas do REAL, que o código não impõe. Com isso corrigido na redação, a Unit é implementável sem adivinhar.
