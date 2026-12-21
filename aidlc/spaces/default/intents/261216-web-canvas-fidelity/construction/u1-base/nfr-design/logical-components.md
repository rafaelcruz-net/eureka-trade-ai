# Componentes lógicos da U1 (u1-base)

Entradas: `construction/u1-base/nfr-requirements/security-requirements.md`, `performance-requirements.md` e `tech-stack-decisions.md`; `construction/u1-base/functional-design/frontend-components.md`.

| Componente | Onde | Fronteira de falha | Alcance de uma mudança errada | Isolamento |
|---|---|---|---|---|
| Tema | `apps/web/src/app/theme.css` (e a linha igual no admin) | build do CSS | todas as telas do app; o admin só se uma variável dele mudar de valor | teste de paridade do tema; teste de contraste |
| Base | `apps/web/src/app/globals.css` | build do CSS | todas as telas do app | teste de estilos; inventário antes da remoção; run completo do `captures` |
| Kit compartilhado | `apps/web/src/components/ui` e `apps/admin/src/components/ui` | — | não muda nesta Unit | paridade byte a byte |
| Kit do canvas | `apps/web/src/components/ui/canvas/` | build do app | telas do app que o usam | lista fechada na paridade do admin; Jest com piso de 80%; ESLint |
| Fontes | `apps/web/src/app/fonts` e a cópia no admin | build do app | texto do app | `font-guard.test.ts` |
| Moldura | `apps/web/src/components/shell` | renderização | todas as telas com login | testes da moldura; specs que leem os `data-testid` |
| Entrada | `apps/web/src/features/auth` | renderização | a tela `/entrar` | testes da entrada; spec da fatia |
| Suíte do captures | `apps/web/e2e-captures` | run manual no Actions | só a evidência visual | não roda no `verify.sh`; filtro falha cedo com nome inexistente |

Nenhum recurso compartilhado de servidor, banco ou rede muda nesta Unit.

## Assumptions & Open Questions

None.
