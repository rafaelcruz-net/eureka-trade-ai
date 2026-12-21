# Rastreabilidade final entre Units — intent `261216-web-canvas-fidelity`

Comando (raiz do repositório, sozinho): `aidlc engine sensor-traceability --stage build-and-test`.

## Veredito

**Falha** (`"pass": false`). Dez IDs sem cobertura: `FR10.2`, `FR10.3`, `FR10.4`, `NFR4`, `NFR7`, `NFR8`, `AC2.4.1`, `AC3.10.1`, `AC4.6.1`, `AC4.6.2`.

Todos vêm de dois trabalhos marcados `Deferred` nos `traceability.json` da geração de código: o run completo do `captures` com a tabela por tela (fundador) e o run do cenário `u5` do `load-test` (responsável). Nenhum vem de código ausente.

## IDs sem cobertura

| ID | Não construído | Dono / Unit | Motivo | Como fecha |
|---|---|---|---|---|
| AC2.4.1 | — | u2-painel-scanner | `captures` da parte adiado para o fim do intent (decisão do fundador, 2026-12-17) | run completo do `captures` e tabela por tela |
| AC3.10.1 | — | u3-resto-paper | idem (D3-11) | idem |
| AC4.6.1 | — | u4-real | Step 15 do plano da U4 | idem |
| AC4.6.2 | — | u4-real | Step 15 do plano da U4 | idem, mais a aprovação do fundador |
| FR10.2 | AC4.6.1, AC4.6.2 | U1 a U4 | depende dos ACs acima | idem |
| FR10.3 | AC2.4.1, AC3.10.1, AC4.6.1, AC4.6.2 | U1 a U4 | idem | idem |
| FR10.4 | AC2.4.1, AC3.10.1, AC4.6.1, AC4.6.2 | U1 a U4 | idem | idem |
| NFR4 | u2-painel-scanner: NFR4.2 | u2-painel-scanner | conferência em 1280 e 360 px no run completo | run completo do `captures` |
| NFR7 | u4-real: NFR7.2 | u4-real | run completo do `captures` fecha o intent | idem |
| NFR8 | u2-painel-scanner: NFR8.3 | u2-painel-scanner | run verde do `u5` no mesmo SHA, antes da publicação | run do `load-test` `u5` |

## IDs cobertos

| ID | Coberto por | Unit e arquivo |
|---|---|---|
| FR1.1, FR1.2, FR1.3 | AC1.1.1 a AC1.1.3 | u1-base: `apps/web/src/app/globals.css`, `components/ui/canvas/button.tsx`, `app/theme.css` |
| FR1.4 | AC1.2.1, AC1.2.2 | u1-base: `components/ui/canvas/field.tsx`, `apps/admin/src/lib/theme/parity.test.ts` |
| FR1.5 | AC1.3.1, AC1.3.2 | u1-base: `apps/web/src/app/layout.tsx`, `app/font-guard.test.ts` |
| FR1.6, FR10.1 | AC1.6.1 a AC1.6.3 | u1-base: `apps/web/e2e-captures/screens.ts`, `captures.spec.ts`, `e2e/canvas-fidelity-slice/slice.spec.ts` |
| FR2.1, FR2.2, FR2.3 | AC1.4.1 a AC1.4.3 | u1-base: `components/shell/PrimaryNav.tsx`, `TopBar.tsx`, `AppShell.tsx` |
| FR2.4, FR5.1, FR5.2 | AC2.3.1 a AC2.3.3 | u2-painel-scanner: `features/scanner/ScannerScreen.tsx`, `ScannerFiltersForm.tsx`, `ScannerTable.tsx` |
| FR3.1, FR3.2, FR3.3 | AC1.5.1 a AC1.5.3 | u1-base: `features/auth/LoginScreen.tsx`, `lib/i18n/messages.ts`, `LoginScreen.test.tsx` |
| FR4.1, FR4.2 | AC2.1.1 a AC2.1.3 | u2-painel-scanner: `features/dashboard/DashboardBalanceCards.tsx`, `PnlChartCard.tsx`, `BotsCard.tsx` |
| FR6.1 | AC3.1.1, AC3.1.2 | u3-resto-paper: `features/bots/BotList.tsx`, `BotScreens.test.tsx` |
| FR6.2 | AC3.2.1, AC3.2.2 | u3-resto-paper: `features/bots/BotCreate.tsx`, `BotWizard.tsx` |
| FR6.3, FR8.2 | AC3.3.1, AC3.3.2 | u3-resto-paper: `features/bots/BotDetail.tsx`, `Dialog.tsx` |
| FR6.4 | AC3.4.1 | u3-resto-paper: `features/pnl/PnlScreen.tsx` |
| FR6.5 | AC3.6.1 | u3-resto-paper: `features/account/AccountScreen.tsx` |
| FR6.6, FR8.3 | AC3.7.1, AC3.7.2 | u3-resto-paper: `features/auth/InviteScreen.tsx`, `app/not-found.tsx` |
| FR6.7 | AC3.8.1 | u3-resto-paper: `features/reacceptance/ReacceptanceScreen.tsx` |
| FR6.8 | AC3.9.1 | u3-resto-paper: `features/legal/LegalDocument.tsx` |
| FR7.1 | AC4.1.1 | u4-real: `features/real/screens/OverviewScreen.tsx` |
| FR7.2 | AC4.2.1 | u4-real: `features/real/screens/ActivationScreen.tsx` |
| FR7.3 | AC4.3.1, AC4.3.2 | u4-real: `features/real/screens/DepositWithdrawScreen.tsx` e o teste |
| FR7.4 | AC4.4.1 | u4-real: `features/real/screens/ModeScreen.tsx` |
| FR7.5 | AC4.5.1 | u4-real: `features/real/screens/OrdersScreen.tsx` |
| FR8.1 | AC2.1.x, AC2.3.x, AC3.1.x | u2-painel-scanner, u3-resto-paper |
| FR9.1, FR9.2 | AC2.2.1 a AC2.2.3, AC3.5.1 a AC3.5.4 | u2-painel-scanner: `bots/application/BotQueries.java`, `BotLastOrderView.java`, `BotListLastOrderIT.java`; u3-resto-paper: `pnl/domain/PeriodTotals.java`, `features/pnl/pnl-period.ts`, `pnl/domain/PnlSnapshotTotal.java`, `pnl/web/PnlWindows.java` |
| NFR1 | U1 NFR1.1 a NFR1.3; U2 NFR1.1; U3 NFR1.2; U4 NFR1.4 | as quatro Units |
| NFR2 | U1 NFR2.1, NFR2.2; U3 NFR2.1; U4 NFR2.3 | u1-base, u3-resto-paper, u4-real |
| NFR3 | U1 NFR3.1, NFR3.2; U2 NFR3.1; U3 NFR3.2; U4 NFR3.3 a NFR3.5 | as quatro Units |
| NFR5 | U2 NFR5.1; U3 NFR5.2; U4 NFR5.3 a NFR5.6 | u2, u3, u4 |
| NFR6 | U3 NFR6.1; U4 NFR6.2 | u3, u4 |
| NFR9 | U1 NFR9.1, NFR9.2 | u1-base |
| NFR10 | U1 NFR10.1, NFR10.2; U2 NFR10.1; U3 NFR10.2; U4 NFR10.3 | as quatro Units |

Todos os demais ACs (AC1.1.1 a AC1.6.3, AC2.1.1 a AC2.3.3, AC3.1.1 a AC3.9.1, AC4.1.1 a AC4.5.1) estão construídos, cada um com o arquivo listado acima.

## Observação

A cobertura por ID deste sensor é a de construção (arquivo que constrói cada ID). A verificação por meta (valor medido e evidência) está na `## Target Verification Matrix` de `build-and-test-summary.md`. Os dez IDs acima são achados desta etapa e devem ser mostrados no gate de aprovação.
