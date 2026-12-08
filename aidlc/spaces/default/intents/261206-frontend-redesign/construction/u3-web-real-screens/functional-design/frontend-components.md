# Componentes de frontend — U3 `u3-web-real-screens`

Base: `functional-spec.md`, `rules.md` (BR3.1 a BR3.15) e os componentes da U1 em `apps/web/src/components/ui`.

## Hierarquia

```
AppShell (U1)
└── RealArea (área do REAL, com o selo e os avisos)
    ├── PauseBanner · SigningBanner · ReleaseStatus (Alert)
    ├── OverviewScreen (W15) → RealPnlCard · teto · ações
    ├── ActivationScreen (W16) → Card + consentimento
    ├── DepositWithdrawScreen (W18) → Card de depósito · Card de saque · histórico no TableScroll
    ├── ModeScreen (W19) → ModeSelector (rádios nativos) · SolAmountInput
    └── OrdersScreen (W20) → abas próprias · tabela de ordens · ConditionalsTab · FiscalExportPanel
Diálogos (base da U1): MoneyConfirmDialog · SigningDialog · ConditionalDialog
```

## Componentes reescritos

| Componente | Mudança | Regras |
|---|---|---|
| `RealArea`, `RealBadge`, `PauseBanner`, `SigningBanner`, `ReleaseStatus`, `RealErrorNotice` | classes do tema; `Alert` com ícone e texto | BR3.1, BR3.3 |
| telas W15, W16, W18, W19, W20 | `Card`, `Table` no `TableScroll`, controles nativos | BR3.1, BR3.4, BR3.7, BR3.8 |
| `OrdersScreen` (abas) | só classes do tema | BR3.6 |
| `MoneyConfirmDialog`, `SigningDialog`, `ConditionalDialog` | conteúdo com o visual novo | BR3.2 |
| `OrderStateBadge` | `Badge` com texto (nunca `Alert`) | BR3.3 |
| `OrdersScreen` (tabela e cartões) | `real-orders-table` com `hidden md:block` no `TableScroll`; `real-orders-cards` com `md:hidden` | BR3.7 |
| `RealPnlCard`, `ModeSelector`, `SolAmountInput`, `ConditionalsTab`, `FiscalExportPanel` | classes do tema | BR3.1, BR3.8 |
| telas da U1 e da U2 que ainda usam classes antigas (`LoginScreen`, `BotRow`, `BotsCard`, `ReconciliationLine`, `FeedbackDialog`, `DashboardModeCards` e os componentes com `dialog-actions`) | trocam a classe pelo componente ou pela classe do Tailwind | BR3.9 |
| `src/app/globals.css` | só `@import`, tema e camada base com `@apply` | BR3.9 |
| `src/app/legacy.css` | apagado | BR3.9 |

Nenhum componente novo entra em `src/components/ui`, e nenhum pacote novo entra.

## Interação e validação

- **Valores:** o `SolAmountInput` e as validações de hoje do saque, do teto e das condicionais não mudam. O erro fica junto ao campo, com `aria-describedby` e `aria-invalid`.
- **Diálogos:** foco inicial, foco preso e devolução do foco, como hoje.
- **Saque:** continua sempre disponível, inclusive com o kill switch ligado.

## Integração com a API

Sem mudança.

## Testes de componentes da Unit

- **Teste de guarda do CSS antigo** (novo): falha se o `legacy.css` existir ou se uma classe antiga aparecer num `className` de `src`.
- **Telas do REAL:** selo REAL no título, estados com texto, saque disponível com o kill switch.
- **Abas de ordens:** papéis e `aria-selected` como hoje.
- **Testes de hoje:** continuam verdes; os ajustes ficam listados no resumo da Unit.
