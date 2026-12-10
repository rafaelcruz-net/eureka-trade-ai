## Review

**Verdict:** READY
**Reviewer:** aidlc-architecture-reviewer-agent
**Date:** 2026-12-10T21:03:15Z
**Iteration:** 1
**Verdict Dictated:** no

### Findings

| ID | Severity | Location | Finding | Required action | Status |
|---|---|---|---|---|---|
| R-01 | Minor | aidlc/spaces/default/intents/261210-restyle-v2/construction/u1-theme-base/code-generation/unit-test-instructions.md > comando Jest da Unit | Não consegui rodar o Jest da Unit: `pnpm` não existe no ambiente do revisor. Os números do `code-summary.md` (35 suítes, 586 testes, cobertura de 94,7% no web e 90,82% no admin) ficam sem confirmação independente nesta revisão. A leitura estática dos arquivos não mostrou nada que contradiga esses números. | O responsável confere o resultado no `ci` do mesmo commit. O `playwright test e2e/theme-first-paint` também só foi rodado contra um `next start` local, sem o ambiente do `verify.sh`. | New |
| R-02 | Minor | apps/web/src/components/ui/badge.tsx > variantes `simulated`, `unknown` e `state` | Os sinônimos transitórios ficam no kit do web. Isso está de acordo com o plano. `BotsShell`, `PnlScreen`, `BotTradesTable`, `LedgerList`, `PnlDeletedRow` e `OrderStateBadge` ainda dependem deles, e nada obriga a remoção. | Registrar na Unit que usa por último os sinônimos (U3, pelo resumo) a tarefa de removê-los, com um teste que falhe se sobrar uso. | New |
| R-03 | Minor | apps/web/src/lib/theme/useTheme.ts > estado inicial `light` | O servidor renderiza `aria-pressed="false"` e o `useEffect` corrige para o tema guardado depois da hidratação. Em tema escuro há uma janela curta em que o botão mostra o estado errado. A página em si não pisca, porque a classe já vem do script do `<head>`. O spec confere o `aria-pressed` com `expect` e espera por ele. | Aceitável. Se o fundador notar, ler `currentTheme()` com `useSyncExternalStore`. | New |
| R-04 | Minor | aidlc/spaces/default/intents/261210-restyle-v2/construction/u1-theme-base/code-generation/code-summary.md > Desvios do plano (W2 e admin) | Dois desvios estão listados e são aceitáveis. O W2 (seta e sinal no P&L) vai para a U3, porque mudaria o texto lido pelos specs. No admin, as expectativas `--input` e `--radius` foram trocadas para os valores aprovados do C1, por causa da cópia byte a byte do `theme.css`. Verifiquei com `cmp` que as cópias são idênticas, sem limite baixado. | Levar o W2 para o plano da U3 e a lista de cores do admin (grafite) para o plano da U4. | New |
| R-05 | Minor | apps/web/src/app/font-guard.test.ts > teste "keeps exactly the five WOFF2 files" | A guarda confere só a assinatura `wOF2` e o texto da licença; ela não detecta um arquivo de fonte truncado ou trocado por outro woff2 válido, desde que as cópias do admin sejam iguais. | Opcional: fixar o tamanho ou o hash dos cinco arquivos na guarda. Não bloqueia. | New |

> R-01 Not re-checked this round

> R-02 Not re-checked this round

> R-03 Not re-checked this round

> R-04 Not re-checked this round

### Validation Tool Results

| Tool | Result | Interpretation |
|---|---|---|
| sha256sum dos arquivos de `apps/web/src/app/fonts` e `apps/admin/src/app/fonts` | Os 5 woff2 e o OFL.txt têm hashes idênticos nos dois apps; os woff2 têm entre 11,8 e 21,9 KB e começam com `wOF2`. | As fontes são reais e idênticas nos dois apps. O OFL.txt cita Plus Jakarta Sans e JetBrains Mono. |
| `cmp` de theme.css entre web e admin e `git diff` de theme.css, package.json, jest.config e middleware | Sem diferença e sem mudança. | O tema continua idêntico entre os apps, nenhum pacote de produção novo, CSP `font-src 'self'` inalterada. |
| grep por `next/font/google` em `apps/*/src` e `jest.setup.ts` | Só comentários, o regex da guarda e os testes dela. | Nenhum import de produção restou. |
| `jest src/app/font-guard.test.ts src/app/layout.test.tsx` em apps/web | 2 suítes, 10 testes aprovados. | A guarda e o teste do layout passam. Rodei só o web. O admin não foi executado, mas o diff dele é espelho do web. |
| `.dockerignore` e `.gitattributes` | `*.woff2 binary`; os arquivos não estão ignorados pelo git nem pelo Docker. | Os arquivos chegam ao build da imagem sem alteração de fim de linha. |

### Summary

A correção D-U1-1 está sólida: os dois layouts usam `next/font/local` com os mesmos nomes de variável e `display: swap`, e os pesos conferem com os da versão anterior (400, 600 e 700 no Plus Jakarta Sans; 400 e 600 no JetBrains Mono do web e só 400 no admin). Os mocks do `jest.setup.ts` foram trocados para `next/font/local`, a guarda rejeita qualquer import futuro de `next/font/google` (e o regex é testado contra falso negativo), e nenhum limite de cobertura foi baixado. A única observação é Minor.
