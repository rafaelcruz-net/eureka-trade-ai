# Resumo do código da U4 (u4-real)

Intent `261216-web-canvas-fidelity`, parte B4: as cinco telas do REAL (visão geral, ativação, depósito e saque, modo,
ordens com condicionais) refeitas a partir das pranchetas `WebReal`, `WebRealAtivacao`, `WebRealSaque`, `WebRealModo`
e `WebRealOrdens`. Só o `apps/web` mudou. A API, o TxSigner, o banco, o contrato, o `apps/admin`, o kit compartilhado
(`button`, `card`, `dialog`, `alert-dialog`, `input`, `label`), os specs de `apps/web/e2e`, o `verify.sh` e os
workflows ficaram iguais.

Este resumo cobre os Steps 1 a 13 do plano. Os Steps 14 (commit e push) e 15 (run completo do `captures` e comparação
final por tela) ficam com o condutor, depois da revisão do código.

## Arquivos

Criado:
- `apps/web/src/features/real/real-canvas.test.tsx`: os testes novos do Step 11 (51 casos).

Modificados (código):
- `apps/web/src/features/real/components/real-classes.ts`: as classes do canvas no REAL (Step 4);
- `apps/web/src/features/real/components/ModalDialog.tsx`: as classes do diálogo do canvas nos dois ramos (Step 5);
- `apps/web/src/features/real/components/MoneyConfirmDialog.tsx`, `ConditionalDialog.tsx`, `SigningDialog.tsx`: os
  botões do canvas no rodapé do diálogo (Step 5);
- `apps/web/src/features/real/components/RealErrorNotice.tsx`: "Tentar de novo" secundário (BR4.13);
- `apps/web/src/features/real/components/SolAmountInput.tsx`: o rótulo e o campo do canvas (Steps 6 a 8);
- `apps/web/src/features/real/components/PauseBanner.tsx`, `ReleaseStatus.tsx`: o `CanvasNotice` de atenção (Step 6);
- `apps/web/src/features/real/components/RealPnlCard.tsx` e `screens/OverviewScreen.tsx` (Step 6);
- `apps/web/src/features/real/screens/DepositWithdrawScreen.tsx` (Step 7);
- `apps/web/src/features/real/screens/ActivationScreen.tsx` (Step 8);
- `apps/web/src/features/real/screens/ModeScreen.tsx`, `components/ModeSelector.tsx` (Step 9);
- `apps/web/src/features/real/screens/OrdersScreen.tsx`, `components/ConditionalsTab.tsx`,
  `components/FiscalExportPanel.tsx` e `messages.ts` (ordem das colunas) (Step 10).

Modificados (testes):
- `apps/web/src/features/real/screens/DepositWithdrawScreen.test.tsx`: os quatro guardas do saque (Step 3);
- `apps/web/src/features/real/real-look.test.tsx`: as classes que mudaram com o canvas (Step 11);
- `apps/web/src/features/real/screens/OrdersScreen.test.tsx`: a ordem nova das colunas (Step 11).

Nenhum arquivo foi apagado. Nenhum arquivo entrou no kit (`components/ui`), então a lista fechada do `parity.test.ts`
do admin não mudou (NFR6.2).

## Decisões principais

- **Cartões.** O cartão grande (Saldo, Termos, Consentimento, Depositar, Sacar, formulário do modo, exportação) é
  `canvasCardVariants()` com `md:p-7` (28 px). O compacto (Modo, Teto, P&L REAL, Pronto) é o `CanvasCard` como
  `<section>`, com 24 px e `data-slot="card"`, o atributo que os testes de hoje leem.
- **Botões.** Todos os botões e links-pílula do REAL usam `canvasButtonVariants`. A variante `money` não é usada em
  nenhum lugar do REAL. "Sacar" é `primary` com `px-[1.375rem]` (D4-14).
- **Diálogos.** As classes de `canvas-dialog.tsx` entram por `className` no `ModalDialog`, nos dois ramos
  (`AlertDialogContent`/`AlertDialogTitle` e `DialogContent`/`DialogTitle`). O papel (`alertdialog` ou `dialog`), o
  foco inicial e o `<style>` com o nonce não mudam. O `tailwind-merge` de hoje troca `shadow-lg` por
  `shadow-(--shadow-dialog)`, `grid` por `flex`, `p-6` por `p-7`, `bg-popover` por `bg-card` e `text-lg` por
  `text-[1.25rem]`; os testes de presença e de ausência confirmam (NFR5.5).
- **Campo do canvas.** O `SolAmountInput` usa `canvasLabelClasses` e `canvasInputClasses` no lugar do `Label` e do
  `Input` do kit compartilhado. Ele ganhou duas propriedades: `className` (o invólucro) e `describedBy` (uma nota da
  tela que também descreve o campo). Os `id`, os `data-testid`, a dica, o erro e o `role="alert"` ficam.
- **Nota do teto.** As duas frases ficam sempre à vista abaixo do formulário, cada uma num `<span>` próprio, no
  `<p id="real-cap-note">`, ligado ao campo por `aria-describedby`. A dica que mudava com o valor saiu.
- **Avisos.** Pausa, liberação não vigente, kill switch e termos pendentes usam o `CanvasNotice` `warning`, com
  `role="status"`, os testids de hoje e o ícone com `aria-hidden`. O "⛔" virou o ícone `OctagonX`.
- **Cartões de opção do modo.** `realOptionCardClasses` compõe `optionCardClasses` sobre a grade de duas colunas de
  hoje. O componente `OptionCard` não é usado, para o nome acessível do rádio continuar só com o nome (NFR3.4). O rádio
  tem 18 px (`realOptionRadioClasses`).
- **Abas.** O trilho é `segmentedGroupClasses`. A aba tem classes próprias (`realSegmentTabClasses`): 40 px,
  `px-[1.125rem]`, texto inativo `text-text-secondary` e a selecionada `aria-selected:bg-segment-active`, sem borda nem
  sombra. Os papéis `tab` e `tabpanel`, as setas e os testids ficam.
- **Tabelas.** As ordens e as condicionais usam a mesma `realTableClasses` (cabeçalho em caixa alta 12 px 600
  `muted`, 0,04em, células com 12 px) e o mesmo cartão de 8×12 px. O estado das condicionais está no `Badge`, pelo mapa
  `CONDITIONAL_STATE_VARIANTS` (BR4.11).
- **Sem token novo no `@theme`.** Nenhum tamanho novo entrou no tema, então o `twMerge` de `lib/utils.ts` dos dois
  apps não mudou.

## Step 1: referência de casos

- SHA de partida da U4: `773d177c0279cc72c66c468207c3bcc051e39bb6`.
- Comando: `playwright test --list --project=chromium` sobre as 31 pastas do `verify.sh`, rodado em `apps/web`.
- Resultado: **112 casos em 33 arquivos**.

Listagem (`arquivo > describe > título`, uma linha por caso, em ordem alfabética):

```text
anonymization/smoke.spec.ts > u5-anonymization: a Deletion request anonymizes the throw-away account
canvas-fidelity-slice/slice.spec.ts > the base of the canvas on a screen with the frame > in the dark theme a link drawn as a button is not underlined, with no CSP violation
canvas-fidelity-slice/slice.spec.ts > the base of the canvas on a screen with the frame > in the light theme a link drawn as a button is not underlined, with no CSP violation
canvas-fidelity-slice/slice.spec.ts > the common base of the canvas, in both themes, with one sign-in and no CSP violation
canvas-fidelity-slice/slice.spec.ts > the entry of the canvas in the dark theme: underlined text links of the theme and no CSP violation
canvas-fidelity-slice/slice.spec.ts > the entry of the canvas in the light theme: underlined text links of the theme and no CSP violation
csp-radix/csp.spec.ts > the strict CSP with the Radix components of U1 > a dialog moves in at most 200 ms, and not at all with reduced motion (BR1.22)
csp-radix/csp.spec.ts > the strict CSP with the Radix components of U1 > at 360 px W1 to W3 do not scroll sideways (BR1.23, NFR6.1)
csp-radix/csp.spec.ts > the strict CSP with the Radix components of U1 > at 390 px the menu opens the Sheet, whose scroll lock also carries the nonce
csp-radix/csp.spec.ts > the strict CSP with the Radix components of U1 > the HTML of W1 to W3 delivered by the server has no style attribute
csp-radix/csp.spec.ts > the strict CSP with the Radix components of U1 > the feedback dialog (base Dialog) locks the scroll with a <style> that carries the nonce
data-requests/smoke.spec.ts > u4-data-requests: a request from the Account is answered by the administrator
legal-documents/smoke.spec.ts > "Fazer um pedido" leads to the entry without a session and the footer links both pages
legal-documents/smoke.spec.ts > "Pular para o conteúdo" is the first focus and the contents move the focus by keyboard
legal-documents/smoke.spec.ts > /privacidade opens without a session with version, summary, PAPER notice and "a definir"
legal-documents/smoke.spec.ts > a script in the text appears literally and an old or unknown version is announced
legal-documents/smoke.spec.ts > at 320 px the pages have no sideways scroll, the contents collapse and the table stacks
legal-documents/smoke.spec.ts > passing the limit through the published port answers 429 with Retry-After (the gateway is not exempt)
reacceptance/smoke.spec.ts > u3-reacceptance: versão nova → trava → novo aceite pelo teclado → a rota volta a passar
real-bot-wallet/bot-wallet.spec.ts > REAL bot wallet on the local validator > a deposit of 1 SOL from the main wallet appears in the balance
real-bot-wallet/bot-wallet.spec.ts > REAL bot wallet on the local validator > a withdrawal to another address is refused
real-bot-wallet/bot-wallet.spec.ts > REAL bot wallet on the local validator > activates the bot wallet through /real/ativacao with the keyboard and the consent of the main wallet
real-bot-wallet/bot-wallet.spec.ts > REAL bot wallet on the local validator > withdrawing everything goes back to the main wallet
real-ops/divergence.spec.ts > REAL operations: divergence, compensation and kill switch > a token minted straight into the bot wallet opens a divergence and pauses it
real-ops/divergence.spec.ts > REAL operations: divergence, compensation and kill switch > a wrong compensation is refused and the exact one resolves the divergence and lifts the pause
real-ops/divergence.spec.ts > REAL operations: divergence, compensation and kill switch > the administrator sees the bot wallet of the smoke account, with the main wallet abbreviated
real-ops/divergence.spec.ts > REAL operations: divergence, compensation and kill switch > the kill switch REAL pauses the wallet at once and switching it off lifts that pause
real-swap/swap.spec.ts > REAL swap on the local validator > a deposit lets the bot buy the recorded mint and the order is CONFIRMED with its position
real-swap/swap.spec.ts > REAL swap on the local validator > raises the bot wallet to AUTO_FULL with the consent signed by the main wallet
real-ui/real-ui.spec.ts > REAL screens on the local validator > 1. overview: balance, P&L REAL apart, the time of the balance; the cap goes down straight and up with the consent
real-ui/real-ui.spec.ts > REAL screens on the local validator > 2. mode: back to SIGNED with the confirmation only, then up to AUTO_FULL with the consent, by keyboard
real-ui/real-ui.spec.ts > REAL screens on the local validator > 3. orders: the confirmed order of real-swap with "Confirmada"; on the local network no link, the signature abbreviated
real-ui/real-ui.spec.ts > REAL screens on the local validator > 4. deposit and withdrawal: the destination abbreviated without any field, and the confirmation names value and destination
real-ui/real-ui.spec.ts > REAL screens on the local validator > 5. administrator: the smoke account released, "Liberar" refused, the kill switch REAL on and off, divergences and restore
real-ui/real-ui.spec.ts > REAL screens on the local validator > 6. at 320 px the REAL screens have no horizontal scroll and the focus is visible
real-v1-exports/real-exports.spec.ts > REAL fiscal export on the local validator > 1. the CSV of the current year: BOM, header, the buy of real-swap and the sum of BR7.6
real-v1-exports/real-exports.spec.ts > REAL fiscal export on the local validator > 2. a period longer than 1 year is refused with 422
real-v1-exports/real-exports.spec.ts > REAL fiscal export on the local validator > 3. the screen of the orders downloads the CSV with the name of the period
real-v2-exits/real-exits.spec.ts > REAL conditional exits on the local validator (always the last spec) > 1. the mode goes to "Automática nas saídas", offered because the exits are on
real-v2-exits/real-exits.spec.ts > REAL conditional exits on the local validator (always the last spec) > 2. an OCO by the screen, signed by the test main wallet, OPEN in the tab "Condicionais"; then cancelled by DELETE
real-v2-exits/real-exits.spec.ts > REAL conditional exits on the local validator (always the last spec) > 3. the kill switch REAL cancels an open conditional (BR6.1), inside try/finally
real-v2-exits/real-exits.spec.ts > REAL conditional exits on the local validator (always the last spec) > 4. back to AUTO_FULL cancels the open conditional (BR6.2), then selling everything returns the balance
theme-first-paint/theme-first-paint.spec.ts > the dark theme chosen with the button is applied on the first paint after a reload, under the CSP
u1-walking-skeleton/keyboard.spec.ts > S1 and S3 work with the keyboard only
u1-walking-skeleton/screen-time.spec.ts > S3 shows the list with values within 2 seconds
u1-walking-skeleton/smoke.spec.ts > F7: login, scanner list with source, time and unknown, and nonce replay refused
u2-audit-trail/smoke.spec.ts > U2: a guest token on the trail route is refused with 403 and audited; the trail is healthy
u3-identity-access/smoke.spec.ts > U3: convite → conta criada → tela Conta → Sair
u3-real-csp/real-csp.spec.ts > the REAL screens of U3 under the strict CSP, at 1280 px and 360 px > W15 /real, W18 /real/deposito-saque and W19 /real/modo do not scroll sideways at 360 px
u3-real-csp/real-csp.spec.ts > the REAL screens of U3 under the strict CSP, at 1280 px and 360 px > W16 /real/ativacao and W17 /real/carteira go to /real with an active wallet
u3-real-csp/real-csp.spec.ts > the REAL screens of U3 under the strict CSP, at 1280 px and 360 px > W20 /real/ordens shows only the cards at 360 px and only the table at 1280 px
u3-real-csp/real-csp.spec.ts > the REAL screens of U3 under the strict CSP, at 1280 px and 360 px > precondition: the bot wallet is active and the REAL is released (left by the e2e/real-* specs)
u3-real-csp/real-csp.spec.ts > the REAL screens of U3 under the strict CSP, at 1280 px and 360 px > the money dialog of W19 locks the scroll with a <style> that carries the nonce, and "Cancelar" gives the focus back
u3-real-csp/real-csp.spec.ts > the REAL screens of U3 under the strict CSP, at 1280 px and 360 px > the screens of U1 and U2 touched by the base layer do not scroll sideways at 360 px
u4-admin-width/admin-width.spec.ts > the administrator app at 360 px (U4) > A1 status, A2 invitations, A3 feedback and A6 kill switch do not scroll sideways
u4-admin-width/admin-width.spec.ts > the administrator app at 360 px (U4) > A10 to A15, the REAL section and the first REAL user, do not scroll sideways
u4-admin-width/admin-width.spec.ts > the administrator app at 360 px (U4) > A16 terms and A17 privacy, outside the frame, do not scroll sideways
u4-admin-width/admin-width.spec.ts > the administrator app at 360 px (U4) > A4 default filter and A5 goals of the beta do not scroll sideways
u4-admin-width/admin-width.spec.ts > the administrator app at 360 px (U4) > A7 data requests, A8 new request and A9 the first request do not scroll sideways
u4-admin-width/admin-width.spec.ts > the administrator app at 360 px (U4) > the menu opens the navigation in its side panel and gives the focus back to its button
u4-discovery/smoke.spec.ts > U4: filter, assessment panel and Esc back to the row
u5-bots-decision/smoke.spec.ts > U5: wizard, start, pause, resume and stop of a PAPER bot
u7-ledger-pnl/smoke.spec.ts > U7: P&L, ledger and reconciliation of an account without operations
u8-admin-feedback/smoke.spec.ts > U8: administrator entry, status, invitations, kill switch and feedback
u9-dashboard/smoke.spec.ts > U9: the dashboard shows a pause made in another tab without reloading
zz-admin-default-filter/admin-default-filter.spec.ts > U5: the default filter of the discovery and the goals of the beta at 360 px
zz-bot-deletion/bot-deletion.spec.ts > the deletion of a PAPER bot, with its undo > a VALIDATED bot is deleted from its screen, the list shows the notice and the undo brings it back
zz-bot-deletion/bot-deletion.spec.ts > the deletion of a PAPER bot, with its undo > a new draft is really deleted, without the notice "Desfazer"
zz-bot-deletion/bot-deletion.spec.ts > the deletion of a PAPER bot, with its undo > deleted again from the screen of the bot, it goes to the list with the notice
zz-bot-deletion/bot-deletion.spec.ts > the deletion of a PAPER bot, with its undo > the link of the deleted bot shows "Bot não encontrado", also at 360 px
zz-bot-deletion/bot-deletion.spec.ts > the deletion of a PAPER bot, with its undo > the list with the notice does not scroll sideways at 360 px
zz-discovery-paper/discovery-paper.spec.ts > a PAPER bot in the automatic discovery, from the wizard to its last cycle > at 360 px the bot screen does not scroll sideways
zz-discovery-paper/discovery-paper.spec.ts > a PAPER bot in the automatic discovery, from the wizard to its last cycle > creates the bot in the discovery, starts it and shows its last cycle without unknown
zz-discovery-paper/discovery-paper.spec.ts > a PAPER bot in the automatic discovery, from the wizard to its last cycle > stops its bot at the end
zz-paper-real-unico/paper-real-unico.spec.ts > PAPER and REAL bots in one view, one buy in each mode, never added > /bots lists both bots together, each with its mode in text
zz-paper-real-unico/paper-real-unico.spec.ts > PAPER and REAL bots in one view, one buy in each mode, never added > /pnl shows the PAPER bot and its result only in US$, never the REAL bot, and no general total
zz-paper-real-unico/paper-real-unico.spec.ts > PAPER and REAL bots in one view, one buy in each mode, never added > C4 answers only the period and the two blocks, each with only its own unit, and no general total
zz-paper-real-unico/paper-real-unico.spec.ts > PAPER and REAL bots in one view, one buy in each mode, never added > U3 1. the dashboard shows "Resultado simulado" in US$ with the disclaimer and "Resultado real" in SOL without it
zz-paper-real-unico/paper-real-unico.spec.ts > PAPER and REAL bots in one view, one buy in each mode, never added > U3 2. /bots starts with the focus on the filter; Simulado and Real show only their bots, in the address
zz-paper-real-unico/paper-real-unico.spec.ts > PAPER and REAL bots in one view, one buy in each mode, never added > U3 3. the screen of each bot shows its P&L only in the unit of its own mode
zz-paper-real-unico/paper-real-unico.spec.ts > PAPER and REAL bots in one view, one buy in each mode, never added > U3 5. a bot id that does not exist shows only "Bot não encontrado." and no data
zz-paper-real-unico/paper-real-unico.spec.ts > PAPER and REAL bots in one view, one buy in each mode, never added > U3 6. "7 dias" goes to the address and reads the PAPER block of C4 with RANGE in UTC; no general total
zz-paper-real-unico/paper-real-unico.spec.ts > PAPER and REAL bots in one view, one buy in each mode, never added > U3 8. at 360 px no new screen scrolls sideways
zz-paper-real-unico/paper-real-unico.spec.ts > PAPER and REAL bots in one view, one buy in each mode, never added > U4 1. with the flag off (verify.sh) /bots shows no notice of the own quantity
zz-paper-real-unico/paper-real-unico.spec.ts > PAPER and REAL bots in one view, one buy in each mode, never added > U4 2. at 360 px with the flag on, the notice shows in Todos and Real by its exact name, never in Simulado
zz-paper-real-unico/paper-real-unico.spec.ts > PAPER and REAL bots in one view, one buy in each mode, never added > at 360 px neither /pnl nor /bots scrolls sideways
zz-paper-real-unico/paper-real-unico.spec.ts > PAPER and REAL bots in one view, one buy in each mode, never added > creates a PAPER bot of the recorded mint through the screens, with Simulado chosen by default
zz-paper-real-unico/paper-real-unico.spec.ts > PAPER and REAL bots in one view, one buy in each mode, never added > creates a REAL bot of the recorded mint through the confirmation and the limits of the account
zz-paper-real-unico/paper-real-unico.spec.ts > PAPER and REAL bots in one view, one buy in each mode, never added > credits a deposit of 1 SOL in the bot wallet before the REAL bot exists
zz-paper-real-unico/paper-real-unico.spec.ts > PAPER and REAL bots in one view, one buy in each mode, never added > each bot buys once in its own mode: the PAPER fill in US$, the REAL order CONFIRMED in SOL
zz-pnl-chart/pnl-chart.spec.ts > the chart of the P&L PAPER on the dashboard > at 360 px the chart fills its card and the page never scrolls sideways
zz-pnl-chart/pnl-chart.spec.ts > the chart of the P&L PAPER on the dashboard > no CSP violation on the dashboard with the chart open
zz-pnl-chart/pnl-chart.spec.ts > the chart of the P&L PAPER on the dashboard > the buttons switch to 7D and to 30D with aria-pressed, by click and by keyboard
zz-pnl-chart/pnl-chart.spec.ts > the chart of the P&L PAPER on the dashboard > the card opens on 1D with the line, the gap of the unknown hour and its legend
zz-real-close-delete/real-close-delete.spec.ts > a stopped REAL bot closes its positions and is deleted > "Excluir bot" deletes the bot (MARKED)
zz-real-close-delete/real-close-delete.spec.ts > a stopped REAL bot closes its positions and is deleted > a stopped REAL bot holds the recorded mint, bought by the bot itself (zz-paper-real-unico)
zz-real-close-delete/real-close-delete.spec.ts > a stopped REAL bot closes its positions and is deleted > the P&L REAL keeps the deleted bot with "Excluído", in SOL and never in the PAPER block
zz-real-close-delete/real-close-delete.spec.ts > a stopped REAL bot closes its positions and is deleted > the deletion is refused with the tokens of the bot and "Encerrar posições" sells them (M5, M6)
zz-real-discovery/real-discovery.spec.ts > a REAL bot in the automatic discovery, accepted and without the blocked tokens > at 360 px the bot screen does not scroll sideways (BR3.5)
zz-real-discovery/real-discovery.spec.ts > a REAL bot in the automatic discovery, accepted and without the blocked tokens > blocks the most liquid candidate through the route of the administrator
zz-real-discovery/real-discovery.spec.ts > a REAL bot in the automatic discovery, accepted and without the blocked tokens > creates a REAL bot in the discovery only after the box of the confirmation (M3)
zz-real-discovery/real-discovery.spec.ts > a REAL bot in the automatic discovery, accepted and without the blocked tokens > starts the bot and its last cycle never shows the blocked token (BR2.2)
zz-real-discovery/real-discovery.spec.ts > a REAL bot in the automatic discovery, accepted and without the blocked tokens > stops its bot at the end
zz-u2-screen-width/screen-width.spec.ts > the PAPER screens of U2 at 360 px, under the strict CSP > W10 /convite and W11 /convite/[codigo] (loaded once) at 360 px, without style= in their HTML
zz-u2-screen-width/screen-width.spec.ts > the PAPER screens of U2 at 360 px, under the strict CSP > W12 /novo-aceite shows the summary and the two boxes at 360 px, and nothing is sent
zz-u2-screen-width/screen-width.spec.ts > the PAPER screens of U2 at 360 px, under the strict CSP > W13 /termos and W14 /privacidade at 360 px, without style= in their HTML
zz-u2-screen-width/screen-width.spec.ts > the PAPER screens of U2 at 360 px, under the strict CSP > W4 /bots, W8 /pnl and W9 /conta do not scroll sideways at 360 px
zz-u2-screen-width/screen-width.spec.ts > the PAPER screens of U2 at 360 px, under the strict CSP > W5 /bots/new does not scroll sideways at 360 px before the draft is sent
zz-u2-screen-width/screen-width.spec.ts > the PAPER screens of U2 at 360 px, under the strict CSP > W6 /bots/new/[botId] (the wizard of a new draft) does not scroll sideways at 360 px
zz-u2-screen-width/screen-width.spec.ts > the PAPER screens of U2 at 360 px, under the strict CSP > W7 /bots/[botId] does not scroll sideways at 360 px and shows the state section and the summary cards
zz-u2-screen-width/screen-width.spec.ts > the PAPER screens of U2 at 360 px, under the strict CSP > the deletion dialog of the draft locks the scroll with a <style> that carries the nonce, and deletes it
zz-u2-screen-width/screen-width.spec.ts > the PAPER screens of U2 at 360 px, under the strict CSP > the shell of the routes with a session, delivered by the server, has no style attribute
```

## Step 13: comparação no fim da U4

- A mesma listagem, na árvore de trabalho do fim da U4, deu de novo **112 casos em 33 arquivos**.
- A diferença de linhas está vazia: nenhuma linha saiu e nenhuma entrou. A contagem por arquivo é igual à do Step 1.
- O SHA-256 da listagem ordenada é o mesmo nas duas medidas:
  `e97c512d2d28062b3ca436020a0426cf810c16a4e3dc8937fe80472f2e58d0d1`.
- Nenhum arquivo de `apps/web/e2e/` mudou na U4 (`git status` vazio na pasta), então nenhum caso perdeu asserção.

Contagem por arquivo (igual nas duas medidas): `real-ui` 6, `u3-real-csp` 6, `real-bot-wallet` 4, `real-v2-exits` 4,
`real-v1-exports` 3, `canvas-fidelity-slice` 5, `zz-paper-real-unico` 16, `zz-u2-screen-width` 9, `legal-documents` 6,
`u4-admin-width` 6, `csp-radix` 5, `zz-bot-deletion` 5, `zz-real-discovery` 5, `real-ops` 4, `zz-pnl-chart` 4,
`zz-real-close-delete` 4, `zz-discovery-paper` 3, `real-swap` 2 e 1 caso em cada um dos outros 15 arquivos.

## Step 2: comando do runner

O comando registrado em `unit-test-instructions.md`, rodado da raiz do repositório
(`npx --no-install --prefix apps/web jest --config apps/web/jest.config.ts …`), falha antes do primeiro teste: o
`next/jest` não acha o `package.json` ("Can't resolve main package.json file"). Os comandos que funcionam rodam de
dentro de `apps/web`:

```bash
# em apps/web
npx --no-install jest src/features/real
npx --no-install jest --coverage --runInBand
./node_modules/.bin/playwright test --list --project=chromium <pastas do verify.sh>
# em apps/admin
npx --no-install jest src/lib/theme
```

## Resultados da verificação local (Step 13)

| Verificação | Resultado |
|---|---|
| `jest src/features/real` (apps/web) | 21 suítes, 346 testes, todos verdes |
| `jest src/lib/theme` (apps/admin: `parity.test.ts`, `theme.test.ts` e os outros 2) | 4 suítes, 51 testes, verdes |
| `real-lint.test.ts`, `prohibited-terms.test.ts`, `h1-guard.test.ts` (apps/web) | 3 suítes, 35 testes, verdes |
| `eslint .` (apps/web) | sem erro nem aviso |
| `prettier --check .` (apps/web) | todos os arquivos no estilo do Prettier |
| `tsc --noEmit` (apps/web) | sem erro |
| `jest --coverage --runInBand` (apps/web) | 164 suítes, 2.101 testes, verdes; linhas 94,88% (piso de 80%), comandos 94,14%, ramos 88,79%, funções 91,38% |
| `playwright test --list --project=chromium` | 112 casos em 33 arquivos, igual ao Step 1 |

Cobertura de linhas das telas e dos componentes do REAL que mudaram (meta das instruções: pelo menos 90%):
`OverviewScreen` 96%, `DepositWithdrawScreen` 96,69%, `ActivationScreen` 93,23%, `ModeScreen` 93,75%,
`OrdersScreen` 98,46%, `ConditionalsTab` 92,3%, `ConditionalDialog` 97,18%, `FiscalExportPanel` 96,15%,
`ModalDialog` 90%, `RealPnlCard` 90%, `ReleaseStatus` 93,75%, `SigningDialog` 98,76%, e 100% em `real-classes.ts`,
`SolAmountInput`, `PauseBanner`, `MoneyConfirmDialog`, `ModeSelector` e `RealErrorNotice`. Na primeira medida,
`OverviewScreen` (85%) e `SigningDialog` (86,41%) ficavam abaixo da meta por ramos de hoje sem teste; os casos novos do
último bloco de `real-canvas.test.tsx` cobrem esses ramos. Nenhum limite nem exclusão de cobertura mudou.

O `verify.sh` não rodou na máquina local (falta de memória; regra do `project.md`). Os specs rodam na CI, nos jobs
`smoke` e `e2e` do commit do Step 14.

## Testes Jest que mudaram (cada um confere o mesmo comportamento)

| Arquivo e caso | Antes | Depois | Por que o comportamento é o mesmo |
|---|---|---|---|
| `real-look` › "PauseBanner and ReleaseStatus are warning …" (título: "Alerts" virou "notices") | `data-slot="alert"`, `border-l-warning` | `data-slot="canvas-notice"`, `data-variant="warning"`, `bg-warning-background`, `border-warning-border`, `text-warning` | continua conferindo o aviso de atenção, o `role="status"`, o testid, o ícone com `aria-hidden` e o texto; só o componente do aviso mudou (BR4.12) |
| `real-look` › W15 bloco do saldo | `rounded-[0.875rem]` | `rounded-inner` | os mesmos 14 px, agora pelo token do tema |
| `real-look` › W18 aviso do kill switch | `tagName` `P`, `border-l-warning`, `[aria-hidden]` | `tagName` `DIV`, `data-slot="canvas-notice"`, classes do aviso de atenção, `svg[aria-hidden]`, sem "⛔" no texto | o aviso continua com `role="status"`, o testid, o texto e o ícone escondido; o saque continua visível e habilitado (asserções de hoje mantidas) |
| `real-look` › W20 abas (papéis e setas) | `aria-selected:bg-card`, `aria-selected:border-border` | `aria-selected:bg-segment-active`, `aria-selected:text-foreground`, sem `aria-selected:border-border` | a aba escolhida continua marcada por `aria-selected` (conferido no mesmo caso) e pela cor do tema; só o fundo e a borda da prancheta mudaram |
| `real-look` › W19 cartões de opção | `rounded-2xl`, `has-[:checked]:border-primary`, `has-[:checked]:bg-accent` | `rounded-option`, `has-[input:checked]:border-primary`, `has-[input:checked]:bg-option-selected`, e o rádio com `size-[18px]` | o raio de 16 px, a borda primária e o fundo do escolhido seguem o mesmo sinal (o rádio marcado); o rótulo, a descrição e o clique continuam conferidos |
| `real-look` › W20 trilho das abas | `aria-selected:bg-card` | `aria-selected:bg-segment-active` | o mesmo trilho e as mesmas duas abas; só a cor da aba escolhida segue a prancheta |
| `OrdersScreen.test` › "keeps the eight columns …" (título acrescido de "Lado before Token") | colunas Data, Token, Lado, … | colunas Data, Lado, Token, …; mais a conferência das células da linha e do cartão na mesma ordem | as mesmas oito colunas e os mesmos textos; só a ordem segue a prancheta (D4-9), como o plano previa |

Nenhum caso foi apagado. Os casos novos estão em `DepositWithdrawScreen.test.tsx` (4, Step 3) e em
`real-canvas.test.tsx` (51, Step 11).

## Testes escritos e não rodados aqui

Nenhum spec de ponta a ponta foi escrito nem mudado na U4. Os specs que leem as telas do REAL (`real-bot-wallet`,
`real-ui`, `real-v2-exits`, `real-v1-exports`, `u3-real-csp`, `canvas-fidelity-slice`) foram conferidos por leitura
contra o código novo (Step 12) e rodam só na CI, porque precisam do Docker Compose com o validador Solana local e a
máquina local não aguenta o `verify.sh`. Pontos conferidos:
- `real-ui` caso 1: as duas frases do teto continuam visíveis depois de digitar (agora visíveis sempre);
- `real-ui` caso 6: o "Sacar" com foco precisa de `outlineStyle` diferente de `none`; o botão do canvas tem
  `outline-none`, por isso o "Sacar" ganhou `focus-visible:outline-solid` (ver desvios);
- `real-bot-wallet`: a ordem do Tab (caixa → "Continuar"; teto → "Assinar"), o endereço inteiro em
  `real-activation-address` e `real-deposit-address`, o texto do consentimento dentro de `real-activation-consent`;
- `real-v2-exits`: "Aberta" e "Cancelada" continuam como texto dentro de `real-exits-list` e `real-exits-state-<id>`;
- `u3-real-csp`: rádios nativos dirigidos por `check()`, cartões em 360 px e tabela em 1280 px, o `<style>` com nonce
  do diálogo do modo (mesmo primitivo Radix), sem estilo inline.

## Desvios em relação ao plano

1. **Foco visível do "Sacar".** O `canvasButtonVariants` traz `outline-none`, que no Tailwind 4 vira
   `outline-style: none` e anula o contorno de foco da base (`globals.css`). O spec `real-ui` caso 6 lê esse contorno
   no "Sacar". Para não mudar o spec, o "Sacar" ganhou `focus-visible:outline-solid`, que devolve o contorno da base só
   no foco por teclado; o anel do canvas continua. Um teste em `real-canvas.test.tsx` confere a classe.
2. **Blocos do saque: colunas pela largura do cartão (Step 7, resolvido).** O plano (R-02) pedia `grid-cols-1
   md:grid-cols-2`. Com essa regra, entre 768 px e cerca de 860 px os dois cartões (Depositar e Sacar) ficam lado a
   lado, e cada bloco do saque fica com só uns 112 px de largura útil; o valor com 9 casas em Mono 15 px
   ("1,250000000 SOL") mede uns 135 px e sairia do fundo do bloco em até uns 23 px. Por decisão do condutor, que segue
   a recomendação (o fundador pediu para seguir as recomendações), as colunas passaram a depender da largura do cartão
   "Sacar": `@container` no cartão (`real-withdraw`) e `grid-cols-1 @sm:grid-cols-2` nos blocos
   (`real-withdraw-blocks`), com `whitespace-nowrap` no valor. O limiar `@sm` (24rem, 384 px de largura útil do
   cartão) dá pelo menos (384 − 12) / 2 − 24 = 162 px de texto por bloco, acima dos ~150 px pedidos. Na largura da
   prancheta (1280 px e acima) o cartão tem cerca de 416 px ou mais, então os blocos ficam em duas colunas; em 360 px e
   na faixa de 768 a ~860 px, em uma coluna. O teste de classes de `real-canvas.test.tsx` confere `@container` no
   cartão, `grid-cols-1` e `@sm:grid-cols-2` nos blocos e a ausência de `md:grid-cols-2`.
3. **Comandos do runner.** Os comandos de `unit-test-instructions.md` rodam de dentro de `apps/web` (ver Step 2).
4. **Guarda das leituras do saque (Step 3).** Para contar só as leituras da tela, o teste informa antes à moldura o
   REAL da sessão (`updateSessionReal`); a única leitura de ordens que sobra é a do aviso de assinatura da moldura
   (`limit: 1`, modo Assinada), então o teste confere que a lista da tela (`limit: 20`) não foi lida.
5. **Testids novos, só acrescentados.** `real-cap-note`, `real-withdraw-blocks`, `real-activation-consent-notice`,
   `<testId>-actions` no rodapé do `MoneyConfirmDialog` e `real-exits-state-badge-<id>`. Nenhum testid de hoje mudou.
6. **Ordem dos botões do `SigningDialog`.** Ficou "Assinar na carteira" e depois "Recusar", como hoje, porque o foco
   inicial e a ordem do Tab são lidos pelos testes; só as classes e o rodapé do canvas mudaram.
7. **Testes de cobertura.** Para a meta de 90% das instruções, `real-canvas.test.tsx` ganhou casos de ramos de hoje do
   teto (sem carteira, carteira que recusa, desafio recusado, "Tentar de novo") e do `SigningDialog` (sessão lida pelo
   diálogo, sessão que não pode ser lida, carteira que não assina transações). O comportamento é o de hoje.

## Desvios da prancheta (D4-1 a D4-14), como implementados

| # | Como ficou no código |
|---|---|
| D4-1 | Todos os valores em SOL com 9 casas, só por `money.ts`; nenhum formato novo de dinheiro |
| D4-2 | "Saldo conferido em …" (`real-overview-as-of`) abaixo dos blocos, 13 px `muted` |
| D4-3 | A linha "Teto: X (máximo Y)" e "· Ajustado pelo administrador" (`real-cap-current`, `real-cap-admin`) acima do campo |
| D4-4 | As posições com "Definir stop e alvo" (agora `secondary` de 40 px) no cartão do P&L REAL |
| D4-5 | O "Pronto" só depois da ativação, tracejado (`border-dashed border-btn-border`), sem o sobretítulo, com o endereço inteiro e "Copiar" |
| D4-6 | O endereço do depósito inteiro (`real-deposit-address`), no bloco de raio 12 |
| D4-7 | O rótulo "Disponível para saque" e "… agora" (pausa por divergência ou restauração), sem mudança de regra |
| D4-8 | "Salvar modo" desabilitado com "Escolha um modo diferente do atual."; "Automática nas saídas" com "Em breve" e o cartão a 60% |
| D4-9 | As oito colunas, Lado antes de Token, o mint 4+4 e a data com ano e segundos |
| D4-10 | A exportação CSV abaixo das abas (cartão grande, campos do canvas, botão `secondary`), "Carregar mais" `secondary` e os cartões abaixo de 768 px |
| D4-11 | Sem run do `captures` da parte; ele entra no run completo do Step 15 |
| D4-12 | A contagem final contra a referência da B1 fica para o Step 15; a U4 não apagou caso (comparação acima) |
| D4-13 | Os diálogos de dinheiro continuam `alertdialog`, com os pares Valor, Destino e Efeito, no visual do diálogo do canvas |
| D4-14 | "Sacar" na variante `primary` do canvas (cor principal), nunca `money`, inclusive com o kill switch acionado |

## O que fica para depois do Step 13

- Step 14: o commit em `main` e o push (condutor).
- Step 15: o run completo do `captures` (app e `apps/admin`, nos dois temas), a tabela por tela, a contagem contra a
  referência da B1 e a lista final de pendências (condutor, com o aviso ao fundador).
