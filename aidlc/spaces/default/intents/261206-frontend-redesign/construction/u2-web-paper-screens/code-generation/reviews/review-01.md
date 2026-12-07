## Review

**Verdict:** READY
**Reviewer:** aidlc-architecture-reviewer-agent
**Date:** 2026-12-07T04:06:50Z
**Iteration:** 1
**Verdict Dictated:** no

### Findings

| ID | Severity | Location | Finding | Required action | Status |
|---|---|---|---|---|---|
| R-01 | Minor | apps/web/e2e/zz-u2-screen-width/screen-width.spec.ts > `watchViolations` e `test.afterEach` | O array `violations` nunca é esvaziado entre os testes do bloco serial. Uma única violação de CSP faz o `afterEach` falhar também em todos os testes seguintes, e o erro original fica escondido sob falhas em cascata. Não afeta o caso verde. | Opcional: esvaziar o array depois da asserção no `afterEach`, ou aceitar o comportamento e deixá-lo anotado no cabeçalho do spec. | New |
| R-02 | Minor | apps/web/e2e/zz-u2-screen-width/screen-width.spec.ts > testes W7, deleção e `afterAll` | O spec só roda no Playwright, e a execução fica para o CI (`verify.sh`). O responsável ainda precisa acrescentar a pasta `zz-u2-screen-width` ao fim do `scripts/verify.sh`: `grep zz-u2 scripts/verify.sh` não encontra nada. Sem essa linha, o spec não roda em `smoke` nem em `e2e`, e a prova de largura e CSP das 11 rotas não existe. | Acrescentar o spec ao `verify.sh`, depois de `zz-real-close-delete`, antes do ponto de controle. Confirmar o run verde do `ci` no mesmo commit. | New |
| R-03 | Minor | apps/web/src/features/bots/BotList.tsx > `bots-list` | A lista passou de `ul/li` para `table/tr`. Os specs só leem `bots-list` e `bots-row-<id>` por `data-testid`, e nenhum usa `listitem` nem `locator('li')` na lista de bots. Está compatível, mas a única prova é a leitura estática; o spec real roda no CI. | Nenhuma ação além do run verde do `ci`. | New |

### Validation Tool Results

| Tool | Result | Interpretation |
|---|---|---|
| `jest` (bots, pnl, account, InviteScreen, data-requests, reacceptance, legal, real-lint, app) | PASS: 50 suítes, 601 testes passaram, 1 todo, 0 falhas. Houve um aviso de `act()` em `SessionProvider.tsx`, sem falha. | Os testes dos escopos tocados e o `real-lint` (lista fechada de dependências) passam. A cobertura de 80% não foi medida neste escopo. |
| `tsc --noEmit` | PASS (sem saída) | Tipos corretos. |
| `eslint` (escopo pedido, incluindo `e2e/zz-u2-screen-width`) | PASS (sem saída) | As regras de `style` proibido e de lint estão respeitadas nos arquivos do Unit. |
| Comparação dos `data-testid`, `data-status`, `data-deleted` e `data-state` entre HEAD e a árvore, em cada arquivo alterado | 0 removidos | Nenhum atributo lido pelos specs W4 a W14 sumiu. Os novos (`reacceptance-page`, `bot-shortcuts`, `wizard-step` agora no h2) existem no código. |
| Classes removidas do `legacy.css` (39) procuradas em `className` e `querySelector` de `src` e `e2e` | Nenhum uso restante | As ocorrências restantes são `data-testid` (`legal-document`, `mode-step`, `legal-deployment`) ou comentários. As telas do REAL e as da U1 não dependem das classes removidas. |
| `git diff -- apps/web/package.json` e `jest.config.*` | Sem diferença | Nenhum pacote de produção novo e nenhuma exclusão nova de cobertura. |
| Busca de `style={`, `dangerouslySetInnerHTML`, `outline-none` e cores soltas em `.tsx` | Sem `style=` nem `dangerouslySetInnerHTML`; todo `outline-none` vem com `focus-visible:ring`; sem cor solta | Cumpre as regras da equipe. |
| `bash scripts/verify-checkpoint.sh` e Playwright | Não executados, por instrução do pedido | A prova de ponta a ponta vem do CI do commit, como combinado. |

### Summary

A implementação do Unit é coerente: todos os `data-testid` e atributos de dado lidos pelos specs continuam presentes, a troca de `li` por `tr` preserva o que os specs leem, o `legacy.css` não perdeu classe ainda em uso, e não entrou pacote novo nem estilo inline. O novo spec `zz-u2-screen-width` segue o desenho da seção 1 do `security-design.md` (serial, CSP no `afterEach`, espera por `testid`, rascunho criado pelo formulário e apagado com fallback no `afterAll`, convite carregado uma vez, novo aceite não enviado). Restam só pendências menores: acrescentar o spec ao `verify.sh` e confirmar o run verde do CI.
