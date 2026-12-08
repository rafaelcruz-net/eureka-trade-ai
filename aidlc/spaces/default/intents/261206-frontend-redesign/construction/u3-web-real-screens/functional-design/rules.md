# Regras — U3 `u3-web-real-screens`

Base: `functional-design-questions.md` (Q1 a Q3), `inception/user-stories/stories.md` (US3.1, US3.2, US5.1, US5.2), `inception/requirements-analysis/requirements.md`, `inception/refined-mockups/mockups.md` (W15 a W20), `inception/contract-design/contract-summary.md`, `inception/domain-design/components.md`, o `team.md` e o `project.md` (Mandated: saque sempre disponível; REAL e PAPER separados).

```yaml
rules:
  - id: BR3.1
    statement: The title of every REAL screen (overview, activation, deposit and withdrawal, mode, orders) carries the amber REAL badge with text and icon, and every SOL value comes from features/real/money.ts.
    category: constraint
    applies_to: WebScreens (REAL)
    trigger: render of W15, W16, W18, W19, W20
    logic: IF a REAL screen renders THEN RealBadge next to the h1; IF a SOL value renders THEN its text comes from money.ts
    violation: Jest tests of the REAL screens or real-lint fail
    source: FR3.5
  - id: BR3.2
    statement: The money dialogs (MoneyConfirmDialog, SigningDialog, ConditionalDialog) show value, destination and effect with the new look, keeping text, behaviour, steps and data-testid; no new step.
    category: constraint
    applies_to: WebScreens (REAL dialogs)
    trigger: a money action is asked
    logic: IF a money dialog opens THEN today's text and buttons, focus trapped and returned
    violation: Jest tests of the dialogs or the real-* e2e specs fail
    source: FR3.3
  - id: BR3.3
    statement: REAL off, kill switch on, withdrawal pending and ambiguous order show today's message as an Alert with the new look, never color only.
    category: constraint
    applies_to: WebScreens (REAL states)
    trigger: the matching state comes from the API
    logic: IF a REAL state is active THEN its message of messages.ts in an Alert with icon and text
    violation: Jest tests of PauseBanner, SigningBanner, OrderStateBadge and the screens fail
    source: FR3.5
  - id: BR3.4
    statement: With the kill switch on, the withdrawal on the wallet screens stays visible and available.
    category: policy
    applies_to: WebScreens (DepositWithdrawScreen, OverviewScreen)
    trigger: kill switch on
    logic: IF kill switch on THEN the withdrawal form and its button stay rendered and enabled as today
    violation: the DepositWithdrawScreen Jest test and real-ops e2e spec fail
    source: FR3.5, project.md Mandated
  - id: BR3.5
    statement: /real/carteira keeps its redirect to /real; it has no screen of its own.
    category: constraint
    applies_to: WebScreens (W17)
    trigger: request of /real/carteira
    logic: IF /real/carteira is opened THEN redirect to /real as today
    violation: routes test fails
    source: FR3.1
  - id: BR3.6
    statement: The orders screen keeps its own tabs (tablist, tab, tabpanel, aria-selected, texts and data-testid) with the new look; @radix-ui/react-tabs does not enter (decision Q1).
    category: constraint
    applies_to: WebScreens (OrdersScreen)
    trigger: render of /real/ordens
    logic: IF the tabs render THEN today's roles and attributes with theme classes
    violation: real-v2-exits e2e spec or OrdersScreen Jest test fail
    source: FR3.1, Q1
  - id: BR3.7
    statement: REAL tables (orders, deposits and withdrawals history, conditionals) sit inside TableScroll and keep the structure the specs read.
    category: constraint
    applies_to: WebScreens (REAL)
    trigger: render of a REAL table
    logic: IF a table renders THEN TableScroll around it, today's tbody, tr and td; the orders screen keeps real-orders-table (hidden below 768 px, inside TableScroll) and real-orders-cards (shown only below 768 px) switching at today's 767 px break with Tailwind classes
    violation: real-* e2e specs fail
    source: FR3.1, NFR6
  - id: BR3.8
    statement: Native controls that specs or Jest tests drive on the REAL screens (mode radios, amounts, selects) stay native with the native-controls classes.
    category: constraint
    applies_to: WebScreens (REAL)
    trigger: render
    logic: IF a control is driven by selectOption, check() or selectOptions THEN it stays native
    violation: real-* e2e specs fail
    source: FR1.3
  - id: BR3.9
    statement: The legacy.css of apps/web is deleted; each old class use in src becomes Tailwind classes or a component of src/components/ui; element rules still needed stay in the @layer base of globals.css with @apply of theme classes only (decision Q2).
    category: policy
    applies_to: apps/web styles
    trigger: end of the Unit
    logic: IF the Unit ends THEN no legacy.css, globals.css only with the Tailwind import, the theme and the base layer
    violation: the new legacy guard Jest test fails
    source: FR4.1, Q2
  - id: BR3.10
    statement: A Jest test fails if src/app/legacy.css exists again, if globals.css declares a legacy layer, or if an old class name appears as a whole class token in src; it scans string literals in className, in cn() arguments and in the screen-classes helpers, splits them on whitespace and compares whole tokens against the list (notice, notice-warning, notice-error, muted, field-error, visually-hidden, value-unknown, tag, pnl-modes, secondary, dialog-actions, table-scroll and every token starting with real- that names an old class); data-testid and id values are not scanned, and theme classes such as bg-muted or border-l-real never match because only whole tokens count.
    category: validation
    applies_to: apps/web styles
    trigger: Jest run
    logic: IF the file exists or an old class appears THEN the test fails
    violation: CI red
    source: FR4.1, Q2
  - id: BR3.11
    statement: A new read-only spec e2e/u3-real-csp opens W15 to W20 (and /, /scanner, /bots and /conta) with the smoke account already released for REAL and checks that only one of real-orders-table and real-orders-cards is visible at 1280 px and at 360 px, fails on any CSP violation or CSP console error, opens the money confirmation dialog without confirming and checks the nonce of its scroll lock style, and checks 360 px; the owner adds it to verify.sh (decision Q3).
    category: validation
    applies_to: WebScreens (REAL)
    trigger: verify.sh
    logic: IF a violation happens or a REAL screen scrolls sideways at 360 px THEN the spec fails
    violation: CI red
    source: NFR3, NFR6, Q3
  - id: BR3.12
    statement: No REAL screen uses a style prop or inline style; the apps/web CSP stays without unsafe-inline; every interactive element shows the visible focus; no outline-none without a visible ring.
    category: constraint
    applies_to: WebScreens (REAL)
    trigger: lint and render
    logic: IF a computed value is needed THEN class or data-* attribute; never style
    violation: ESLint, the CSP spec or the keyboard specs fail
    source: NFR3, NFR5
  - id: BR3.13
    statement: The baseline e2e specs pass unchanged; the Jest of apps/web keeps 80% lines with src/components/ui counted and no new exclusion; adjusted Jest tests are listed in the Unit summary; lint, formatting, type check and check:api stay green.
    category: validation
    applies_to: apps/web
    trigger: verify.sh and ci
    logic: IF the Unit ends THEN specs unchanged and green, Jest coverage >= 80%, lint green
    violation: CI red
    source: NFR1, NFR2, NFR10
  - id: BR3.14
    statement: With prefers-reduced-motion no animation runs; otherwise transitions last at most 200 ms (the duration test of U2 keeps guarding the classes).
    category: constraint
    applies_to: WebScreens (REAL)
    trigger: a dialog or state change
    logic: IF reduced motion THEN no animation
    violation: duration test or CSP spec motion case fail
    source: NFR7
  - id: BR3.15
    statement: The checkpoint of the Unit brings screenshots of W15 to W20 and of /, /scanner, /bots and /conta (touched by the base layer change) at 1280 px and 360 px, the route JS size before and after with any rise above 20% explained, and the manual check in Firefox and Safari.
    category: policy
    applies_to: Unit checkpoint
    trigger: end of the Unit
    logic: IF the checkpoint is asked THEN the code summary carries them or marks them pending with the reason
    violation: review at the checkpoint
    source: FR5.2, FR5.3, NFR8, NFR9
```

## Resumo

| ID | Regra | Origem |
|---|---|---|
| BR3.1 | Selo REAL no título e valores só por `money.ts` | FR3.5 |
| BR3.2 | Diálogos de dinheiro só com o visual novo | FR3.3 |
| BR3.3 | Estados do REAL com a mensagem de hoje em `Alert` | FR3.5 |
| BR3.4 | Saque visível e disponível com o kill switch ligado | FR3.5, Mandated |
| BR3.5 | `/real/carteira` continua redirecionando | FR3.1 |
| BR3.6 | Abas próprias da tela de ordens (Q1) | FR3.1, Q1 |
| BR3.7 | Tabelas do REAL no `TableScroll` | FR3.1, NFR6 |
| BR3.8 | Controles dirigidos por testes continuam nativos | FR1.3 |
| BR3.9 | `legacy.css` apagado; camada base com `@apply` (Q2) | FR4.1, Q2 |
| BR3.10 | Teste que impede a volta do CSS antigo | FR4.1, Q2 |
| BR3.11 | Spec novo `e2e/u3-real-csp` (Q3) | NFR3, NFR6, Q3 |
| BR3.12 | Sem `style`, CSP intacta, foco visível | NFR3, NFR5 |
| BR3.13 | Specs sem mudança, Jest com 80%, lint verde | NFR1, NFR2, NFR10 |
| BR3.14 | Movimento reduzido | NFR7 |
| BR3.15 | Capturas, tamanho do JS e conferência à mão | FR5.2, FR5.3, NFR8, NFR9 |
