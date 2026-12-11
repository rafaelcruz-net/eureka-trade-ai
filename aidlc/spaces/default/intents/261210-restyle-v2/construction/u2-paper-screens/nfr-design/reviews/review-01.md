## Review

**Verdict:** READY
**Reviewer:** aidlc-architecture-reviewer-agent
**Date:** 2026-12-11T01:05:48Z
**Iteration:** 1
**Verdict Dictated:** no

### Findings

| ID | Severity | Location | Finding | Required action | Status |
|---|---|---|---|---|---|
| R-01 | Major | aidlc/spaces/default/intents/261210-restyle-v2/construction/u2-paper-screens/nfr-design/performance-design.md > Largura em 360 px (NFR7.2) | O NFR7.2 exige um "teste Jest da classe do selo" para o selo neutro de `unknown` com motivo, mas o desenho não define esse teste. A seção Cobertura só lista os testes dos dois selos de estado. A prova de `whitespace-normal` ficaria só nas capturas, que são manuais e fora do `verify.sh`. O `zz-u2-screen-width` não garante a prova: a conta do smoke provavelmente não gera `unknown` com motivo em W4, W8 e W7. | Nomear no desenho o teste Jest que confere `whitespace-normal` e o texto do motivo no selo neutro de `BotList`, `SignedValue`, `PnlModeBlock` e `LastCycleTokens`. Dizer também se algum spec de 360 px exercita esse caso. | New |
| R-02 | Major | aidlc/spaces/default/intents/261210-restyle-v2/construction/u2-paper-screens/nfr-design/security-design.md > Textos e marcadores lidos pelos specs (NFR5.2) | O desenho garante o `data-testid` só nos selos de estado. Hoje `BotList`, `LastCycleTokens`, `PnlModeBlock` e `SignedValue` renderizam o `unknown` num `<span className={unknownValueClasses} data-testid=… data-status="UNKNOWN">`. O NFR5.2 protege o `data-status`. Ao passar esses spans para o selo neutro, nada diz que `data-testid`, `data-status="UNKNOWN"` e o texto saem iguais no `Badge`. Também não diz o que acontece com o prefixo "? " de `LastCycleTokens`, que conflita com "nenhum prefixo ou ícone entra no selo". | Acrescentar ao desenho a regra de migração desses quatro pontos: o `Badge` neutro leva o mesmo `data-testid` e o mesmo `data-status`, o texto não muda, e o destino do "?" fica decidido. Cobrir com teste Jest. | New |
| R-03 | Minor | aidlc/spaces/default/intents/261210-restyle-v2/construction/u2-paper-screens/nfr-design/security-design.md > Sinônimos do selo (NFR10.1) | O `badge-variants.test.ts` procura só o literal `variant="state"`, `"simulated"` ou `"unknown"`. Ele não pega `variant={cond ? 'state' : …}` nem `badgeVariants({ variant: 'state' })`. Não varre `features/auth`, onde está o `InviteScreen` (W10). Hoje há `variant="state"` em `BotsShell`, `BotTradesTable`, `LedgerList`, `PnlDeletedRow` e `PnlScreen`. Isso é suficiente para o guarda detectar regressão, mas a lacuna é real. | Ampliar o regex para aspas simples e para expressão. Incluir `features/auth` na varredura, ou registrar por que ficou fora. | New |
| R-04 | Minor | aidlc/spaces/default/intents/261210-restyle-v2/construction/u2-paper-screens/nfr-design/performance-design.md > Largura em 360 px, prova no tema escuro | A inferência "largura do claro vale para o escuro" é aceitável: os dois blocos de `theme.css` declaram os mesmos nomes, e raios e fontes são fixos e comuns. Mas é uma inferência, e o `whitespace-normal` num selo `w-fit shrink-0` não quebra palavra longa sem espaço (um motivo com identificador). O NFR3.1 no escuro também tem prova só indireta. | Registrar que a prova do escuro é indireta e aceita, por decisão explícita do fundador. Considerar `[overflow-wrap:anywhere]` no selo de motivo. | New |
| R-05 | Minor | aidlc/spaces/default/intents/261210-restyle-v2/construction/u2-paper-screens/nfr-design/performance-design.md > Cobertura | O texto diz que um estado novo "cai em `neutral`" e, na mesma frase, que o `Record<BotState, …>` "falha na compilação". O Jest do `next/jest` (SWC) não verifica tipos; só o `tsc` da CI pega. O comportamento em tempo de execução (fallback) e a garantia em tempo de compilação ficam misturados. | Separar os dois comportamentos e dizer qual passo (type-check da CI) garante cada um. Dizer também se `DataRequestStatusBadge` tem o mesmo fallback. | New |

### Validation Tool Results

| Tool | Result | Interpretation |
|---|---|---|
| Verificação manual no código de `apps/web` | `badge.tsx` tem `whitespace-nowrap` na base e o `cn` usa `tailwind-merge`, então `whitespace-normal` por `className` sobrescreve (o `AssessmentPanel` e o `OrderStateBadge` já fazem assim). `TableScroll` existe e é usado em `features/pnl` e `features/bots`. Os sinônimos `state`, `simulated` e `unknown` seguem no `badge.tsx`. O `zz-u2-screen-width` existe e está no `verify.sh`, cobrindo W4 a W14. O `jest.config.ts` tem 80% de linhas e não será alterado. | As premissas do desenho se confirmam no código. As lacunas são de cobertura de teste e de migração dos pontos de `unknown`. |
| traceability.json | Os onze NFRs upstream (NFR3.1 a NFR12.1) têm linha OK, sem órfãos. | Completo contra os requisitos. A linha do NFR7.2 aponta um alvo cujo teste o desenho não descreve. |

### Summary

O desenho é implementável e coerente com o código atual: `whitespace-normal` é a sobrescrita certa, `TableScroll` existe e o guarda dos sinônimos faz sentido. Há dois Major, abaixo do limite de bloqueio (mais de dois): o teste Jest do NFR7.2 não está descrito, e a migração de `data-testid` e `data-status` dos pontos de `unknown` para o selo neutro não está desenhada. Os dois devem ser fechados antes ou durante a geração de código.
