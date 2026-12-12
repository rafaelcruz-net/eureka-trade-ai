# Instruções dos testes de segurança — Reestilização v2

Base: os `security-requirements.md` e `security-design.md` das Units, `team.md` (Way of Working: "Segurança na CI", "Integridade da CI"; Testing Posture) e `inception/requirements-analysis/requirements.md` (NFR3, NFR9, NFR10, NFR11).

## Verificações automáticas

| Verificação | Onde roda | Comando |
|---|---|---|
| CSP estrita do web sem violação, no claro, e tema escuro na primeira pintura sem violação | `verify.sh` | specs `csp-radix`, `u3-real-csp` e `theme-first-paint` |
| CSP do admin sem diretiva nova | Jest do admin | `cd apps/admin && npx -y pnpm@10.18.3 exec jest src/middleware.test.ts` |
| Só o script do tema usa `dangerouslySetInnerHTML` | Jest dos dois apps | `jest src/lib/theme/theme-script-guard.test.ts` em cada app |
| Nenhum `style=` nem cor fora do tema | ESLint e Jest | `eslint .` em cada app; guarda de cor solta no Jest |
| Lista fechada de dependências; nenhum SDK Solana | Jest | `jest src/features/real/real-lint.test.ts` em cada app |
| Testes de segurança que leem o código do web | Jest do web | `jest src/features/real/real-lint.test.ts src/features/dashboard/lint-rules.test.ts` e os demais `lint-rules` e `prohibited-terms`; `guest-bundle-test.mjs` no job `frontend` |
| Segredos, SAST e dependências | workflow `security` | Gitleaks, CodeQL (Java e TypeScript), OWASP Dependency-Check e `pnpm audit` |

Rode o Jest sempre pelo `pnpm exec`. Pelo caminho direto, o ESLint dos testes de lint não acha o plugin `react-hooks`.

## Portão

Um achado Crítico ou Alto do `security` bloqueia, e um Médio gera aviso. As exceções ficam em `security/exceptions.yml`. Este intent não acrescentou pacote nem exceção.

## Assumptions & Open Questions

None.
