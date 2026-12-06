# Decisões de tecnologia — U1 `u1-web-foundation`

Base: `ideation/feasibility/feasibility-questions.md` (Q1), `inception/refined-mockups/design-system-mapping.md`, `inception/contract-design/contract-summary.md`, `inception/domain-design/decisions.md` (ADR-001 a ADR-005), `aidlc/spaces/default/codekb/eureka-trader-ai/technology-stack.md` e `aidlc/spaces/default/memory/team.md` (Way of Working, Code Style).

| Tecnologia | Uso | Onde entra | Por quê | Versão |
|---|---|---|---|---|
| Next.js 15.5, React 19.2, TypeScript 5.9 | base de hoje | — | sem mudança | as de hoje |
| Tailwind CSS v4 | classes utilitárias e o mapa do tema (`@theme inline`) | `devDependencies` | escolha do fundador (Q1 da viabilidade); configuração no CSS, sem `tailwind.config.js` | exata, a v4 estável mais recente publicada há mais de 5 dias |
| `@tailwindcss/postcss` | plugin do PostCSS para o Next | `devDependencies` | forma suportada do Tailwind v4 no Next | igual à do `tailwindcss` |
| PostCSS | processamento do CSS | `devDependencies` (já fixado por `pnpm.overrides` em 8.5.28) | exigido pelo plugin | a do override de hoje |
| shadcn/ui | código copiado em `src/components/ui` (não é pacote) | código do app | modelo do shadcn: o código fica no projeto (ADR-001) | o código da versão atual do registro, copiado à mão ou pela CLI sem instalar a CLI no projeto |
| `@radix-ui/react-dialog`, `@radix-ui/react-alert-dialog`, `@radix-ui/react-slot`, `@radix-ui/react-label`, `@radix-ui/react-separator` | primitivas dos componentes usados na U1 (Dialog, AlertDialog, Sheet, Button `asChild`, Label, Separator) | `dependencies` | acessibilidade testada; só os usados (NFR9.3) | exatas |
| `lucide-react` | ícones | `dependencies` | conjunto do shadcn; importação por ícone | exata |
| `clsx`, `tailwind-merge` | helper `cn()` | `dependencies` | padrão do shadcn | exatas |
| `class-variance-authority` | variantes de Button, Badge e Alert | `dependencies` | padrão do shadcn | exata |
| `get-nonce` | registrar o nonce para a trava de rolagem do Radix | `dependencies` (direta) | é o que o Radix consulta (C5); importado pelo `NonceProvider` | a mesma versão que o Radix já resolve no lockfile |
| `next/font` (Inter, JetBrains Mono) | fontes servidas pelo próprio app | do Next | a CSP só aceita `font-src 'self'`; sem servidor de fontes externo | do Next |
| `eslint-plugin-react` (regras `forbid-dom-props`, `forbid-component-props`, `no-danger`) | proibir `style` e HTML cru | já vem com o `eslint-config-next` | sem pacote novo | o de hoje |
| Jest 30 + Testing Library | testes de componentes | — | sem mudança; o `moduleNameMapper` passa a ignorar os imports de CSS | os de hoje |
| Playwright | spec da CSP e specs de hoje | — | sem mudança | o de hoje |

## Não entram

- `sonner` (Toast do shadcn): o "desfazer" continua próprio (Q2 dos mockups refinados).
- `@radix-ui/react-select`, `@radix-ui/react-tooltip`, `@radix-ui/react-tabs`, `@radix-ui/react-dropdown-menu`, `@radix-ui/react-switch`: só entram na Unit que os usar, com a lista fechada e o spec da CSP atualizados.
- Qualquer workspace pnpm ou pacote compartilhado (ADR-001).
