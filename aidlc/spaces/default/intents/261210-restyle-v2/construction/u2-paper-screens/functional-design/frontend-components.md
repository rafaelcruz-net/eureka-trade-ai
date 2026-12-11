# Componentes de interface — U2 `u2-paper-screens`

Base: `functional-spec.md` e `rules.md` desta pasta, `inception/contract-design/contract-summary.md` (C1 a C3), `inception/refined-mockups/mockups.md` e o código de hoje do `apps/web`.

Nenhum componente novo de `src/components/ui` entra na U2: as telas usam o kit da U1 (`Badge`, `Button`, `Card`, `Input`, `Table`, `Dialog`, `Sheet`, `Alert`) como está. Nenhuma prop pública de componente compartilhado muda. A U2 troca classes e marcação dentro das telas, sem mudar texto, `data-testid`, `id`, papel, rótulo nem estrutura lida pelos specs (BR6.3).

## Hierarquia

```
AppShell (U1)
├── W4 BotList ── BotModeFilter, BotFilterPanel, TableScroll + Table, BotStateBadge*, UndoToast
├── W5 BotCreate ── SelectionStep, LimitFields
├── W6 BotWizard ── ModeStep, SelectionStep, LimitFields, RealBotLimitsStep, RealDiscoveryAcceptance
├── W7 BotDetail ── BotStateBadge*, DetailShortcuts, LastCycleTokens, Dialog/DeleteBotDialog, RealCloseDialog,
│                   EditSelectionDialog, RealConfirmDialog (só classes); BotNotFound (404, só classes)
├── W8 PnlScreen ── PeriodSelector, PnlModeBlock (Simulado, Real), BotPnlLines, BotTradesTable, LedgerList,
│                   ReconciliationPanel, PnlDeletedRow, ComparisonView, SignedValue
└── W9 AccountScreen ── TermsStatusPanel, DataRequestsSection (Form, List, Detail)
Tela sem sessão (cabeçalho com Logo + ThemeToggle, da U1)
├── W10, W11 InviteScreen
├── W12 ReacceptanceScreen ── LegalSummary, TermsConsentBoxes
└── W13, W14 LegalPage ── LegalDocument ("Nesta página"), VersionHistory, RetentionTable
```

`*` `BotStateBadge` é um componente pequeno, novo, dentro de `features/bots/`: recebe o estado e o `data-testid` e devolve o `Badge` da variante de BR1.2 com o texto de `stateText`. Fica fora de `components/ui` porque conhece o estado do bot. Do mesmo jeito, `DataRequestStatusBadge`, em `features/data-requests/`, devolve o `Badge` da variante de BR1.4 para o estado do pedido.

Os selos de `unknown` com motivo (`BotList`, `SignedValue`, `PnlModeBlock`, `LastCycleTokens`) recebem `whitespace-normal`, como o `AssessmentPanel` da U1, para não passar de 360 px (BR4.1, BR6.2).

## O que muda por componente

| Componente | Mudança | Regras |
|---|---|---|
| `BotList` | tabela num cartão da prancheta; o estado no `BotStateBadge` com o `data-testid` `bots-state-<id>`; o `unknown` da coluna de P&L no selo neutro com `data-status="UNKNOWN"` | BR1.1, BR1.2, BR2.1, BR4.1, BR6.2 |
| `BotsShell` | o rótulo do modo passa de `variant="state"` para `paper` | BR6.4 |
| `BotCreate`, `SelectionStep`, `LimitFields` | campos de 44 px e cartões; os controles que os testes dirigem continuam nativos | BR2.1 |
| `BotWizard`, `ModeStep`, `RealBotLimitsStep`, `RealDiscoveryAcceptance` | cada etapa num cartão, "Etapa N de 5" de hoje | BR2.2 |
| `BotDetail`, `DetailShortcuts` | cabeçalho do `WebBot`; o `BotStateBadge` com `data-testid="bot-state"` e só o texto do estado, depois de "Estado:"; `bot-header` e `bot-reasons` como hoje; filtros em uso e tokens do último ciclo em cartões | BR1.1, BR1.2, BR2.1 |
| `LastCycleTokens` | o `unknown` ("? unknown") no selo neutro, com quebra de linha; o `data-testid` fica na célula e nenhum `data-status` é criado | BR4.1 |
| `PeriodSelector` | o grupo de períodos como trilho de pílulas, rótulos de hoje | BR2.4 |
| `PnlModeBlock` | cada modo num cartão próprio, com o selo do modo; o aviso só no Simulado; o `unknown` no selo neutro | BR3.1, BR3.3, BR4.1 |
| `SignedValue` | números na JetBrains Mono; o `unknown` no selo neutro | BR4.1 |
| `BotTradesTable`, `LedgerList` | tabela no cartão; o rótulo do modo de `state` para `paper` | BR6.4 |
| `PnlScreen` | "sem liquidez" de `state` para `warning`; demais selos na variante do sentido | BR6.4 |
| `PnlDeletedRow` | o selo "Excluído" em `neutral`; `data-deleted="true"` igual | BR1.2, BR1.3 |
| `ComparisonView` | os dois lados em cartões separados, sem soma | BR3.1 |
| `AccountScreen`, `TermsStatusPanel`, `DataRequests*` | cartões de `WebConta`; o estado do pedido num `DataRequestStatusBadge`* com o `data-testid` de hoje (`data-requests-row-status`) e a variante de BR1.4 | BR1.4, BR2.1 |
| `InviteScreen` | só o cartão central de `WebConvite`; o cabeçalho já veio da U1 | BR2.1, BR5.1 |
| `BotList`, `UndoToast`, `DeleteBotDialog`, `EditSelectionDialog`, `RealConfirmDialog`, `BotNotFound` | só classes do kit; textos, papéis e `data-testid` de hoje | BR2.1, BR6.3 |
| `ReacceptanceScreen`, `LegalSummary`, `TermsConsentBoxes` | cabeçalho com marca e botão; cartão de `WebNovoAceite`; caixas nativas | BR5.1, BR5.2 |
| `LegalPage`, `LegalDocument`, `VersionHistory`, `RetentionTable` | cabeçalho com o `ThemeToggle`; leiaute de `WebTermos`; erro e versão não encontrada pelo guia | BR5.1, BR5.2, BR5.3 |

## Estado e dados

Nenhum componente ganha estado, chamada à API ou prop nova, além do `BotStateBadge`. Os carregamentos, os erros e o tema continuam os de hoje e da U1.

## Validação de formulário

Sem mudança: as validações de `features/bots/validation.ts` e do pedido de dados continuam as de hoje. Só o visual da mensagem de erro do campo muda, para o guia de estilo.

## Testes Jest que a U2 deve ajustar ou criar

- `BotStateBadge`: um teste por estado (variante e texto) e o `data-testid` repassado, inclusive `bot-state`.
- `DataRequestStatusBadge`: um teste por estado do pedido (variante e texto) e o `data-testid` repassado.
- Os testes de `BotList`, `BotDetail`, `PnlModeBlock`, `SignedValue`, `LastCycleTokens` e `PnlDeletedRow` que leem a marcação do estado ou do `unknown`: ajuste só onde a marcação mudou, conferindo o mesmo comportamento (`team.md`, "Testes Jest numa troca de visual").
- `LegalPage` e `ReacceptanceScreen`: o botão "Tema escuro" no cabeçalho, antes do h1.

## Assumptions & Open Questions

None.
