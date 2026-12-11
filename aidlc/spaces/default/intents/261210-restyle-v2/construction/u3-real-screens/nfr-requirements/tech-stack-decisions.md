# Decisões de tecnologia — U3 `u3-real-screens`

Base: `technology-stack.md` da base de conhecimento do código, `inception/contract-design/contract-summary.md`, `construction/u3-real-screens/functional-design/frontend-components.md` e `inception/requirements-analysis/requirements.md`.

Nenhuma tecnologia nova entra. A U3 usa o que o `apps/web` já tem e o que a U1 entregou. Ela não usa as constantes que a U2 acrescentou ao `screen-classes.ts`.

| Área | Escolha | Por quê |
|---|---|---|
| Framework | Next.js do app (App Router), React, TypeScript `strict` | já em uso |
| Estilo | Tailwind CSS v4 com as variáveis do `theme.css` da U1 (`--real`, `--gain`, `--loss` e os pares do selo) | um só arquivo de tema nos dois temas |
| Classes do REAL | `features/real/components/real-classes.ts`, ampliado com o cartão de opção do modo, o trilho das abas e o valor em JetBrains Mono | as telas do REAL não dependem da U2 (fronteira da U3) |
| Componentes | o kit de `src/components/ui` da U1 (`Badge`, `Card`, `Button`, `Input`, `Table`, `Dialog`); o `badge.tsx` perde só os sinônimos | as telas não mudam o contrato do kit além da saída prometida dos sinônimos |
| Selo com sentido de domínio | `OrderStateBadge` em `features/real/components/`, com o mapa de estado para variante | o mapa fica junto do domínio, fora do kit |
| Valores do REAL | `features/real/money.ts`, com uma função de sinal para `bigint` que o `lamportsSign` passa a usar | `bigint` só no `money.ts`; uma só regra de sinal |
| Fontes | as da U1 (`next/font/local`, Plus Jakarta Sans e JetBrains Mono) | sem mudança |
| Testes | Jest com Testing Library; os specs de Playwright de hoje, sem mudança | ferramentas do time |

## Assumptions & Open Questions

None.
