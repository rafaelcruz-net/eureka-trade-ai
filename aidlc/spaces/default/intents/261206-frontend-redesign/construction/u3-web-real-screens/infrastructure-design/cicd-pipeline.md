# CI — U3 `u3-web-real-screens`

Base: `aidlc/spaces/default/memory/team.md` (Way of Working: workflows `ci` e `security`, e só o responsável altera `.github/workflows/`), `construction/u3-web-real-screens/nfr-design/security-design.md`, `infrastructure-specification.md`, `infrastructure-design-questions.md` (Q1) e `scripts/verify.sh`.

Os workflows da CI não mudam.

| Job (de hoje) | O que passa a conferir nesta Unit | Arquivo |
|---|---|---|
| `frontend` (lint, formatação, tipos, Jest com piso de 80%) | teste de guarda do CSS (sem `legacy.css`, `globals.css` só com `@import`, camadas e `@apply`, sem classe antiga); testes das telas do REAL; ESLint sem `style` | `apps/web/src/**/*.test.ts(x)` |
| `contract` | `check:api` sem mudança | sem mudança |
| `smoke` e `e2e` (`bash scripts/verify.sh`) | o build da imagem `web` sem o `legacy.css`, os specs de hoje sem mudança e o spec novo `e2e/u3-real-csp` | `scripts/verify.sh` (linha do responsável) |
| `security` | sem pacote novo | sem mudança |

## Passos do responsável

1. Acrescentar `e2e/u3-real-csp` no `scripts/verify.sh`, logo depois de `e2e/real-v2-exits`, quando a geração de código pedir.
2. Acrescentar também `e2e/u4-admin-width`, logo depois de `e2e/u8-admin-feedback`, se ainda não tiver acrescentado (pendência da U4). Na mesma edição, conferir se todo diretório de `apps/web/e2e/` consta na lista. Hoje também falta `e2e/zz-admin-default-filter`, registrado como pendência separada do responsável: ele muda a conta do smoke e por isso vai no fim.
3. Pedir o commit da Unit. O commit só é pedido depois de as linhas constarem no `verify.sh`, e o ponto de controle confere no log do `smoke` que o spec rodou.

## Regra do ponto de controle

- **Comando:** `bash scripts/verify-checkpoint.sh`. Se a máquina não aguentar, vale o run verde do `ci` do mesmo commit.
- **Commit verde:** `ci` e `security` precisam estar verdes no commit.
- **Falha de infraestrutura:** um download que falha é repetido só no job que falhou.
- **Teste instável:** é registrado como defeito, nunca ignorado em silêncio.
