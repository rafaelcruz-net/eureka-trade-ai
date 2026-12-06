# CI — U1 `u1-web-foundation`

Base: `aidlc/spaces/default/memory/team.md` (Way of Working: workflows `ci` e `security`, só o responsável altera `.github/workflows/`), `construction/u1-web-foundation/nfr-design/security-design.md`, `infrastructure-specification.md` e `scripts/verify.sh`.

Os workflows da CI não mudam: só o responsável altera `.github/workflows/`. O que muda é o que os jobs de hoje passam a conferir, porque os testes e as regras novas vivem dentro do `apps/web`.

| Job (de hoje) | O que passa a conferir nesta Unit | Arquivo |
|---|---|---|
| `frontend` (lint, formatação, tipos, Jest com piso de 80%) | ESLint sem `style` (`react/forbid-dom-props`, `react/forbid-component-props`) e sem HTML cru (`react/no-danger`), com amostras que provam que as regras disparam; teste do `buildCsp`; teste do `NonceProvider`; teste de contraste e de paridade do `theme.css`; lista fechada de dependências; os componentes copiados contando na cobertura | `apps/web/eslint.config.mjs`, `apps/web/src/**/*.test.ts(x)` |
| `contract` | `check:api` sem mudança (tipos ainda gerados do OpenAPI) | sem mudança |
| `smoke` e `e2e` (`bash scripts/verify.sh`) | os specs de hoje sem mudança e, depois que o responsável o acrescentar, o spec novo da CSP | `scripts/verify.sh` (linha do responsável) |
| `security` (Gitleaks, CodeQL, `pnpm audit`) | os pacotes novos passam pelo `pnpm audit`; achado Crítico ou Alto bloqueia | sem mudança |

## Passos do responsável

1. Acrescentar o spec novo da CSP ao `scripts/verify.sh`, porque as linhas de specs são dele.
2. Pedir o commit da Unit. Ele entra direto em `main`.

## Regra do ponto de controle

- **Comando:** `bash scripts/verify-checkpoint.sh`.
- **Commit verde:** a CI (`ci` e `security`) precisa estar verde no commit.
- **Falha de infraestrutura:** um 429 do Maven Central na CI é tratado assim; repete-se só o job que falhou.
