# Componentes lógicos — U1 `u1-theme-base`

Base: `construction/u1-theme-base/nfr-requirements/performance-requirements.md`, `security-requirements.md` e `tech-stack-decisions.md`, `construction/u1-theme-base/functional-design/functional-spec.md` e `frontend-components.md`, `inception/contract-design/contract-summary.md` (C1 a C3), `performance-design.md`, `security-design.md` e `nfr-design-questions.md` (Q1).

A U1 não cria serviço, fila, banco nem infraestrutura. Os componentes lógicos são partes do `apps/web` (e o `theme.css` do admin), todas no mesmo processo Next.js de hoje.

| Componente lógico | Onde | Falha possível | Alcance da falha | Isolamento |
|---|---|---|---|---|
| Arquivo de tema (ThemeTokens) | `apps/web/src/app/theme.css`; cópia em `apps/admin/src/app/theme.css` | cor reprovada no contraste; variável faltando numa paleta | todas as telas do app | testes de contraste e de paridade barram no Jest antes do commit |
| Script do tema (ThemeScript) | `apps/web/src/lib/theme/ThemeScript.tsx` | bloqueado pela CSP; armazenamento bloqueado | só a primeira pintura: a página fica clara | `try/catch` e nonce; spec de primeira pintura e CSP |
| Módulo do tema (`theme.ts`, `useTheme`) | `apps/web/src/lib/theme/` | gravação falha | a escolha não é lembrada; a troca vale na página atual | falha engolida, sem erro na tela |
| Botão (ThemeToggle) | `apps/web/src/components/shell/` | — | o botão | teste Jest de `aria-pressed` |
| Kit (UiKit) | `apps/web/src/components/ui/` | variante sem par no tema | telas que usam o selo | variantes antigas como sinônimos até as Units seguintes |
| Moldura e telas W1 a W3 | `components/shell`, `features/auth`, `features/dashboard`, `features/scanner` | estrutura mudada | specs do `verify.sh` | specs sem mudança e capturas |

## Recursos compartilhados

- `theme.css` do web e do admin: ficam iguais byte a byte na U1, e o teste de paridade de hoje fica como está (Q1). A cor grafite do admin entra na U4, junto com a mudança do teste para aceitar só as linhas de marca.
- `layout.tsx`, `jest.setup.ts` e `theme.test.ts` do admin: só a troca da Inter pela Plus Jakarta Sans, para o `theme.css` igual funcionar no admin.
- `lib/i18n/messages.ts` do web: recebe o texto "Tema escuro".
- `eslint.config.mjs` do web: recebe o bloco da exceção, no fim.
- `jest.setup.ts` do web: o mock de fontes passa a conhecer `Plus_Jakarta_Sans`.

## Fronteira com as Units seguintes

A U2, a U3 e a U5 usam esses componentes sem mudá-los. A U4 leva ao admin o script, o botão e o kit, que a U1 não toca no admin.

## Assumptions & Open Questions

None.
