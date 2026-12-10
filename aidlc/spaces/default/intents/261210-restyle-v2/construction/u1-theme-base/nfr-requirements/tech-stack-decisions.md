# Decisões de tecnologia — U1 `u1-theme-base`

Base: `technology-stack.md` da base de conhecimento do código, `inception/practices-discovery/team-practices.md` (Code Style), `inception/contract-design/contract-summary.md` (C1 a C3), `construction/u1-theme-base/functional-design/frontend-components.md`, `inception/requirements-analysis/requirements.md` e `nfr-requirements-questions.md` (Q1 a Q3).

Nenhuma tecnologia nova entra. A U1 usa o que o `apps/web` já tem.

| Área | Escolha | Por quê |
|---|---|---|
| Framework | Next.js do app (App Router), React, TypeScript `strict` | já em uso |
| Estilo | Tailwind CSS v4 por `@tailwindcss/postcss`, tema no `src/app/theme.css` com `@theme` e `@custom-variant dark (&:where(.dark, .dark *))` | prática afirmada; a classe `dark` é o padrão do shadcn/ui (C1) |
| Componentes | cópia do shadcn/ui em `src/components/ui`, Radix, `class-variance-authority`, `clsx`, `tailwind-merge`, `lucide-react` (ícone `Moon`) | já na lista fechada de pacotes |
| Fontes | `next/font/google` com `Plus_Jakarta_Sans` e `JetBrains_Mono`, servidas pelo app | a CSP só aceita fonte do próprio site |
| Tema | módulo próprio em `src/lib/theme/` (`theme.ts`, `useTheme.ts`, `ThemeScript.tsx`) com `localStorage` | sem `next-themes` (C-05); um só dono da escolha (ADR-001) |
| Testes | Jest com Testing Library; Playwright para o spec novo de primeira pintura e CSP | ferramentas do time |

## Valores de cor ajustados (Q1)

| Variável | Canvas | Novo | Motivo |
|---|---|---|---|
| `--input` (claro) | `#D5D9E2` | `#868C9C` | 3,36:1 contra `#FFFFFF`, 3,14:1 contra `#F6F7F9`, 3,03:1 contra `#F1F3F7` |
| `--input` (escuro) | `#33363D` | `#666C7A` | 3,47:1 contra `#141519`, 3,74:1 contra `#0A0B0D`, 3,10:1 contra `#1E2025` |

A borda dos cartões (`--border`) fica como no canvas. A troca entra na lista do fundador no resumo da Unit.

## Ponto para o desenho não funcional

O `theme.test.ts` do web compara hoje o `theme.css` dos dois apps. Se a U1 mudar só o web, essa comparação falha até a U4. O desenho não funcional decide como a U1 mantém o teste verde sem afrouxá-lo.

## Assumptions & Open Questions

None.
