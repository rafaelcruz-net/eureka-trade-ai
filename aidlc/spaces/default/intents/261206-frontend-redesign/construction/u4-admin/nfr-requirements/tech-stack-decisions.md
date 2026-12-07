# Decisões de tecnologia — U4 `u4-admin`

Base: `construction/u4-admin/nfr-requirements/nfr-requirements-questions.md` (Q1), `construction/u4-admin/functional-design/` (Q1 e Q2 do desenho), `inception/domain-design/decisions.md` (ADR-001: cópia por app, sem pacote compartilhado) e `aidlc/spaces/default/memory/team.md` (Code Style).

| Tecnologia | Uso no admin | Onde entra | Versão |
|---|---|---|---|
| Tailwind CSS v4 e `@tailwindcss/postcss` | classes e o mapa do tema | `devDependencies` do admin, com `postcss.config.mjs` | as mesmas do web |
| `theme.css` | tema único | cópia do web | igual byte a byte |
| shadcn/ui | componentes usados, copiados em `src/components/ui` | código do app | o mesmo código do web |
| `@radix-ui/react-dialog`, `-alert-dialog`, `-slot`, `-label`, `-separator` | diálogos, `Sheet`, `Button asChild`, `Label`, `Separator` | `dependencies` | as mesmas do web |
| `lucide-react`, `clsx`, `tailwind-merge`, `class-variance-authority` | ícones, `cn()` e variantes | `dependencies` | as mesmas do web |
| `next/font` (Inter, JetBrains Mono) | fontes servidas pelo próprio admin | do Next | do Next |
| `eslint-plugin-react` | proibir `style` e HTML cru | já vem com o `eslint-config-next` | o de hoje |
| Jest, Testing Library e Playwright | testes | sem mudança | os de hoje |

## Não entram

- `get-nonce` como dependência direta: a CSP do admin aceita estilo inline (Q1).
- `@radix-ui/react-tabs`, `-select`, `-tooltip`, `-dropdown-menu`, `-switch` e `sonner`.
- Workspace pnpm ou pacote compartilhado entre os dois apps (ADR-001).
