# Componentes de frontend — U2 `u2-web-paper-screens`

Base: `functional-spec.md`, `rules.md` (BR2.1 a BR2.21) e os componentes da U1 em `apps/web/src/components/ui`.

## Hierarquia

```
AppShell (U1)
├── BotsShell → BotList (W4)
│   ├── BotModeFilter (três rádios nativos)
│   ├── Table/TableScroll → linhas por bot (bots-row-<botId>)
│   ├── DeleteBotDialog · RealCloseDialog (diálogos base da U1)
│   └── UndoToast (próprio)
├── BotsShell → BotCreate (W5) / BotWizard (W6)
│   └── Card por passo → ModeStep · SelectionStep · LimitFields · RealBotLimitsStep · RealConfirmDialog · EditSelectionDialog
├── BotsShell → BotDetail (W7)
│   ├── cabeçalho (h1, selo do modo, estado, controles)
│   ├── DetailShortcuts (nav de atalhos, novo)
│   └── Card × 5 → Resumo · Filtros e último ciclo · Resultado · Limites e uso · Atividade
├── PnlScreen (W8) → PeriodSelector · PnlModeBlock × 2 · BotPnlLines · ComparisonView · LedgerList · ReconciliationPanel
├── AccountScreen (W9) → Card · DataRequestsSection
├── InviteScreen (W10, W11) → Card centralizado
├── ReacceptanceScreen (W12) → LegalSummary · TermsConsentBoxes
└── LegalPage (W13, W14) → LegalDocument (coluna de 70ch + índice lateral) · RetentionTable · VersionHistory
```

## Componentes novos ou reescritos

| Componente | Novo ou reescrito | Propriedades e estado | Regras |
|---|---|---|---|
| `DetailShortcuts` (em `features/bots`) | novo | `items: { id, label }[]`; sem estado; cada link aponta para `#<id>`, e o clique ou o Enter leva o foco ao h2 da parte | BR2.4 |
| `BotList` | reescrito (visual) | linhas numa `Table`; os `data-testid` de hoje | BR2.1, BR2.21 |
| `BotWizard`, `BotCreate` | reescrito (visual) | `Card` por passo; texto "Passo N de M" vindo do catálogo de mensagens | BR2.2 |
| `BotDetail` | reescrito (visual) | `Card` por parte, h2 com `id` e `tabIndex=-1` | BR2.3 |
| `PnlModeBlock`, `BotPnlLines`, `SignedValue` | reescritos (visual) | `Card` por modo; sinal e texto | BR2.7, BR2.8 |
| `AccountScreen`, `InviteScreen`, `ReacceptanceScreen`, `DataRequestsSection` | reescritos (visual) | `Card`, `Label`, `Input` | BR2.9 |
| `LegalPage`, `LegalDocument` | reescritos (visual) | grade de duas colunas a partir de 1280 px (`xl:`), índice fixo durante a rolagem (`sticky`) | BR2.10 |
| `UndoToast` | reescrito (visual) | o mesmo componente, com classes do Tailwind | BR2.6 |

Nenhum componente novo entra em `src/components/ui`. Os textos novos (os rótulos dos atalhos e o `aria-label` da barra) vão para `features/bots/messages.ts`.

## Interação e validação

- **Atalhos do detalhe:** cada um é um link `<a href="#parte">`. O clique evita o salto padrão, rola até a parte (instantâneo com `prefers-reduced-motion`) e chama `focus()` no h2. Funciona pelo Tab e pelo Enter.
- **Formulários:** as validações de hoje (`features/bots/validation.ts`, os campos de pedido de dados e o código do convite) não mudam. O erro fica junto ao campo, ligado por `aria-describedby`, com `aria-invalid` no campo.
- **Controles dirigidos por testes:** continuam nativos, com as classes de `native-controls.ts` (BR2.11).
- **Foco:** nenhum componente usa `outline-none` sem desenhar o próprio anel. Os elementos que só recebem foco por `tabIndex` deixam aparecer o contorno global de `:focus-visible` (BR2.16, lição do D da U1).

## Integração com a API

Sem mudança: as mesmas chamadas, os mesmos tipos gerados do OpenAPI e o mesmo tratamento de erro (C6 e C7 do `contract-summary.md`).

## Testes de componentes da Unit

- **`DetailShortcuts`:** mostra só os atalhos das partes presentes; o Enter num atalho leva o foco ao h2; o `nav` tem nome acessível.
- **`BotList`:** a tabela tem uma linha por bot com os `data-testid` de hoje; o estado vazio e o erro continuam.
- **`BotWizard`:** "Passo N de M" aparece em cada passo, e o foco vai ao h2 ao avançar.
- **`BotDetail`:** todas as partes ficam visíveis sem clique; os diálogos devolvem o foco.
- **`PnlModeBlock` e `SignedValue`:** dois blocos separados, sem total, e sinal com texto.
- **`LegalDocument`:** a coluna de leitura e o índice continuam com os papéis e o foco de hoje.
- **Testes de hoje:** continuam verdes; os ajustes ficam listados no resumo da Unit.
