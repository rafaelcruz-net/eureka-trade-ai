# Decisões de tecnologia — U2 `u2-paper-screens`

Base: `technology-stack.md` da base de conhecimento do código, `inception/contract-design/contract-summary.md` (C1 a C3), `construction/u2-paper-screens/functional-design/frontend-components.md` e `inception/requirements-analysis/requirements.md`.

Nenhuma tecnologia nova entra. A U2 usa o que o `apps/web` já tem e o que a U1 entregou.

| Área | Escolha | Por quê |
|---|---|---|
| Framework | Next.js do app (App Router), React, TypeScript `strict` | já em uso |
| Estilo | Tailwind CSS v4 com as variáveis do `theme.css` da U1 (C1) | um só arquivo de tema nos dois temas |
| Componentes | o kit de `src/components/ui` da U1 (`Badge` de seis variantes, `Card`, `Button`, `Input`, `Table`, `Dialog`) como está (C3) | as telas não mudam o contrato do kit |
| Selos com sentido de domínio | `BotStateBadge` em `features/bots/` e `DataRequestStatusBadge` em `features/data-requests/`, sobre o `Badge` | o mapa de estado para variante fica junto do domínio, fora do kit |
| Fontes | as da U1 (`next/font/local`, Plus Jakarta Sans e JetBrains Mono) | sem mudança |
| Testes | Jest com Testing Library; os specs de Playwright de hoje, sem mudança | ferramentas do time |

## Assumptions & Open Questions

None.
