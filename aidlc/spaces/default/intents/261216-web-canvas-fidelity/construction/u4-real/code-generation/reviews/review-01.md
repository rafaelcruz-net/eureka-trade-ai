## Review

**Verdict:** READY
**Reviewer:** aidlc-architecture-reviewer-agent
**Date:** 2026-12-18T00:25:31Z
**Iteration:** 1
**Verdict Dictated:** no

### Findings

| ID | Severity | Location | Finding | Required action | Status |
|---|---|---|---|---|---|
| R-01 | Minor | aidlc/spaces/default/intents/261216-web-canvas-fidelity/construction/u4-real/code-generation/unit-test-instructions.md > "Comandos desta Unit" | Os comandos gravados (`npx --no-install --prefix apps/web jest --config apps/web/jest.config.ts ...`) falham antes do primeiro teste: o `next/jest` não acha o `package.json`. O próprio `code-summary.md` registra isso e usa a forma `cd apps/web && npx --no-install jest src/features/real`, que eu rodei e passou. A instrução de teste entregue continua com a forma que não funciona. | Trocar os comandos do arquivo pela forma que funciona (rodar de dentro de `apps/web` e `apps/admin`), como o resumo da Unit já registra. | New |
| R-02 | Minor | aidlc/spaces/default/intents/261216-web-canvas-fidelity/construction/u4-real/code-generation/unit-test-instructions.md > tabela "Testes previstos", linha "Depósito e saque" | O texto diz "uma coluna abaixo de 768 px e duas a partir dela", mas a implementação usa container query no cartão (`@container` com `@sm:grid-cols-2`, a partir de 384 px de largura interna do cartão), não a largura da janela. A instrução descreve um critério diferente do código. | Corrigir a linha para o critério real (largura interna do cartão "Sacar" de 384 px). | New |
| R-03 | Minor | apps/web/src/features/real/screens/DepositWithdrawScreen.tsx > `withdrawBlockClasses` e `realInsetValueClasses` em real-classes.ts | Com `whitespace-nowrap` e dois blocos lado a lado a partir de 384 px, cada bloco tem cerca de 162 px de texto. Um valor como "100,000000000 SOL" (17 caracteres em JetBrains Mono 16 px, cerca de 163 px) passa 1 px da célula e invade o espaço entre os blocos nessa largura exata. Não gera rolagem lateral da página, e o caso exige 100 SOL ou mais numa carteira de bot com teto baixo. | Registrar o limite no resumo da Unit ou subir o limiar do container query (por exemplo `@md`) se a captura do `captures` mostrar o invasão. Não bloqueia. | New |

### Validation Tool Results

| Tool | Result | Interpretation |
|---|---|---|
| `npx --no-install jest src/features/real --runInBand` (apps/web) | PASS: 21 suítes, 346 testes | Todos verdes, inclusive as guardas do saque escritas antes da mudança e o `real-canvas.test.tsx` novo. |
| `npx --no-install jest src/lib/theme` (apps/admin) | PASS: 4 suítes, 51 testes | `parity.test.ts` e `theme.test.ts` verdes; o kit compartilhado e o admin ficaram sem mudança. |
| `npx --no-install tsc --noEmit` (apps/web) | PASS (sem erro) | Tipos corretos. |
| `npx --no-install eslint src/features/real` e `prettier --check src/features/real` (apps/web) | PASS, sem aviso | Sem `style`, sem `no-danger`, formatação ok. |
| `git status` contra o `source-manifest.json` | 22 arquivos alterados mais `real-canvas.test.tsx` novo, todos em `apps/web/src/features/real/`, todos no manifesto | Nenhum arquivo de aplicação fora do manifesto; `apps/admin`, `src/components/**`, `src/app/**` e `src/lib/**` sem diff. |
| Playwright e `verify.sh` | Não executados (máquina sem memória; só na CI) | Os specs foram verificados por leitura e por varredura: todos os `data-testid` que os specs `real-bot-wallet`, `real-ui`, `real-v2-exits`, `real-v1-exports`, `u3-real-csp` e `canvas-fidelity-slice` leem do `apps/web` ainda existem no código (os faltantes da varredura são do `apps/admin` ou montados por `${testId}-cancel`, que existe em `MoneyConfirmDialog`). |

### Summary

A implementação cumpre os pontos de foco. O saque continua sem `disabled`, sem condição nova, com `RealArea`/`useQuietApi` intactos, o destino vem de `wallet.mainWalletAddress`, o corpo vai sem destino (guarda nova confere isso) e "Sacar" é `primary` com `focus-visible:outline-solid`, que atende a caso 6 do `real-ui`. O kit compartilhado e o admin ficaram sem mudança, não há `style` nem texto ou formatação de dinheiro fora de `messages.ts` e `money.ts`, nenhum caso Jest foi apagado (as contagens de `it(` ficaram iguais ou subiram) e o `traceability.json` cobre os 39 IDs com um arquivo existente por alvo. Restam só três achados menores, sobre instruções de teste desatualizadas e um limite de largura do bloco do saque.
