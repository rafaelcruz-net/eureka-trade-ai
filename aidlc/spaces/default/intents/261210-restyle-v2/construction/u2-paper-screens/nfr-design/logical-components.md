# Componentes lógicos — U2 `u2-paper-screens`

Base: `construction/u2-paper-screens/nfr-requirements/performance-requirements.md`, `security-requirements.md` e `tech-stack-decisions.md`, `construction/u2-paper-screens/functional-design/functional-spec.md` e `frontend-components.md`, `inception/contract-design/contract-summary.md` (C1 a C3), `performance-design.md` e `security-design.md`.

A U2 não cria serviço, fila, banco nem infraestrutura. Os componentes lógicos são partes do `apps/web`, no mesmo processo Next.js de hoje.

| Componente lógico | Onde | Falha possível | Alcance da falha | Isolamento |
|---|---|---|---|---|
| Telas dos bots | `features/bots/` (W4 a W7) | marcação lida por spec muda | specs dos bots no `verify.sh` | specs sem mudança; Jest dos componentes |
| `BotStateBadge` | `features/bots/BotStateBadge.tsx` | estado sem variante; `data-testid` perdido | o estado do bot na lista e no detalhe | mapa tipado por estado; teste por estado |
| Telas do resultado | `features/pnl/` (W8) | soma entre modos; valor do REAL fora do `money.ts` | o resultado | um `Card` por `PnlModeBlock`; `real-lint.test.ts` |
| Conta e pedidos | `features/account/`, `features/data-requests/` (W9) | estado do pedido sem variante | a conta | `DataRequestStatusBadge` com mapa tipado e teste |
| Telas sem sessão | `features/auth/InviteScreen`, `features/reacceptance/`, `features/legal/` (W10 a W14) | texto legal mudado; cabeçalho sem o botão | entrada e documentos | texto do catálogo intocado; testes do botão no cabeçalho |
| Guarda dos sinônimos | `src/features/badge-variants.test.ts` | variante antiga volta | o sentido das cores | o teste falha no Jest |

## Recursos compartilhados

- O tema, o kit, o `Badge` e a moldura da U1 (C1 a C3): usados sem mudança.
- `screen-classes.ts`: o `unknownValueClasses` de hoje deixa de ser usado nas telas da U2, que passam ao selo neutro. A constante só sai se nenhuma outra tela a usar.
- O catálogo de textos (`messages.ts` de cada feature): sem texto novo, porque os selos usam os textos de hoje.

## Fronteira com as Units seguintes

- A U3 cuida das pastas do REAL e do `OrderStateBadge`, e tira os sinônimos do selo quando eles deixarem de ser usados.
- A U5 cuida dos gráficos do canvas.

## Assumptions & Open Questions

None.
