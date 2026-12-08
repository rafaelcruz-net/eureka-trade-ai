## Review

**Verdict:** READY
**Reviewer:** aidlc-architecture-reviewer-agent
**Date:** 2026-12-08T00:26:05Z
**Iteration:** 1
**Verdict Dictated:** no

### Findings

| ID | Severity | Location | Finding | Required action | Status |
|---|---|---|---|---|---|
| R-01 | Minor | apps/web/src/app/styles-guard.test.ts > `classTextsOf` (classes built at run time) | O guard só lê literais de string em `className`, `cn()`, `cva()` e nos helpers `*-classes.ts`. Uma classe antiga de legacy.css montada por template com expressão ou por concatenação passa sem ser vista. O próprio cabeçalho do teste admite isso e delega aos specs de largura e à revisão. Hoje não há ocorrência, mas a lacuna é real. | Aceitar a lacuna como está, já documentada, ou acrescentar uma verificação de que nenhum template de `className` contém um token `real-` ou um dos nomes de `OLD_CLASSES` ao lado de uma expressão. | New |
| R-02 | Minor | scripts/verify.sh > linha do `playwright test` (`e2e/u3-real-csp`) | O spec novo `e2e/u3-real-csp` depende do estado que os specs `e2e/real-*` deixam na conta do smoke (carteira ativa, REAL liberado, ordens, modo `AUTO_FULL`). Essa dependência vale pela ordem alfabética de caminhos que o comentário do spec descreve, e não pela ordem dos argumentos. A linha do `verify.sh` está no lugar certo, mas o arquivo não está em `source-manifest.json`, porque a edição é do responsável. A precondição falha com mensagem clara se a ordem mudar. | Nenhuma ação no código. Manter a linha do `verify.sh` depois de `e2e/real-v2-exits` quando o responsável a acrescentar, e conferir o run do `ci` do commit. | New |

### Validation Tool Results

| Tool | Result | Interpretation |
|---|---|---|
| `corepack pnpm@10.18.3 --dir apps/web exec jest` | PASS: Test Suites 115 passed, 115 total; Tests 1310 passed, 1310 total (158,7 s), inclusive `styles-guard.test.ts`, `real-lint.test.ts`, `lint-rules.test.ts` e `prohibited-terms.test.ts` | Suíte inteira verde. O comando rodou sem a opção de cobertura; o piso de 80% não foi medido nesta rodada, e o Jest não trouxe falha de limite. |
| `corepack pnpm@10.18.3 --dir apps/web exec eslint src e2e/u3-real-csp` | PASS: saída vazia, sem erros nem avisos | Sem `style` em elementos e sem violação das regras do projeto, spec novo incluído. |
| `corepack pnpm@10.18.3 --dir apps/web exec tsc --noEmit` | PASS: saída vazia | Tipos corretos. |
| Verificação diferencial (leitura e `git diff`) | `apps/web/package.json` sem mudança; `apps/web/e2e` sem mudança nos specs rastreados (só o spec novo, não rastreado); sem `style=` nem `dangerouslySetInnerHTML` em `src`; sem cor solta (`[#...]` ou paleta do Tailwind) em `src`; nenhum `<button>` ou `<input>` sem classes fora de `components/ui`, e o `SolAmountInput` usa o `Input` do kit; testes Jest de segurança sem diff | Os critérios do time se confirmam. Os arquivos escritos na Unit conferem com o manifesto, com a exceção do `scripts/verify.sh`, que é edição do responsável. |

**Pontos conferidos**

- `real-orders-table` fica dentro de `TableScroll` com `hidden md:block`, e `real-orders-cards` usa `md:hidden`, no mesmo corte de 768 px de antes. Isso dá a tabela visível a 1440 px e 1280 px e os cards visíveis a 320 px e 360 px, como `real-ui` e `u3-real-csp` esperam. Os `data-testid` dos cards, das linhas e do botão "mais" continuam.
- As regras antigas de `button`, `main` e `input` de legacy.css saíram. O `globals.css` mantém só `@apply` no `@layer base`, e o guard confere isso por estrutura, incluindo a ordem de camadas sem `legacy`. Nada em `apps/web/e2e` lê `button`, `main` ou `.table-scroll`. Os specs que leem estilo usam `outlineStyle` (regra `:focus-visible` mantida) e o `display` de `legal-retention-row`, e o Jest dos dois cobre isso.
- O spec `e2e/u3-real-csp` segue a seção 1 do `security-design.md`: a precondição é um teste próprio, o diálogo de rebaixamento de modo abre e é cancelado, sem ação confirmada. Ele confere o nonce de cada `<style>`, `reducedMotion` nos dois valores, o foco devolvido a "Salvar modo" e as violações de CSP, tanto por evento DOM quanto por console. Nada muda a conta do smoke, e por isso o spec não leva o prefixo `zz-`.
- O `TableScroll` perdeu a classe `table-scroll` e ganhou `data-slot` e `className` opcional, com o mesmo `role="region"`, `aria-label` e `tabIndex=0`.

### Summary

Não achei falha que bloqueie. Jest (1310 testes), ESLint e `tsc` passam. As regras do time conferem na leitura: dependências e specs sem mudança, REAL formatado só por `money.ts`, sem estilo inline e sem cor solta. O guard reflete o desenho, e o spec de CSP cobre o que o `security-design.md` pede. Restam dois pontos menores: a lacuna conhecida do guard para classes montadas em tempo de execução e a dependência de ordem do spec novo. A prova de ponta a ponta fica com o run do `ci` do commit, porque o `verify-checkpoint.sh` e o Playwright não foram rodados aqui.
