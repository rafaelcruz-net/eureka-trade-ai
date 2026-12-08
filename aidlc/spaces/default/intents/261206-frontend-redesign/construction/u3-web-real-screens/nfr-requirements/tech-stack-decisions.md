# Decisões de tecnologia — U3 `u3-web-real-screens`

Base: `nfr-requirements-questions.md` (Q1), `construction/u3-web-real-screens/functional-design/` (Q1 a Q3 do desenho) e `aidlc/spaces/default/memory/team.md` (Code Style).

A U3 usa a pilha que a U1 montou, sem pacote novo.

| Tecnologia | Uso na U3 | Mudança |
|---|---|---|
| Tailwind CSS v4 e o `theme.css` | classes das telas do REAL; camada `@layer base` com `@apply` no lugar das regras por elemento do `legacy.css` | o `legacy.css` sai; a camada `legacy` sai da ordem de camadas |
| Componentes de `src/components/ui` da U1 | `Card`, `Table`, `Badge`, `Alert`, `Button` e diálogos base | nenhum componente novo |
| `features/real/money.ts` | formatação dos valores do REAL | nenhuma |
| Abas próprias da `OrdersScreen` | abas de ordens | só classes |
| Jest, Testing Library e Playwright | testes; spec novo `e2e/u3-real-csp` e teste de guarda do CSS antigo | nenhum pacote |

## Não entram

- `@radix-ui/react-tabs` (Q1).
- Qualquer outro pacote de produção.
