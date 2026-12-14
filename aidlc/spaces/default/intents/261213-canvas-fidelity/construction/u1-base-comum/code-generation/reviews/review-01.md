## Review

**Verdict:** READY
**Reviewer:** aidlc-architecture-reviewer-agent
**Date:** 2026-12-14
**Iteration:** 1
**Verdict Dictated:** no

### Findings

| ID | Severity | Location | Finding | Required action | Status |
|---|---|---|---|---|---|
| R-01 | Minor | apps/web/e2e/zz-discovery-paper/discovery-paper.spec.ts > negação em `bot-last-cycle-table` | A negação `not.toContainText('unknown')` virou `not.toContainText('desconhecido')`. Isso confere o texto novo, mas deixa de pegar um `unknown` cru que volte a vazar para a tela. A regra de no máximo 10 tokens sem token `unknown` fica um pouco mais fraca. | Manter as duas negações (`desconhecido` e `unknown`) nesse spec, ou registrar no resumo por que a segunda não vale. | New |
| R-02 | Minor | apps/web/src/components/charts/chart-geometry.test.ts > caso NFR1.10 (16 ms) | Rodei o Jest completo do web. O único teste que falhou foi esse, com 20,1 ms contra o limite de 16 ms. O próprio resumo já cita a instabilidade (arquivo e código não mudaram nesta Unit). Pela regra da equipe, teste instável é defeito e não pode ser ignorado em silêncio. | Levar ao responsável como já proposto (ação 4 do resumo). Não bloqueia esta Unit, porque o código medido não mudou. | New |
| R-03 | Minor | apps/admin/src/features/data-requests/AdminDataRequests.test.tsx > "registration of a request received by e-mail" | Com dois Jest completos em paralelo, dois casos falharam por timeout de 5 s. Sozinho, o arquivo passa (29 de 29). O arquivo foi alterado nesta Unit (monta o detalhe dentro de `AdminSessionGate`), e o portão de sessão pode ter deixado o caso um pouco mais lento. | Se a CI repetir o timeout, dar um timeout explícito ao caso. Por ora, só observar. | New |
| R-04 | Minor | apps/web/e2e/u1-walking-skeleton/keyboard.spec.ts > `connectByKeyboard` | O ajuste acrescenta `expect(stops).toBe(1)`, uma asserção nova e mais estrita que a de hoje (que só limitava o laço a 10 Tabs). Está listado no resumo e confere o mesmo comportamento, mas só roda na CI e pode ficar frágil se um foco novo entrar entre o h1 e o botão. | Aceitar, ou trocar por `toBeLessThanOrEqual(1)` se a CI mostrar fragilidade. | New |

### Verificações feitas (sem achado)

- **Plano e rastreabilidade:** 88 passos marcados no plano e só a caixa "No ponto de controle", que o resumo declara como do orquestrador. `traceability.json` tem 108 linhas, todas `OK`, cobre todos os `upstream_ids` e todos os alvos existem em disco. O `source-manifest.json` lista 122 caminhos, todos existem.
- **Regras duras:** nenhum `style=` nem `dangerouslySetInnerHTML` novo nas linhas acrescentadas. Os `middleware.ts` dos dois apps, os `package.json`, `.github/` e `scripts/` estão sem mudança. Só os `middleware.test.ts` mudaram (um caso novo com a CSP inteira em cada app). Não achei `aria-label`, `title` ou `alt` com texto fixo novo no código das telas. O texto de tela de dado ausente é "desconhecido" nos catálogos, e o tipo `unknown` continua no código. Não achei texto de tela com "unknown" nos catálogos do web.
- **Fonte:** `jetbrains-mono-latin-500-normal.woff2` tem 21 832 bytes e SHA-256 `cb182fee...553a` nos dois apps (idêntico). A linha do `OFL.txt` bate com isso. A soma dos WOFF2 é 101 108 bytes por app, abaixo de 107 520. A lista do `font-guard` foi atualizada.
- **Paridade entre os apps:** `page-heading.tsx`, `nav-item.tsx`, `prohibited-terms-scan.ts`, `ThemeScript.tsx`, `contrast.ts` e `OFL.txt` são byte a byte iguais. O `theme.css` só difere na cor de marca grafite do admin (`--primary`, `--ring`, `--muted` escuro), a diferença aceita.
- **`AdminSessionGate` (desvio 5):** é a extração do portão que o `AdminShell` já tinha, sem mudar a lógica (carregando, `restricted` e `anonymous`; só entrega os filhos com sessão). As 7 rotas que montam o próprio `AdminShell` agora passam pelo portão, e o `AdminShell` repete o mesmo portão por dentro. Isso é idempotente. Não abre rota sem sessão e fecha a leitura sem sessão que o plano deixaria aberta. Não há mudança de autenticação, de papel nem de acesso a rota. Sem risco de segurança.
- **Testes mudados:** nenhum caso foi apagado. Dois nomes de caso foram reescritos (`font-guard`, cinco para seis arquivos; pesos no `layout.test`). O caso "keeps the h1 on the screen, never in the top bar (Q2)" foi reescrito para o comportamento decidido no canvas. O caso do "sem carteira" da entrada passou a conferir o botão visível, a explicação ligada por `aria-describedby` e que o clique não conecta nada, o que é mais forte que antes. As três leituras exatas de h1 passaram a `/^Resultado/` e `/^Painel/`. Isso confere o mesmo comportamento, porque o selo agora está dentro do h1 (BR2.7), e está listado no resumo.
- **Spec da fatia (`slice.spec.ts`):** só lê (uma única entrada da conta do smoke, sem prefixo `zz-`). Cobre o painel "Sobre o MemeTrade", os dois links legais abrindo `/termos` e `/privacidade`, o h1 no `banner` com um único selo de modo dentro, `main` sem h1, a marca "MemeTrade" sem "Analytics", "desconhecido" no scanner, os dois temas com recarga, a saída para a entrada no escuro e a falha em qualquer violação de CSP (evento `securitypolicyviolation` e erro de console). Bate com a fatia do `team.md`.
- **Jest:** rodei o Jest completo nos dois apps. Todas as suítes passaram, com as exceções listadas acima (um teste de tempo no web e dois timeouts do admin sob carga). Repeti o arquivo do admin sozinho e ele passou. Não rodei `verify.sh`, e2e, lint nem tsc.

### Validation Tool Results

| Tool | Result | Interpretation |
|---|---|---|
| Conferência de `traceability.json` e `source-manifest.json` contra o disco | PASS: 108 de 108 `OK`, 0 alvos ausentes, 122 de 122 caminhos existem | Rastreabilidade consistente |
| `jest` em `apps/web` | 1 falha de tempo (NFR1.10), instável e já registrada | Não vem desta Unit |
| `jest` em `apps/admin` | 2 timeouts sob carga paralela; PASS ao rodar o arquivo sozinho (29 de 29) | Instabilidade de carga, não regressão |
| `cmp` e `diff` entre os apps | Arquivos de paridade idênticos; `theme.css` só difere na marca grafite | Paridade respeitada |

### Summary

A Unit está implementada como o plano aprova: a rastreabilidade bate com os arquivos reais, as regras duras (sem estilo inline, sem mudança de CSP, de pacote, de workflow nem de `verify.sh`) estão respeitadas e o `AdminSessionGate` não muda nada de autenticação. Sobram só observações Minor sobre testes (uma negação enfraquecida, dois testes sensíveis a tempo e uma asserção de Tab mais estrita), nenhuma delas bloqueia.
