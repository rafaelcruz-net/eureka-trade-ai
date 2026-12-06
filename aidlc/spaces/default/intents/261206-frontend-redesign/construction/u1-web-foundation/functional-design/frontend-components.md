# Componentes de frontend — U1 `u1-web-foundation`

Base: `functional-spec.md`, `rules.md`, `inception/contract-design/contract-summary.md` (C1 a C5), `inception/refined-mockups/design-system-mapping.md`, `interaction-spec.md` e `mockups.md`.

## Hierarquia

```
RootLayout (server)                      apps/web/src/app/layout.tsx
└─ NonceProvider (client)  [novo]         lê x-nonce no layout; setNonce + useNonce
   └─ ApiProvider > SessionProvider > LiveChannelProvider   (hoje)
      ├─ DesktopOnlyNotice                (hoje, visual novo: Alert)
      └─ AppShell                         (hoje, visual novo)
         ├─ SkipLink                      (hoje)
         ├─ Sidebar  [novo layout]        Logo + PrimaryNav + links Termos/Privacidade
         ├─ TopBar   [novo layout]        MenuButton(Sheet) + Badge Simulado + WalletBadge (sem menu)
         ├─ NoticesRegion                 (hoje, Alert)
         ├─ main#conteudo
         │   ├─ LoginScreen               W1
         │   ├─ DashboardScreen           W2  (Card x2, Table, lista ao vivo, PauseButton)
         │   └─ ScannerScreen             W3  (DataSourceNotice em Alert, filtros nativos, ScannerTable, AssessmentPanel)
         └─ SiteFooter + FeedbackButton   (hoje, visual novo; FeedbackDialog sobre o Dialog base)
```

## Componentes novos ou reescritos

| Componente | Onde | Props / estado | Regras |
|---|---|---|---|
| `NonceProvider` | `src/lib/csp/NonceProvider.tsx` | `nonce: string \| null`; contexto com o nonce; efeito único `setNonce` | BR1.19 |
| `useNonce()` | o mesmo arquivo | devolve `string \| undefined` | BR1.19 |
| `src/components/ui/*` | `button`, `card`, `table`, `badge`, `alert`, `skeleton`, `sheet`, `dialog`, `alert-dialog`, `input`, `label`, `separator`; `tabs` só quando a U2 os usar; `select` e `tooltip` do Radix só quando a primeira tela os usar, junto com a ampliação do spec da CSP | interfaces do C2 | BR1.7, BR1.20 |
| `src/lib/utils.ts` (`cn`) | `clsx` + `tailwind-merge` | — | BR1.7 |
| `nativeControlClasses` | `src/components/ui/native-controls.ts` | classes para `select`, `checkbox` e `radio` nativos | BR1.8 |
| `Dialog` (base do web) | `src/features/bots/Dialog.tsx` | props de hoje (C3); Radix por dentro | BR1.21 |
| `ModalDialog` | `src/features/real/components/ModalDialog.tsx` | props de hoje, com `role` (C3) | BR1.21 |
| `AppShell`, `PrimaryNav`, `TopBar` | `src/components/shell/` | `current: ShellSection` (C4); `NAV_ITEMS` sem mudança | BR1.11 a BR1.14 |
| `Logo` | `src/components/shell/Logo.tsx` | sem props | BR1.5 |
| `Select` do Radix (fora da U1) | `src/components/ui/select.tsx`, quando uma Unit o trouxer | `SelectContent` lê `useNonce()` e passa `nonce` ao viewport | BR1.19 |

## Interação e validação

- **Formulários desta Unit:** só os filtros do scanner, com a validação de hoje (`features/scanner/filters.ts`). Os campos continuam `<select>` e `<input>` nativos com as classes do tema, e os erros ficam ligados por `aria-describedby`.
- **Botões das carteiras na tela de entrar:** usam o `Button` `outline` e mantêm os estados de hoje (conectando, erro).
- **Coluna de cobertura:** continua como hoje, com o texto, o `title` do cabeçalho e o `data-testid`. Nenhum ícone ou Tooltip novo.
- **Dica da célula:** continua própria (BR1.9).
- **Estados de carregando, erro e vazio:** os de hoje, listados por tela na seção 2 do `functional-spec.md` (BR1.18).

## Integração com a API

Nenhuma integração nova. As telas W1 a W3 usam os clientes de hoje, gerados do OpenAPI (C7).

## Testes de componentes da Unit

- **`NonceProvider`:** chama `setNonce` uma vez com o nonce presente, nenhuma vez com `null`, e `useNonce()` devolve o valor.
- **`theme.css`:** teste de contraste (BR1.2) e teste de paridade com o `it.todo` "liga na U4" (BR1.3).
- **`Button`, `Input` e controles nativos:** as classes do anel de foco estão presentes (AX-3).
- **Diálogos base:** os testes de hoje continuam verdes (foco preso e devolvido).
- **`AppShell`:** `aria-current`, item REAL condicional e `Sheet` abaixo de 1280 px.
- **`real-lint.test.ts`:** lista fechada atualizada (BR1.10).
