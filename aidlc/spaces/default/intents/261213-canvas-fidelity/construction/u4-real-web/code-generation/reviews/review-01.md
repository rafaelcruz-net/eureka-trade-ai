## Review

**Verdict:** READY
**Reviewer:** aidlc-architecture-reviewer-agent
**Date:** 2026-12-15
**Iteration:** 1
**Verdict Dictated:** no

### Findings

| ID | Severity | Location | Finding | Required action | Status |
|---|---|---|---|---|---|
| R-01 | Minor | aidlc/spaces/default/intents/261213-canvas-fidelity/construction/u4-real-web/code-generation/code-summary.md > nota sobre performance-design.md e security-design.md | O resumo registra que o NFR4.3 e o NFR15.10 dizem que o servidor do `captures` sobe com o REAL desligado, o que está errado (o `run-captures.sh` usa a camada `docker-compose.real.yml`). O erro continua nos artefatos de design e só está anotado no resumo. | Antes da publicação, corrigir a frase nos dois artefatos de design ou apontar a correção a partir deles. Não bloqueia: o código das rotas simuladas não depende dessa premissa. | New |
| R-02 | Minor | apps/web/src/features/real/screens/OverviewScreen.tsx > CapSection (botão `real-cap-save`, classe `sm:mt-6.5`) | O alinhamento do botão usa um passo de espaçamento não padrão. O Tailwind v4 o aceita e o lint e o tsc passam, mas o alinhamento com o campo só se vê na captura. | Conferir na revisão visual do `captures` (W15) que o botão alinha com o campo em 1280 px. Sem mudança de código agora. | New |

### Validation Tool Results

| Tool | Result | Interpretation |
|---|---|---|
| `tsc --noEmit` (apps/web) | PASS, sem saída | Tipos corretos nas mudanças, inclusive `LamportsSign` em `messages.ts`. |
| `eslint src/features/real src/components` (apps/web) | PASS, sem saída | `react/forbid-dom-props` e `no-danger` sem violação; nenhum `style=` adicionado. |
| `jest` (features/real, shell, theme, lib/theme, i18n) | PASS: 30 suítes, 552 testes | Inclui `prohibited-terms`, `real-lint` e os testes de contraste com os pares novos `gain`/`muted` e `loss`/`muted`. |
| Contagem de casos `it()`/`test()` por arquivo de teste alterado | Nenhum arquivo perdeu caso (por exemplo, ActivationScreen 14→23, Overview 15→18, AppShell 27→27) | Nove títulos foram reescritos (RealBadge, OrderStateBadge, W15 e outros), mas cada caso continua. Os `it(` removidos no diff são renomeações, não apagamentos. |
| `git diff` de middleware, package.json, lockfiles, workflows, `e2e/` e `verify.sh` | Vazio | Nenhuma mudança fora de `apps/web/src/**`, `captures.spec.ts` e `apps/admin/src/lib/theme/contrast.ts`. O resumo mede 111 casos em 32 arquivos, igual à partida. |

### Resumo da verificação adversarial

1. **Sem mudança de comportamento do REAL.** O diff das fontes (sem testes) não adiciona nem remove nenhuma chamada a `api.*`, `realCall` ou `useMoneyAction`, e nenhum `disabled`, `onClick` ou condição de habilitação mudou. Só mudaram indentação (botão do consentimento e botão do teto) e classes. Os botões de saque seguem sem condição nova. A nota `real-withdraw-always` fica fora de qualquer ramo dos três botões. O "Cancelar" é um `Link href="/"` sem chamada, sem estado parcial, e some enquanto a confirmação está aberta. O REAL desligado por padrão não foi tocado.
2. **Dinheiro.** Os valores continuam só por `money.ts`. O diff não tem `Number`, `parseFloat`, `Math.` nem `toFixed` nas pastas do REAL. A seta vem de `signOfLamports` (`realPnlArrow`), com `aria-hidden`, e não há seta em zero nem em `unknown`. O teste usa `9007199254740993` e o negativo, ou seja, 2^53+1. Nenhuma soma PAPER+REAL entrou. O `unknown` continua em `noPrice` e `noData`.
3. **As duas contagens de leitura corrigidas descrevem comportamento que já existia.** `DepositWithdrawScreen.tsx` tinha `api.getRealRelease()` na linha 118 do HEAD e na 119 agora, com o mesmo `useEffect` da sondagem do novo aceite. O `RealArea` da tela não lê a liberação. A U4 não acrescentou nenhuma leitura. O ajuste de `AppShell.test.tsx` só troca a expectativa do selo do menu ("REAL" sem o glifo).
4. **Rotas simuladas do `captures`.** Respondem só `GET` por caminho exato (`release`, `bot-wallet`, `pnl`, `orders`). Todo outro método usa `route.abort()`, e os demais `GET` seguem com `route.continue()`. O `unroute` está num `finally`. Os dados são sintéticos (endereços e mints inventados em base58, instantes fixos) e não há chave nem carteira real. A W16 usa 404 `NONE` para chegar ao consentimento.
5. **Contraste.** `gain`/`muted` e `loss`/`muted` entram idênticos em `apps/web/src/lib/theme/contrast.ts` e `apps/admin/src/lib/theme/contrast.ts`. Nenhum arquivo de tema mudou. O `theme.test.ts` ganhou 1 caso e passa.
6. **Política de testes.** Nenhum caso apagado. Os `data-testid` e `id` foram mantidos, e o `real-withdraw-destination` segue com o texto "Sacar para: … (sua carteira principal)" dividido em duas partes do catálogo, sem mudar a frase. Os textos novos estão em `features/real/messages.ts`: `stepNames`, `alwaysAvailable`, `screenTitle`, `tabsLabel`, `tableLabel` e os demais. A varredura de termos proibidos passa. A busca por textos mudados em `apps/web/e2e` (`Ordens REAL`, `Salvar`, `Passo N de 3`, `Envie SOL`, `Sacar para`, `Data (seu fuso)`) não encontra leitura por nenhum spec.
7. **Regras duras.** Nenhum `style=` adicionado, CSP e middleware sem diff, nenhum pacote nem lockfile alterado.

### Summary

A U4 é mudança de marcação, texto e classes, sem nova chamada, sem lógica financeira nova e sem regressão nas barreiras do REAL (saque sempre disponível, REAL desligado por padrão, valores só por `money.ts`). Typecheck, lint e 552 testes Jest passam. Resta só a pendência de documentação do resumo e uma conferência visual no `captures`. Não rodei o `verify.sh` nem os specs de ponta a ponta, conforme o combinado; a prova deles é o run verde do `ci`.
