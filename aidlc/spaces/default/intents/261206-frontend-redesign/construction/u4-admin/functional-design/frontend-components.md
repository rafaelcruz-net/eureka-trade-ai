# Componentes de frontend — U4 `u4-admin`

Base: `functional-spec.md`, `rules.md` (BR4.1 a BR4.20) e os componentes do web da U1 (`apps/web/src/components/ui`), que o admin copia.

## Hierarquia

```
RootLayout (admin: next/font Inter e JetBrains Mono, link admin-skip-to-content)
├── AdminSessionProvider
│   └── AdminShell
│       ├── estados: carregando · AdminSignIn · RestrictedAccess
│       └── AdminLayout (moldura nova)
│           ├── barra lateral (xl) / botão de menu + Sheet (< xl) → navegação admin-nav-*
│           ├── topo: admin-app-name ("MemeTrade Admin") + "Administração" + admin-no-personal-data + carteira + admin-sign-out
│           ├── SiteFooter (links legais), no fim
│           ├── KillSwitchBanner (Alert)
│           └── telas A1 a A15
└── LegalPage (A16, A17, fora do AdminShell)
```

## Componentes novos ou reescritos

| Componente | Novo ou reescrito | Propriedades e estado | Regras |
|---|---|---|---|
| `src/app/theme.css` | cópia do web | — | BR4.1 |
| `src/components/ui/*` | cópia do web (só os usados: `button`, `badge`, `alert`, `card`, `table`, `skeleton`, `sheet`, `dialog`, `alert-dialog`, `input`, `label`, `separator`, `native-controls.ts`) | iguais aos do web | BR4.3 |
| `src/lib/utils.ts` | cópia do web | `cn()` | BR4.3 |
| `AdminLayout` | reescrito | barra lateral, `Sheet`, topo; mesmos `data-testid` | BR4.7 |
| `components/Dialog.tsx` | reescrito | Radix `Dialog` por dentro; mesmas propriedades | BR4.9 |
| `AdminActionDialog` | reescrito | Radix `AlertDialog` por dentro; mesmas propriedades | BR4.9 |
| `TableScroll` | reescrito | classes do tema, `relative` | BR4.10 |
| telas A1 a A17 | reescritas (visual) | sem estado novo | BR4.10 a BR4.15 |

Os textos novos (por exemplo "Administração" no topo e "Menu") vão para `src/lib/i18n/messages.ts` do admin, nunca para `src/components/ui`.

## Interação e validação

- **Diálogos:** foco inicial, foco preso e devolução do foco como hoje, agora pelo Radix. O admin não precisa de nonce, porque a CSP dele aceita estilo inline.
- **Formulários:** convite, pedido por e-mail, filtro padrão, restauração e ações do REAL mantêm as validações de hoje. O erro fica junto ao campo, com `aria-describedby` e `aria-invalid`.
- **Controles dirigidos por testes:** continuam nativos, com as classes de `native-controls.ts` (`issue-invite-tenant`, `admin-real-network` e os outros).
- **Foco:** nenhum `outline-none` sem anel visível.

## Integração com a API

Sem mudança: as mesmas chamadas e os tipos gerados do `openapi-admin.yaml` (`check:api`).

## Testes de componentes da Unit

- **Moldura:** `aria-current`, `Sheet` abaixo de 1280 px com o foco devolvido, topo com "Administração", nenhum aviso de computador.
- **Diálogos:** foco inicial, Esc, devolução do foco, papéis `dialog` e `alertdialog`.
- **Componentes copiados:** os mesmos testes do web, copiados (de 5 a 8 por componente).
- **Tema:** paridade ligada nos dois apps e contraste lido do `theme.css`.
- **Lista fechada:** o `real-lint.test.ts` do admin com os pacotes novos e as amostras do ESLint.
- **`SystemStatusPage`:** o atributo `data-state` continua conferido.
- **Testes de hoje:** continuam verdes; os ajustes ficam listados no resumo da Unit.
