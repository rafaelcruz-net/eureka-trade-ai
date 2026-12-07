# CI — U4 `u4-admin`

Base: `aidlc/spaces/default/memory/team.md` (Way of Working: workflows `ci` e `security`, e só o responsável altera `.github/workflows/`), `construction/u4-admin/nfr-design/security-design.md`, `infrastructure-specification.md`, `infrastructure-design-questions.md` (Q1) e `scripts/verify.sh`.

Os workflows da CI não mudam. O que muda é o que os jobs de hoje passam a conferir, porque os testes novos vivem dentro do `apps/admin` e do `apps/web/e2e`.

| Job (de hoje) | O que passa a conferir nesta Unit | Arquivo |
|---|---|---|
| `admin` (lint, formatação, tipos, Jest com piso de 80%, `check:api`) | ESLint sem `style` e sem HTML cru; lista fechada nova; testes copiados dos componentes; contraste e paridade do tema; moldura, diálogos e `data-state`; teste das durações | `apps/admin/eslint.config.mjs`, `apps/admin/src/**/*.test.ts(x)` |
| `frontend` | o caso de paridade do tema no web deixa de ser `it.todo` | `apps/web/src/app/theme.test.ts` |
| `smoke` e `e2e` (`bash scripts/verify.sh`) | o build da imagem do admin (Tailwind pelo PostCSS e download das fontes, que o job `admin` não roda, porque ele não faz `pnpm build`), os specs de hoje sem mudança e o spec novo `e2e/u4-admin-width` | `scripts/verify.sh` (linha do responsável) |
| `security` (Gitleaks, CodeQL, `pnpm audit`) | os pacotes novos do admin passam pelo `pnpm audit` | sem mudança |

## Passos do responsável

1. Acrescentar `e2e/u4-admin-width` no `scripts/verify.sh`, logo depois de `e2e/u8-admin-feedback`, quando a geração de código pedir.
2. Pedir o commit da Unit, que entra direto em `main`. O commit só é pedido depois de a linha constar no `verify.sh`, e o ponto de controle confere no log do `smoke` que o spec rodou.

## Regra do ponto de controle

- **Comando:** `bash scripts/verify-checkpoint.sh`. Se a máquina não aguentar, vale o run verde do `ci` do mesmo commit.
- **Commit verde:** `ci` e `security` precisam estar verdes no commit.
- **Falha de infraestrutura:** um download do Maven que falha é repetido só no job que falhou.
- **Teste instável:** é registrado como defeito, nunca ignorado em silêncio.
