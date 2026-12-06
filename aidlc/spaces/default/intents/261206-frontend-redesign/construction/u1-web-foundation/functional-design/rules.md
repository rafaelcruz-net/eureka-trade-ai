# Regras — U1 `u1-web-foundation`

Base: `functional-design-questions.md` (Q1 a Q3), `inception/user-stories/stories.md` (US1.1 a US1.5, US5.1, US5.2), `inception/requirements-analysis/requirements.md`, `inception/contract-design/contract-summary.md` (C1 a C5) e `inception/refined-mockups/design-system-mapping.md`.

```yaml
rules:
  - id: BR1.1
    statement: Every color, radius and font of apps/web comes from the single theme file (theme.css); tokens.ts and the old :root are removed.
    category: constraint
    applies_to: ThemeSystem
    trigger: build and any render
    logic: IF a style needs a color, radius or font THEN it reads a variable of theme.css (C1)
    violation: the contrast test or code review fails
    source: FR1.1, NFR5
  - id: BR1.2
    statement: Text pairs reach at least 4.5:1 and input border and focus ring at least 3:1 on background, card and popover.
    category: validation
    applies_to: ThemeSystem
    trigger: Jest run
    logic: IF any pair in theme.css falls below its minimum THEN the contrast test fails
    violation: CI red
    source: NFR5
  - id: BR1.3
    statement: The parity test compares apps/web theme.css with apps/admin theme.css and stays an explicit pending case until the admin file exists.
    category: validation
    applies_to: ThemeSystem
    trigger: Jest run
    logic: IF the admin file exists THEN it must equal the web file (line endings normalized) ELSE the case is it.todo "liga na U4"
    violation: CI red when both exist and differ
    source: FR1.1
  - id: BR1.4
    statement: Text uses Inter, numbers use tabular figures, wallet and token addresses use JetBrains Mono shortened in the middle; fonts are served by the app itself.
    category: constraint
    applies_to: WebUiKit, WebScreens
    trigger: render
    logic: IF a value is an address THEN mono font and middle shortening; IF numeric THEN tabular-nums
    violation: visual review at the checkpoint
    source: FR1.4
  - id: BR1.5
    statement: The logo is the text "MemeTrade Analytics" and the tab icon is an "M" on primary.
    category: constraint
    applies_to: WebShell
    trigger: render
    logic: IF a logged screen renders THEN the sidebar shows the text logo
    violation: visual review
    source: FR1.5
  - id: BR1.6
    statement: Tailwind v4 is processed by @tailwindcss/postcss; build tools stay in devDependencies with exact versions.
    category: constraint
    applies_to: WebUiKit
    trigger: install and build
    logic: IF a build-only package is added THEN devDependencies with an exact version
    violation: closed dependency test or review
    source: FR1.2, NFR4
  - id: BR1.7
    statement: src/components/ui holds only the shadcn/ui components the app uses, with cn(); none carries UI text or a style prop.
    category: constraint
    applies_to: WebUiKit
    trigger: code change
    logic: IF a component is unused THEN it is not copied; IF a style prop appears THEN ESLint fails
    violation: ESLint error
    source: FR1.3, NFR3
  - id: BR1.8
    statement: A native select, checkbox or radio stays native (with theme classes) wherever a spec or test drives it; Radix controls only elsewhere.
    category: constraint
    applies_to: WebUiKit, WebScreens
    trigger: migration of a screen
    logic: IF a test uses selectOption, check or the native element THEN keep the native control
    violation: a spec breaks
    source: FR1.6
  - id: BR1.9
    statement: The value tooltip of the scanner cell stays inside MarketValueCell and RiskCell with role tooltip; the Radix Tooltip is used only where no spec reads it.
    category: constraint
    applies_to: WebScreens
    trigger: render of the scanner
    logic: IF a spec reads the tooltip THEN keep the own tooltip in the cell
    violation: smoke.spec and keyboard.spec break
    source: FR1.7
  - id: BR1.10
    statement: The closed dependency list of real-lint.test.ts accepts today's entries plus the exact UI package names used (including get-nonce) and still refuses the Solana SDK and transaction libraries.
    category: validation
    applies_to: WebDependencyGuard
    trigger: Jest run
    logic: IF dependencies differ from the closed list THEN the test fails
    violation: CI red
    source: NFR4
  - id: BR1.11
    statement: From 1280 px the sidebar shows today's items in today's order with aria-current on the current item; "Carteira do bot" only with the REAL on.
    category: constraint
    applies_to: WebShell
    trigger: render of a logged screen
    logic: IF REAL available THEN insert the REAL item before Conta
    violation: shell tests and specs fail
    source: FR2.1
  - id: BR1.12
    statement: The top bar shows the Simulado badge in PAPER and the wallet badge without a menu, as today.
    category: constraint
    applies_to: WebShell
    trigger: render
    logic: IF PAPER context THEN Simulado badge; the wallet badge stays a non-interactive badge with data-testid app-wallet-badge
    violation: specs fail or a new function appears
    source: FR2.2, FR3.1
  - id: BR1.13
    statement: Below 1280 px the navigation opens in a Sheet with trapped focus that returns to the menu button on close.
    category: constraint
    applies_to: WebShell
    trigger: menu button
    logic: IF width below 1280 px THEN show the menu button and Sheet
    violation: Jest focus test fails
    source: FR2.3
  - id: BR1.14
    statement: The skip link stays the first focus and the desktop notice stays below 1280 px except on terms and privacy.
    category: constraint
    applies_to: WebShell
    trigger: render
    logic: IF path is legal THEN no notice
    violation: specs fail
    source: FR2.4
  - id: BR1.15
    statement: Login, dashboard and scanner keep their content, texts, routes, data-testid, roles and labels; only the visual changes.
    category: constraint
    applies_to: WebScreens
    trigger: migration of W1 to W3
    logic: IF markup changes THEN every testid, role, label and text the specs and tests read is kept
    violation: specs fail
    source: FR3.1, NFR1
  - id: BR1.16
    statement: The dashboard shows Simulado (US$) and Real (SOL) cards separately, never summed, with the fixed simulated notice; the Real card only with the REAL on.
    category: constraint
    applies_to: WebScreens
    trigger: render of the dashboard
    logic: IF REAL off THEN no Real card; never a total of both
    violation: zz-paper-real-unico and dashboard tests fail
    source: FR3.2, FR3.6
  - id: BR1.17
    statement: Missing market data shows the unknown badge with icon and text, never zero; source, time and coverage stay visible.
    category: constraint
    applies_to: WebScreens
    trigger: render of the scanner
    logic: IF a value is unknown THEN Badge unknown
    violation: scanner specs fail
    source: FR3.6
  - id: BR1.18
    statement: The loading, error and empty states of W1 to W3 are today's elements (texts, roles, data-testid and retry actions, listed per screen in functional-spec section 2) with the new visual only; no new state, text, action, timer or correlationId.
    category: constraint
    applies_to: WebScreens
    trigger: request states
    logic: IF loading THEN today's role=status element plus a decorative aria-hidden Skeleton; IF error THEN today's role=alert element wrapped in a destructive Alert; IF empty THEN today's text and action plus a decorative icon
    violation: component tests or specs fail
    source: FR3.4
  - id: BR1.19
    statement: The nonce reaches every Radix style element: NonceProvider registers it with setNonce (scroll lock of Dialog, AlertDialog and Sheet) and exposes useNonce(); any Radix component that takes a nonce prop (such as the Select viewport, when a later Unit adds it) receives useNonce(); a missing nonce is a no-op.
    category: policy
    applies_to: WebCspPolicy, WebUiKit
    trigger: first client render
    logic: IF nonce present THEN setNonce(nonce) once and provide it ELSE do nothing
    violation: the CSP spec fails on a securitypolicyviolation
    source: FR5.1, NFR3
  - id: BR1.20
    statement: A new read-only CSP spec opens every Radix component in use that injects style - in U1 a base dialog (feedback) and the Sheet menu at 390 px - and fails on any CSP violation; the Unit that adds the first Radix Select or Tooltip extends the same spec to open it; the owner adds the spec to verify.sh.
    category: validation
    applies_to: WebScreens
    trigger: end-to-end run
    logic: IF a securitypolicyviolation event or a CSP console error occurs THEN the spec fails
    violation: verify.sh red
    source: FR5.1
  - id: BR1.21
    statement: The base dialogs keep their public props, titles, roles and data-testid, use Radix inside, trap the focus and return it to the opener.
    category: constraint
    applies_to: WebUiKit
    trigger: any dialog
    logic: IF a dialog opens THEN focus enters it; on close it returns to returnFocusTo
    violation: existing dialog tests fail
    source: FR3.3, NFR5
  - id: BR1.22
    statement: Transitions last at most 200 ms and none run with prefers-reduced-motion reduce.
    category: constraint
    applies_to: ThemeSystem
    trigger: open or close of a menu, dialog or sheet
    logic: IF reduced motion THEN duration 0
    violation: CSP spec motion check fails
    source: NFR7
  - id: BR1.23
    statement: No page scrolls sideways at 360 px; wide tables scroll inside TableScroll.
    category: constraint
    applies_to: WebScreens
    trigger: render at 360 px
    logic: IF content wider than viewport THEN it scrolls inside its region
    violation: width spec fails
    source: NFR6
  - id: BR1.24
    statement: At the end of the Unit, screenshots of W1 to W3 and of error, empty and unknown states at 1280 and 360 px, the route JS sizes before and after, and the manual browser and phone check go to the founder's checkpoint; the real spec count is recorded as baseline.
    category: policy
    applies_to: WebScreens
    trigger: Unit checkpoint
    logic: IF the Unit ends THEN produce the evidence set
    violation: checkpoint not approvable
    source: FR5.2, FR5.3, NFR1, NFR9
```

## Resumo

| Grupo | Regras | O que garante |
|---|---|---|
| Tema | BR1.1 a BR1.3, BR1.22 | um tema só, contraste medido, paridade pendente explícita, movimento |
| Tipografia e marca | BR1.4, BR1.5 | fontes, números e logotipo |
| Componentes | BR1.6 a BR1.10, BR1.21 | Tailwind, shadcn, controles nativos, dica do scanner, dependências, diálogos |
| Moldura | BR1.11 a BR1.14 | navegação, topo, painel estreito, pular e aviso |
| Telas W1 a W3 | BR1.15 a BR1.18, BR1.23 | conteúdo igual, painel separado por modo, `unknown`, estados, 360 px |
| CSP | BR1.19, BR1.20 | nonce até o Radix e o spec de prova |
| Ponto de controle | BR1.24 | evidências da aprovação |
