## Review

**Verdict:** READY
**Reviewer:** aidlc-architecture-reviewer-agent
**Date:** 2026-12-15
**Iteration:** 1
**Verdict Dictated:** no

### Findings

| ID | Severity | Location | Finding | Required action | Status |
|---|---|---|---|---|---|
| R-01 | Major | aidlc/spaces/default/intents/261213-canvas-fidelity/construction/u4-real-web/nfr-design/performance-design.md > Qualidade conferida na CI, linha NFR9.1 | O desenho diz que as setas herdam `text-gain`/`text-loss` "já no contraste". O teste de contraste (`lib/theme/contrast.ts`, `TEXT_PAIRS`) confere `gain` e `loss` só sobre `background`, `card` e `popover` (`SURFACES`). O valor realizado e o não realizado do `RealPnlCard` ficam em `dd` dentro de `realInsetClasses`, que é `bg-muted`. Nenhum par `gain`/`loss` sobre `muted` é testado, nas duas paletas. A seta e o texto colorido do P&L REAL ficam sem guarda de contraste na superfície em que realmente aparecem. | Acrescentar ao desenho o par `gain`/`loss` sobre `muted` nas duas paletas, no `TEXT_PAIRS` do contraste do `apps/web` (e a mesma lista no admin, pela paridade), antes de a tela usar a superfície. Se algum par reprovar, o ajuste de cor volta ao fundador. Corrigir a frase "já no contraste". | New |
| R-02 | Minor | aidlc/spaces/default/intents/261213-canvas-fidelity/construction/u4-real-web/nfr-design/performance-design.md > Suíte de provas, linha NFR4.3 | A linha diz que W15, W17, W18, W19 e W20 "continuam esperando `real-overview-balance`, `real-withdraw`, `real-mode-selector` e `real-orders-tabs`, que ficam no DOM". No `captures.spec.ts` de hoje, o auxiliar `real()` aceita também `real-unavailable` e `real-activation-terms`. O workflow `captures` e o `docker-compose` padrão não ligam o REAL (só `infra/docker-compose.real.yml` liga). Sem o REAL ligado, essas cinco capturas fotografam "O REAL ainda não está disponível", não as telas redesenhadas. Só a W16 ganha o mock por `page.route`. A comparação lado a lado de `WebReal`, `WebRealSaque`, `WebRealModo` e `WebRealOrdens` no fim do intent corre o risco de não ver a tela nova. | Registrar no desenho em que estado cada captura W15 a W20 cai no ambiente do `captures`. Ou estender o mesmo mock de liberação e carteira (só `GET`, não-`GET` abortado, `unroute` no `finally`) às demais capturas, ou registrar que o fundador sabe que elas mostram o estado indisponível. | New |

### Validation Tool Results

| Tool | Result | Interpretation |
|---|---|---|
| Rastreabilidade (`nfr-design/traceability.json` contra os NFR de `nfr-requirements`) | 34 de 34 ids NFR cobertos (NFR1.1 a NFR15.10), todos `OK` | Cada NFR tem controle e teste nomeado; nenhum órfão |
| Conferência no código (`money.ts`, `RealPnlCard.tsx`, `eslint.config.mjs`, `ActivationScreen.tsx`, `MoneyConfirmDialog.tsx`, `prohibited-terms.test.ts`, `contrast.ts`, `captures.spec.ts`) | `signOfLamports` e `LamportsSign` existem e são a regra única do sinal. `REAL_FILES` cobre `features/real/**`, então `ActivationSteps` fica dentro das proibições de ponto flutuante e `localStorage`. `features/real/messages.ts` está em `CATALOGS`. `ConsentStep` só abre o diálogo antes de qualquer desafio, então "Cancelar" não deixa estado parcial. O diálogo aberto cobre o link e o `onClose` fica travado enquanto envia. As leituras por tela batem com `RealArea` e `OverviewScreen` (`release`, `wallet`, `pnl`) | As afirmações de comportamento sem mudança, valores só pelo `money.ts`, sem soma de modos, `unknown` tratado antes do sinal, sem pacote, CSP nem estilo novos e saque nunca escondido se sustentam |

### Summary

O desenho é implementável sem perguntas ao arquiteto. Cada NFR da U4 tem controle concreto e teste nomeado, e nenhuma mudança de comportamento do REAL (ativação, assinatura, saque, limites, modo, saídas, CSV) entra escondida. Há um Major: o contraste de `gain` e `loss` sobre `bg-muted`, onde ficam as setas e os valores do P&L REAL, é afirmado mas não é testado hoje. Há também um Minor: as capturas W15 e W17 a W20 podem fotografar só o estado "indisponível".
