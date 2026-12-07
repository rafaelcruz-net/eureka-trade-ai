# CI — U2 `u2-web-paper-screens`

Base: `aidlc/spaces/default/memory/team.md` (Way of Working: workflows `ci` e `security`, e só o responsável altera `.github/workflows/`), `construction/u2-web-paper-screens/nfr-design/security-design.md`, `infrastructure-specification.md`, `infrastructure-design-questions.md` (Q1) e `scripts/verify.sh`.

Os workflows da CI não mudam. O que muda é o que os jobs de hoje passam a conferir, porque os testes novos vivem dentro do `apps/web`.

| Job (de hoje) | O que passa a conferir nesta Unit | Arquivo |
|---|---|---|
| `frontend` (lint, formatação, tipos, Jest com piso de 80%) | testes do `DetailShortcuts`, das telas reescritas e o teste que recusa classes `duration-` acima de 200; ESLint sem `style` nas telas da U2; lista fechada de dependências sem mudança | `apps/web/src/**/*.test.ts(x)`, `apps/web/eslint.config.mjs` |
| `contract` | `check:api` sem mudança | sem mudança |
| `smoke` e `e2e` (`bash scripts/verify.sh`) | os specs de hoje sem mudança e o spec novo `e2e/zz-u2-screen-width`, no fim da lista (Q1) | `scripts/verify.sh` (linha do responsável) |
| `security` (Gitleaks, CodeQL, `pnpm audit`) | sem pacote novo | sem mudança |

## Passos do responsável

1. Acrescentar `e2e/zz-u2-screen-width` no fim da lista de specs do `scripts/verify.sh`, depois de `e2e/zz-real-close-delete`, quando a geração de código pedir.
2. Pedir o commit da Unit, que entra direto em `main`. O commit só é pedido depois de a linha constar no `verify.sh`, e o ponto de controle confere no log do job `smoke` que o `zz-u2-screen-width` rodou.

## Regra do ponto de controle

- **Comando:** `bash scripts/verify-checkpoint.sh`.
- **Commit verde:** a CI (`ci` e `security`) precisa estar verde no commit.
- **Falha de infraestrutura:** um 429 do Maven Central na CI é tratado assim, e repete-se só o job que falhou.
- **Teste instável:** um caso instável, como o D-U1-1, é registrado como defeito e nunca ignorado em silêncio.
