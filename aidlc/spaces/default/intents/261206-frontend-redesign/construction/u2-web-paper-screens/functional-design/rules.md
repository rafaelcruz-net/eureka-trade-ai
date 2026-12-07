# Regras — U2 `u2-web-paper-screens`

Base: `functional-design-questions.md` (Q1 e Q2), `inception/user-stories/stories.md` (US2.1 a US2.3, US5.1, US5.2), `inception/requirements-analysis/requirements.md`, `inception/refined-mockups/mockups.md` (W4 a W14), `inception/contract-design/contract-summary.md`, as regras da U1 (`construction/u1-web-foundation/functional-design/rules.md`, BR1.1 a BR1.24, que continuam valendo para toda tela migrada) e o `team.md`.

```yaml
rules:
  - id: BR2.1
    statement: The bot list (W4) shows each bot as a row of a Table inside TableScroll, with name, mode badge, state with text (pause reasons and restart time), P&L and today's actions, keeping every data-testid and data-* attribute of BotRow; no token selection column, because BotSummary has none (AC2.1.1 adjusted).
    category: constraint
    applies_to: WebScreens (BotList)
    trigger: render of /bots with at least one bot
    logic: IF the list has items THEN a Table with one row per bot; data-testid bots-list stays on the table and bots-row-<botId> on each row
    violation: Jest test of BotList or the e2e specs that read bots-list and bots-row-* fail
    source: FR3.1, FR3.2, FR3.3
  - id: BR2.2
    statement: The bot creation (W5, W6) keeps today's steps; each step sits in a Card with the progress in text ("Passo N de M"), and moving to a step puts the focus on the step title.
    category: constraint
    applies_to: WebScreens (BotCreate, BotWizard)
    trigger: the person moves forward or back in the wizard
    logic: IF a step opens THEN its Card shows "Passo N de M" and the h2 of the step receives the focus
    violation: Jest test of BotWizard fails
    source: FR3.1, FR3.3
  - id: BR2.3
    statement: The bot detail (W7) stays one page with every part visible, each part in a Card with an h2; no tab hides content (decision Q1, adjusting AC2.1.3).
    category: policy
    applies_to: WebScreens (BotDetail)
    trigger: render of /bots/[botId]
    logic: IF the detail renders THEN header and controls, filters and last cycle, result, limits and usage, and activity are all in the page; no Tabs component
    violation: the e2e specs that read bot-last-cycle*, bot-filter-default-*, bot-lines* and bot-state fail
    source: FR3.1, FR3.4, Q1
  - id: BR2.4
    statement: Below the header of the bot detail, a shortcut bar of links (Resumo, Filtros e último ciclo, Resultado, Limites e uso, Atividade) moves the focus to the h2 of the matching part; a shortcut shows only when its part is rendered.
    category: constraint
    applies_to: WebScreens (BotDetail)
    trigger: the person activates a shortcut by mouse or keyboard
    logic: IF a shortcut is activated THEN the page scrolls to the part and its h2 (tabIndex -1) receives the focus; IF a part does not render (for example REAL hides the PAPER-only parts) THEN its shortcut is absent
    violation: Jest test of BotDetail fails
    source: FR3.4, Q1
  - id: BR2.5
    statement: Every dialog of today in the U2 screens (deletion, REAL confirmation, selection edit, stop, limits edit, REAL close) keeps text, behaviour, steps and data-testid; only the look changes, through the base dialogs of U1.
    category: constraint
    applies_to: WebScreens (bots dialogs)
    trigger: a dialog opens
    logic: IF a dialog opens THEN it traps the focus and returns it to the opener on close; no new confirmation step
    violation: Jest tests of the dialogs or the e2e specs fail
    source: FR3.3
  - id: BR2.6
    statement: The UndoToast stays its own component, with the new look; it is not replaced by a toast library.
    category: constraint
    applies_to: WebScreens (BotList)
    trigger: a bot is deleted
    logic: IF the undo notice shows THEN it is the current UndoToast with Tailwind classes
    violation: closed dependency test or review
    source: FR3.3, NFR4
  - id: BR2.7
    statement: The P&L (W8) shows the blocks Simulado (US$) and Real (SOL) as separate Cards, never added, with the fixed disclaimer only in Simulado; the Real block shows only with REAL on, as today.
    category: constraint
    applies_to: WebScreens (PnlScreen)
    trigger: render of /pnl
    logic: IF the P&L renders THEN two Cards side by side from 1280 px and stacked below; no general total anywhere
    violation: the e2e spec zz-paper-real-unico and the Jest tests of PnlScreen fail
    source: FR3.2, FR3.6
  - id: BR2.8
    statement: Every gain or loss value shows the sign (+ or −) and the text, besides the color.
    category: constraint
    applies_to: WebScreens (SignedValue, PnlModeBlock, BotPnlLines)
    trigger: render of a P&L value
    logic: IF a value is a gain or a loss THEN its sign and text are present; color is never the only signal
    violation: Jest test of SignedValue fails
    source: FR3.2, NFR5
  - id: BR2.9
    statement: Account (W9), invite (W10, W11) and re-acceptance (W12) show their forms and texts in Cards, with today's content and visible labels; invite is a centered Card like sign-in.
    category: constraint
    applies_to: WebScreens (AccountScreen, InviteScreen, ReacceptanceScreen, DataRequestsSection)
    trigger: render
    logic: IF a form renders THEN every field has a visible Label; text and testids are today's
    violation: Jest tests of these screens or the e2e specs fail
    source: FR3.1, FR3.2
  - id: BR2.10
    statement: Terms (W13) and privacy (W14) are reading pages with a text column of about 70 characters and the contents as a side index from 1280 px; below it the contents stay above the text, collapsed as today, and the pages work from 320 px without the desktop notice.
    category: constraint
    applies_to: WebScreens (LegalPage, LegalDocument)
    trigger: render of /termos or /privacidade
    logic: IF width >= 1280 px THEN side index ELSE contents above, collapsed; text column max about 70ch; no sideways scroll at 320 px
    violation: the e2e spec legal-documents fails
    source: FR3.1, FR2.4
  - id: BR2.11
    statement: Native select, radio and checkbox that a spec or Jest test drives in the U2 screens stay native elements with the Tailwind look of native-controls (BR1.8).
    category: constraint
    applies_to: WebScreens (BotModeFilter radios, ModeStep, SelectionStep, PeriodSelector, TermsConsentBoxes, DataRequestForm)
    trigger: render
    logic: IF a control is driven by selectOption, check() or selectOptions THEN it stays native
    violation: the e2e specs or Jest tests that drive the control fail
    source: FR1.3
  - id: BR2.12
    statement: The U2 screens stop using the old class names of legacy.css and use Tailwind classes and src/components/ui; at the end of the Unit, the blocks of legacy.css that no file of src uses any more are removed, checked by code search, and listed in the Unit summary (decision Q2).
    category: policy
    applies_to: WebScreens, legacy.css
    trigger: end of the Unit code generation
    logic: IF a legacy.css selector has no use in src THEN its block is removed ELSE it stays until U3
    violation: review of the Unit summary
    source: FR1.1, Q2
  - id: BR2.13
    statement: Each U2 screen shows its loading, error and empty states as today, with Skeleton, Alert with the correlationId and the empty state with its main action.
    category: constraint
    applies_to: WebScreens
    trigger: loading, failure or empty answer
    logic: IF loading THEN Skeleton; IF error THEN Alert with correlationId and retry of today; IF empty THEN the current empty text and action
    violation: Jest tests of the screens fail
    source: FR3.4
  - id: BR2.14
    statement: The common quality of a migrated screen holds for every U2 screen; baseline specs pass unchanged; Jest keeps 80% lines with src/components/ui counted; adjusted Jest tests are listed in the Unit summary.
    category: validation
    applies_to: WebScreens
    trigger: verify.sh, ci
    logic: IF the Unit ends THEN verify.sh green with the baseline specs unchanged and Jest coverage >= 80%
    violation: CI red
    source: NFR1, NFR2, NFR10
  - id: BR2.15
    statement: No U2 screen uses a style prop or an inline style; the CSP of apps/web stays without unsafe-inline and no CSP violation is logged on the U2 screens.
    category: constraint
    applies_to: WebScreens
    trigger: lint and browser render
    logic: IF a computed value is needed THEN class or data-* attribute; never style
    violation: ESLint fails or the CSP spec fails
    source: NFR3
  - id: BR2.16
    statement: Every interactive element of the U2 screens shows the visible focus outline from the keyboard and every action is reachable by keyboard; a component never removes the global focus outline without drawing its own.
    category: constraint
    applies_to: WebScreens
    trigger: keyboard focus
    logic: IF an element receives keyboard focus THEN the outline or ring is visible
    violation: e2e keyboard specs fail
    source: NFR5, NFR6
  - id: BR2.17
    statement: At 360 px no U2 screen scrolls sideways; wide tables scroll inside TableScroll.
    category: constraint
    applies_to: WebScreens
    trigger: render at 360 px
    logic: IF the viewport is 360 px THEN document scrollWidth <= clientWidth
    violation: the 360 px checks of the e2e specs fail
    source: NFR6
  - id: BR2.18
    statement: With prefers-reduced-motion reduce no animation runs; otherwise transitions last at most 200 ms (BR1.22).
    category: constraint
    applies_to: WebScreens
    trigger: a menu, dialog or state change
    logic: IF reduced motion THEN no animation
    violation: CSP spec motion case or review
    source: NFR7
  - id: BR2.19
    statement: The checkpoint of the Unit brings Playwright screenshots of W4 to W14 at 1280 px and 360 px, the route JS size before and after with any rise above 20% explained, and the result of the manual check in Firefox and Safari.
    category: policy
    applies_to: Unit checkpoint
    trigger: end of the Unit
    logic: IF the checkpoint is asked THEN the code summary carries screenshots, JS sizes and the manual check (or marks them pending with the reason)
    violation: review at the checkpoint
    source: FR5.2, FR5.3, NFR8, NFR9
  - id: BR2.20
    statement: Lint, formatting and type check of apps/web stay green.
    category: validation
    applies_to: WebScreens
    trigger: ci frontend job
    logic: IF a file changes THEN eslint, prettier and tsc pass
    violation: CI red
    source: NFR10
  - id: BR2.21
    statement: The flaky case D-U1-1 (bots-list not shown at 360 px once in the e2e job) is investigated while migrating BotList, and its cause is fixed or recorded with evidence.
    category: policy
    applies_to: WebScreens (BotList)
    trigger: code generation of the Unit
    logic: IF the cause is found THEN fixed with a regression test ELSE the investigation and evidence are recorded in the Unit summary
    violation: review of the Unit summary
    source: NFR2
```

## Resumo

| ID | Regra | Origem |
|---|---|---|
| BR2.1 | Lista de bots em tabela, com os `data-testid` de hoje, sem a coluna de seleção (AC2.1.1 ajustado) | FR3.1–FR3.3 |
| BR2.2 | Criação em cartões, "Passo N de M" e foco no título do passo | FR3.1, FR3.3 |
| BR2.3 | Detalhe do bot numa página só, sem abas (Q1) | FR3.4, Q1 |
| BR2.4 | Barra de atalhos que leva o foco a cada parte do detalhe | FR3.4, Q1 |
| BR2.5 | Diálogos de hoje só com o visual novo | FR3.3 |
| BR2.6 | `UndoToast` próprio | FR3.3, NFR4 |
| BR2.7 | P&L em dois cartões por modo, nunca somados | FR3.2, FR3.6 |
| BR2.8 | Ganho e perda com sinal e texto, além da cor | FR3.2, NFR5 |
| BR2.9 | Conta, convite e novo aceite em cartões, rótulos visíveis | FR3.1, FR3.2 |
| BR2.10 | Termos e privacidade em leitura de 70 caracteres, índice lateral a partir de 1280 px | FR3.1, FR2.4 |
| BR2.11 | Controles dirigidos por testes continuam nativos | FR1.3 |
| BR2.12 | Sai do `legacy.css` só o que ficou sem uso (Q2) | FR1.1, Q2 |
| BR2.13 | Carregando, erro e vazio como hoje | FR3.4 |
| BR2.14 | Specs sem mudança, Jest com 80% | NFR1, NFR2, NFR10 |
| BR2.15 | Sem `style`, CSP sem `'unsafe-inline'` | NFR3 |
| BR2.16 | Foco visível e tudo pelo teclado | NFR5, NFR6 |
| BR2.17 | Sem rolagem lateral em 360 px | NFR6 |
| BR2.18 | Movimento reduzido | NFR7 |
| BR2.19 | Capturas, tamanho do JS e conferência à mão no ponto de controle | FR5.2, FR5.3, NFR8, NFR9 |
| BR2.20 | Lint, formatação e tipos verdes | NFR10 |
| BR2.21 | Investigar o teste instável D-U1-1 | NFR2 |
