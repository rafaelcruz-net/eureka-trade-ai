# Regras — U4 `u4-admin`

Base: `functional-design-questions.md` (Q1 e Q2), `inception/user-stories/stories.md` (US4.1 a US4.4, US5.1, US5.2), `inception/requirements-analysis/requirements.md`, `inception/refined-mockups/mockups.md` (A1 a A17), `inception/contract-design/contract-summary.md` (C1 a C4), `inception/domain-design/components.md` e o `team.md`.

```yaml
rules:
  - id: BR4.1
    statement: apps/admin takes its theme from src/app/theme.css, byte-identical to the apps/web file (line endings normalized); the admin tokens.ts and the old :root are removed, and the contrast tests read theme.css.
    category: constraint
    applies_to: ThemeSystem (admin copy)
    trigger: build and Jest run
    logic: IF both theme files exist THEN the parity test compares them in both apps (the web it.todo turns into a real case)
    violation: the parity or contrast test fails
    source: FR1.1, NFR5
  - id: BR4.2
    statement: apps/admin runs Tailwind v4 through @tailwindcss/postcss in its own postcss.config.mjs, with exact versions in devDependencies and the same postcss override.
    category: constraint
    applies_to: AdminUiKit
    trigger: install and build
    logic: IF a build-only package is added THEN devDependencies with an exact version
    violation: closed dependency test or review
    source: FR1.2, NFR4
  - id: BR4.3
    statement: src/components/ui of the admin holds only the shadcn/ui components the admin uses, with the same code as the web copy, cn() and no UI text or style prop.
    category: constraint
    applies_to: AdminUiKit
    trigger: code change
    logic: IF a component is copied THEN its file equals the web file; IF unused THEN not copied
    violation: review or ESLint
    source: FR1.2, FR1.3
  - id: BR4.4
    statement: The admin closed dependency list (real-lint.test.ts) accepts exactly the UI packages the admin uses by name; the Solana SDK and transaction libraries stay refused.
    category: validation
    applies_to: AdminDependencyGuard
    trigger: Jest run
    logic: IF dependencies differ from the closed list THEN the test fails
    violation: CI red
    source: NFR4
  - id: BR4.5
    statement: The admin ESLint forbids the style prop on elements and components and dangerouslySetInnerHTML, with proof samples.
    category: constraint
    applies_to: AdminUiKit
    trigger: lint
    logic: IF style or dangerouslySetInnerHTML appears in src THEN ESLint error
    violation: CI red
    source: NFR3
  - id: BR4.6
    statement: The admin CSP does not change (it already accepts inline style); the NonceProvider is not needed in the admin.
    category: policy
    applies_to: admin middleware
    trigger: request
    logic: IF the middleware builds the CSP THEN the policy is today's
    violation: the admin buildCsp test fails
    source: NFR3
  - id: BR4.7
    statement: The admin shell shows, from 1280 px, a sidebar with today's admin items in today's order with aria-current on the current one, and a top bar with "Administração" and the administrator wallet; below 1280 px the navigation opens in a Sheet with focus trapped and returned to the menu button; the admin never shows the desktop notice.
    category: constraint
    applies_to: AdminShell
    trigger: render of any logged admin screen
    logic: IF width >= 1280 THEN sidebar ELSE menu button with Sheet; data-testid admin-navigation and admin-nav-* are kept; admin-app-name keeps the text "MemeTrade Admin", admin-sign-out ("Sair") and admin-no-personal-data stay in the top bar, SiteFooter stays at the end and admin-skip-to-content stays the first focus with Tailwind classes
    violation: Jest test of the admin layout or the admin e2e specs fail
    source: FR2.1, FR2.2, FR2.3, FR2.5
  - id: BR4.8
    statement: The admin entry, restricted access and loading states of AdminShell keep text and data-testid, with the new look.
    category: constraint
    applies_to: AdminShell
    trigger: session loading, anonymous or restricted
    logic: IF the session is not ready THEN today's element with the classes of the theme
    violation: Jest tests of the auth screens fail
    source: FR3.1
  - id: BR4.9
    statement: The admin Dialog (components/Dialog.tsx) and the AdminActionDialog run on the Radix Dialog and AlertDialog with today's props, titles, roles, texts, data-testid, first focus and focus return; no new confirmation step (decision Q1).
    category: constraint
    applies_to: AdminUiKit, AdminScreens
    trigger: a dialog opens
    logic: IF a dialog opens THEN focus is trapped and returns to the opener on close; Esc closes without effect where it does today; a click outside never closes either dialog; the title stays the accessible name (aria-labelledby), checked by Jest
    violation: Jest tests of the dialogs or the admin e2e specs fail
    source: FR3.3
  - id: BR4.10
    statement: The admin lists (invites, feedback, data requests, divergences, tokens, REAL users) are dense Tables inside TableScroll with a sticky header and today's loading, error and empty states.
    category: constraint
    applies_to: AdminScreens
    trigger: render of a list
    logic: IF the list has rows THEN Table with thead sticky; IF loading, error or empty THEN today's element with the theme look
    violation: Jest tests of the lists fail
    source: FR3.1, FR3.2, FR3.4
  - id: BR4.11
    statement: The default filter screen shows the floors of the new version as help text linked to each field by aria-describedby, and the version history beside the form from 1280 px (below it, after the form).
    category: constraint
    applies_to: AdminScreens (DefaultFilterPage)
    trigger: render of /filtro-padrao
    logic: IF a floor field renders THEN its help text id is in aria-describedby
    violation: Jest test of DefaultFilterPage fails
    source: FR3.1, FR3.2
  - id: BR4.12
    statement: The kill switch screens (general and REAL) show the current state in text, and today's confirmation gets the new look without a new step.
    category: constraint
    applies_to: AdminScreens (KillSwitchPage, RealKillSwitchScreen, KillSwitchBanner)
    trigger: render and confirm
    logic: IF the kill switch renders THEN its state is a text, never color only
    violation: Jest tests of the kill switch fail
    source: FR1.8, FR3.3, FR3.5
  - id: BR4.13
    statement: The element of SystemStatusPage that carries data-state="known|unknown" stays a plain element, never a Radix component, and a Jest test checks the attribute.
    category: constraint
    applies_to: AdminScreens (SystemStatusPage)
    trigger: render of /
    logic: IF the item renders THEN data-state is known or unknown as today
    violation: the SystemStatusPage Jest test fails
    source: FR3.5
  - id: BR4.14
    statement: Native select, radio and checkbox that a spec or Jest test drives in the admin (issue-invite-tenant, admin-real-network and others) stay native elements with the native-controls classes.
    category: constraint
    applies_to: AdminScreens
    trigger: render
    logic: IF selectOption, check() or selectOptions drives a control THEN it stays native
    violation: the admin e2e specs or Jest tests fail
    source: FR1.3
  - id: BR4.15
    statement: Terms and privacy of the admin (A16, A17) stay outside AdminShell, as reading pages with the theme look.
    category: constraint
    applies_to: AdminScreens (LegalPage)
    trigger: render of /termos or /privacidade in the admin
    logic: IF a legal page renders THEN no admin navigation, text column of about 70 characters
    violation: Jest tests of the admin legal pages fail
    source: FR3.1
  - id: BR4.16
    statement: At the end of the Unit, apps/admin has no hand-written CSS beyond the Tailwind entry and theme.css; globals.css keeps only the imports and the base layer.
    category: policy
    applies_to: apps/admin styles
    trigger: end of the Unit code generation
    logic: IF a rule of the old globals.css is still needed THEN it becomes Tailwind classes in the component
    violation: review of globals.css
    source: FR4.2
  - id: BR4.17
    statement: A new read-only spec e2e/u4-admin-width signs in with the smoke administrator wallet and checks at 360 px that A1 to A17 do not scroll sideways (detail screens through the first list item when one exists) and that the menu Sheet returns the focus to its button; the owner adds it to verify.sh (decision Q2).
    category: validation
    applies_to: AdminScreens
    trigger: verify.sh
    logic: IF any admin screen scrolls sideways at 360 px THEN the spec fails; IF a detail screen has no list item to open THEN the case fails with "sem item para medir" instead of skipping
    violation: CI red
    source: FR2.5, NFR6, Q2
  - id: BR4.18
    statement: The common quality of a migrated screen holds for every admin screen; the e2e specs that drive the admin pass unchanged; Jest keeps 80% lines with src/components/ui counted; adjusted Jest tests are listed in the Unit summary; lint, formatting and type check stay green.
    category: validation
    applies_to: AdminScreens
    trigger: verify.sh and ci
    logic: IF the Unit ends THEN verify.sh green with the specs unchanged and Jest coverage >= 80% in apps/admin
    violation: CI red
    source: NFR1, NFR2, NFR10
  - id: BR4.19
    statement: Every interactive element of the admin shows the visible focus from the keyboard; no outline-none on a focusable element without a visible ring; with prefers-reduced-motion no animation runs, otherwise transitions last at most 200 ms.
    category: constraint
    applies_to: AdminScreens, AdminUiKit
    trigger: keyboard focus, motion
    logic: IF an element receives keyboard focus THEN outline or ring visible
    violation: Jest tests or review
    source: NFR5, NFR6, NFR7
  - id: BR4.20
    statement: The checkpoint of the Unit brings Playwright screenshots of A1 to A17 at 1280 px and 360 px, the route JS size before and after with any rise above 20% explained, and the manual check in Firefox and Safari.
    category: policy
    applies_to: Unit checkpoint
    trigger: end of the Unit
    logic: IF the checkpoint is asked THEN the code summary carries them or marks them pending with the reason
    violation: review at the checkpoint
    source: FR5.2, FR5.3, NFR8, NFR9
  - id: BR4.21
    statement: The admin RootLayout loads Inter and JetBrains Mono through next/font/google with the same variables as the web, so the copied theme.css resolves its fonts; the fonts are downloaded once in the admin image build and served by the app itself.
    category: constraint
    applies_to: ThemeSystem (admin copy)
    trigger: build and render
    logic: IF theme.css reads --font-inter and --font-jetbrains-mono THEN the admin layout sets them on html
    violation: review and the admin layout Jest test
    source: FR1.4, NFR9
  - id: BR4.22
    statement: The Jest of apps/admin keeps 80% line coverage with src/components/ui counted and no new exclusion; every adjusted Jest test checks the same behaviour and is listed in the Unit summary.
    category: validation
    applies_to: apps/admin tests
    trigger: ci admin job
    logic: IF coverage of lines < 80% THEN the job fails
    violation: CI red
    source: NFR2
  - id: BR4.23
    statement: Lint, formatting, type check and check:api of apps/admin stay green.
    category: validation
    applies_to: apps/admin
    trigger: ci admin job
    logic: IF a file changes THEN eslint, prettier, tsc and check:api pass
    violation: CI red
    source: NFR10
```

## Resumo

| ID | Regra | Origem |
|---|---|---|
| BR4.1 | Tema copiado, igual ao do web, com paridade e contraste | FR1.1, NFR5 |
| BR4.2 | Tailwind v4 no admin | FR1.2, NFR4 |
| BR4.3 | Componentes copiados, iguais aos do web | FR1.2, FR1.3 |
| BR4.4 | Lista fechada de dependências do admin | NFR4 |
| BR4.5 | ESLint sem `style` e sem HTML cru | NFR3 |
| BR4.6 | CSP do admin sem mudança | NFR3 |
| BR4.7 | Moldura do admin: barra lateral e menu em painel, sem aviso de computador | FR2.1–FR2.5 |
| BR4.8 | Entrada, acesso restrito e carregando com o visual novo | FR3.1 |
| BR4.9 | Diálogos do admin com o Radix por dentro (Q1) | FR3.3 |
| BR4.10 | Listas densas com cabeçalho fixo | FR3.1, FR3.2, FR3.4 |
| BR4.11 | Filtro padrão com pisos em `aria-describedby` e histórico ao lado | FR3.1, FR3.2 |
| BR4.12 | Kill switch com estado em texto | FR1.8, FR3.3, FR3.5 |
| BR4.13 | `data-state` do estado do sistema fora do Radix | FR3.5 |
| BR4.14 | Controles dirigidos por testes continuam nativos | FR1.3 |
| BR4.15 | Termos e privacidade fora da moldura | FR3.1 |
| BR4.16 | Sem CSS escrito à mão no fim | FR4.2 |
| BR4.17 | Spec novo de largura do admin (Q2) | FR2.5, NFR6, Q2 |
| BR4.18 | Specs sem mudança, Jest com 80%, lint verde | NFR1, NFR2, NFR10 |
| BR4.19 | Foco visível e movimento reduzido | NFR5–NFR7 |
| BR4.20 | Capturas, tamanho do JS e conferência à mão | FR5.2, FR5.3, NFR8, NFR9 |
| BR4.21 | Fontes por `next/font` no admin | FR1.4, NFR9 |
| BR4.22 | Jest do admin com 80% de linhas | NFR2 |
| BR4.23 | Lint, formatação, tipos e `check:api` do admin verdes | NFR10 |
