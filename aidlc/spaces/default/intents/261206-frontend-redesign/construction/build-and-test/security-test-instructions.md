# Instruções de testes de segurança — intent `261206-frontend-redesign`

Data: 2026-12-08. Commit de referência: `43aa917`.

As quatro Units têm requisitos de segurança (`nfr-requirements/security-requirements.md`). A superfície do intent é o navegador: CSP estrita do `apps/web`, injeção por texto da API, cadeia de suprimentos (pacotes novos de interface) e a preservação dos controles do REAL na tela (saque sempre disponível, valores formatados só por `money.ts`, PAPER e REAL nunca somados).

## 1. Controles e testes

| Ameaça | IDs | Teste automático | Onde roda |
|---|---|---|---|
| CSP afrouxada | U1 NFR3.1; U2 NFR3.8; U3 NFR3.12 | `src/middleware.test.ts` fixa a política (`style-src 'self' 'nonce-…'`, sem `'unsafe-inline'`; `'unsafe-eval'` só em desenvolvimento, como antes) | Jest (`frontend`) |
| `<style>` do Radix sem nonce | U1 NFR3.2, NFR3.3, NFR3.6; U3 NFR3.11 | `NonceProvider.test.tsx`; specs `csp-radix` e `u3-real-csp` falham em qualquer `securitypolicyviolation` | Jest e `verify.sh` |
| Estilo inline ou HTML cru | U1 NFR3.4, NFR3.5; U2 NFR3.7; U4 NFR3.9 | ESLint com `react/forbid-dom-props`, `react/forbid-component-props` (`style`) e `react/no-danger` em erro nos dois apps; amostras no `real-lint.test.ts` provam que cada regra dispara; `zz-u2-screen-width` confere que o HTML do servidor não tem atributo `style` | CI (`frontend`, `admin`) |
| CSP do admin | U4 NFR3.10 | `buildCsp` do admin sem mudança (mantém `'unsafe-inline'` em estilo pela limitação aceita R-07) | Jest (`admin`) |
| Pacote novo, SDK Solana ou biblioteca de transação | U1 NFR4.1 a NFR4.4; U2 NFR4.6; U3 NFR4.11; U4 NFR4.7 a NFR4.9 | `features/real/real-lint.test.ts` nos dois apps: lista fechada das `dependencies` pelo nome exato, `devDependencies` exatas, versões do admin iguais às do web, SDK Solana recusado | Jest; `pnpm install --frozen-lockfile` e `pnpm audit` na CI |
| Segredo no navegador | U1 NFR4.5; U4 NFR4.10 | Gitleaks no `.githooks/pre-commit` e no workflow `security`; nenhum `NEXT_PUBLIC_*` novo | `security` |
| Controles do REAL na tela | U3 NFR10.5, NFR5.3; U2 NFR10.2 | `real-look.test.tsx` (saque visível e habilitado com o kill switch; avisos com ícone e texto), testes do P&L, `real-ops`, `real-ui`, `zz-paper-real-unico` | Jest e `verify.sh` |
| Pacote do convidado com rota administrativa | — (teste de hoje) | `scripts/guest-bundle-test.mjs` no build da imagem do web | `smoke`, `e2e` |
| Termos proibidos e texto fora do catálogo | — (teste de hoje; Code Style "Componentes copiados sem texto próprio") | `src/content/prohibited-terms.test.ts`, `lint-rules.test.ts` | Jest |
| Vulnerabilidades conhecidas e SAST | regra do `team.md` (Segurança na CI) | workflow `security`: Gitleaks, CodeQL (Java e TypeScript), OWASP Dependency-Check, `pnpm audit` nos dois apps; Crítico ou Alto bloqueia | `security` em todo push |

## 2. Como rodar

```bash
corepack pnpm@10.18.3 --dir apps/web exec jest src/middleware.test.ts src/lib/csp src/features/real/real-lint.test.ts src/content/prohibited-terms.test.ts src/features/real/real-look.test.tsx
corepack pnpm@10.18.3 --dir apps/admin exec jest src/features/real/real-lint.test.ts src/middleware.test.ts
corepack pnpm@10.18.3 --dir apps/web exec eslint .
corepack pnpm@10.18.3 --dir apps/admin exec eslint .
corepack pnpm@10.18.3 --dir apps/web audit --prod
corepack pnpm@10.18.3 --dir apps/admin audit --prod
```

No navegador (ambiente do `verify.sh` de pé): `e2e/csp-radix` e `e2e/u3-real-csp`. O workflow `security` roda sozinho em todo push para `main`.

## 3. Fora do escopo deste intent

- DAST, varredura de imagens e SBOM por release continuam candidatos (`team.md`, Deployment, G1) e não bloqueiam este intent.
- Teste de autenticação, isolamento entre contas e idempotência: o intent não toca a API; os testes de hoje continuam verdes no `backend` do mesmo run.

## 4. Dados de teste

Nenhuma carteira, mint, chave ou dado pessoal real. As amostras do `real-lint.test.ts` passam código ao ESLint por stdin; os specs usam a carteira do smoke gerada no código de teste.

## 5. Resultado nesta etapa

Jest e ESLint dos dois apps verdes localmente; `security` run 47966412389 do `43aa917` com `secrets`, `sast (java-kotlin)`, `sast (javascript-typescript)` e `dependencies` em `success`; os specs de CSP verdes no `ci` 47966412347. Detalhes no `test-results.md`.
