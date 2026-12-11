# Decisões de tecnologia — U4 `u4-admin`

Base: `technology-stack.md` da base de conhecimento do código, `inception/contract-design/contract-summary.md` (C1 a C3), `construction/u4-admin/functional-design/functional-spec.md` e `frontend-components.md` e `inception/requirements-analysis/requirements.md`.

Nenhuma tecnologia nova entra. A U4 usa o que o `apps/admin` já tem e copia o que a U1 entregou no `apps/web`.

| Área | Escolha | Por quê |
|---|---|---|
| Framework | Next.js do app (App Router), React, TypeScript `strict` | já em uso |
| Estilo | Tailwind CSS v4 com o `theme.css` copiado do web e as linhas de grafite `admin_*` | um só arquivo de tema, igual nos dois apps fora da marca (C1) |
| Runtime do tema | cópia de `lib/theme` do web (`theme.ts`, `useTheme.ts`, `ThemeScript.tsx`) e do `ThemeToggle` | contrato C2; sem `next-themes` (NFR9) |
| Componentes | cópia do kit de `src/components/ui` do web, com o selo de seis variantes e a sobreposição do tema | contrato C3; paridade do kit (NFR13) |
| Mapa de estados | funções puras do estado para a variante do selo, com as chaves do tipo gerado da API admin (`lib/api/schema.d.ts`) | o mapa fica junto do domínio, fora do kit; o tipo gerado faz o `tsc` acusar uma chave errada |
| Ícones do menu e do topo | `lucide-react`, já na lista fechada | sem pacote novo; ícones `aria-hidden` |
| Fontes | as da U1 (`next/font/local`, Plus Jakarta Sans e JetBrains Mono), já no layout do admin | sem mudança |
| Testes | Jest com Testing Library; os specs de Playwright de hoje, sem mudança | ferramentas do time |

## Assumptions & Open Questions

None.
