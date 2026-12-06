## Review

**Verdict:** READY
**Reviewer:** aidlc-architecture-reviewer-agent
**Date:** 2026-12-06T20:15:47Z
**Iteration:** 2
**Verdict Dictated:** no

### Findings

| ID | Severity | Location | Finding | Required action | Status |
|---|---|---|---|---|---|
| R-01 | Major | aidlc/spaces/default/intents/261206-frontend-redesign/construction/u1-web-foundation/functional-design/functional-spec.md > F4 passo 3; rules.md > BR1.20 | O spec de CSP precisa abrir um Select do Radix, mas nenhuma tela da U1 tem um. O texto cita um "seletor de período do painel", que não existe: `DashboardModeCards.tsx` chama `getPnlByMode` com `period: { kind: 'ALL' }` fixo e não há controle de período no painel. Os filtros do scanner continuam `<select>` nativo (BR1.8). O passo 3 acaba em "usa o primeiro Select do Radix que existir", o que pode ser nenhum, e então o AC1.5.1 e a prova da trava de rolagem do Select não se cumprem. | Definir de forma concreta onde o Select do Radix aparece na U1 (um controle que nenhum spec nem teste dirige, ou um host de teste explícito e permitido). Reescrever o passo 3 sem a alternativa em aberto. | Resolved (reviewer) |
| R-02 | Major | aidlc/spaces/default/intents/261206-frontend-redesign/construction/u1-web-foundation/functional-design/functional-spec.md > seção 3, linha W3; frontend-components.md > hierarquia ScannerScreen | O "ícone de cobertura" com Tooltip do Radix é descrito como existente, mas hoje a cobertura é só texto em `ScannerTable.tsx` (`scanner-coverage-<id>`, cabeçalho com `title`). É um elemento novo, sem texto no catálogo, sem `aria-label` e sem lugar na tabela, e contradiz BR1.15 ("só o visual muda"). F4 passo 2 depende dele. | Especificar o ícone: posição, nome acessível e texto vindos do catálogo i18n, e a regra de que o `data-testid` e o texto da célula existentes não mudam. Ou escolher um elemento que já existe como gatilho do Tooltip. | Resolved (reviewer) |
| R-03 | Major | aidlc/spaces/default/intents/261206-frontend-redesign/construction/u1-web-foundation/functional-design/rules.md > BR1.18; functional-spec.md > seção 2 | BR1.18 exige esqueleto depois de 150 ms, Alert destrutivo com `correlationId` e "estado vazio com a ação principal" em W1 a W3. A seção 2 diz que o erro só volta a carregar "onde hoje há Tentar de novo" e não define o conteúdo, o texto ou a ação principal do vazio de cada tela, nem qual mecanismo mede os 150 ms. Isso pode conflitar com os textos e `data-testid` que BR1.15 e as regras do time mandam manter. | Listar por tela (W1, W2, W3) o estado vazio e o de erro hoje existentes e o que muda. Dizer que textos vêm do catálogo existente e onde mora o temporizador de 150 ms. Dizer se alguma ação principal é nova. | Resolved (reviewer) |
| R-04 | Minor | aidlc/spaces/default/intents/261206-frontend-redesign/construction/u1-web-foundation/functional-design/rules.md > BR1.10 | A regra cita o pacote get-nonce como dependência permitida. Ele é transitivo do Radix e só vira dependência direta se o código o importar. A lista fechada de dependências não deve aceitar um pacote que o app não declara. | Na geração de código, incluir get-nonce na lista fechada só se for dependência direta. Caso contrário, remover a menção. | New |

> R-01 Reviewer note: O passo 3 do F4 agora usa o Sheet em 390 px, sem alternativa aberta. A seção F4 e a BR1.20 dizem que a Unit que trouxer o primeiro Select ou Tooltip amplia o spec. O FeedbackButton existe em AppShell.tsx e FeedbackButton.tsx, então o passo 2 é executável.

> R-02 Reviewer note: O ícone de cobertura saiu da U1. A seção 3 (W3) e o frontend-components.md mantêm a coluna de cobertura como hoje, com o texto e o data-testid scanner-coverage-<id>, sem elemento novo. Isso é coerente com a BR1.15.

> R-03 Reviewer note: A seção 2 do functional-spec.md lista por tela os estados de carregando, erro e vazio com os data-testid e roles de hoje. A BR1.18 proíbe estado, texto, ação, temporizador e correlationId novos. Os ids citados existem em apps/web/src (LoginScreen, BotsCard, CardError, ScannerScreen).

### Validation Tool Results

| Tool | Result | Interpretation |
|---|---|---|
| (nenhuma ferramenta de validação listada) | n/a | Conferi à mão os data-testid dos estados e a existência do FeedbackButton em apps/web/src. |

### Summary

Os três achados anteriores estão corrigidos. Os fluxos, as regras e os componentes são coerentes entre si e com o código atual do apps/web. Resta só uma observação menor sobre get-nonce, e uma Unit pode ser implementada a partir deste desenho sem perguntas ao arquiteto.
