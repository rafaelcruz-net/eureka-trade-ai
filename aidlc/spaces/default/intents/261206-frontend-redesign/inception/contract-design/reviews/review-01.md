## Review

**Verdict:** READY
**Reviewer:** aidlc-architecture-reviewer-agent
**Date:** 2026-12-06T19:08:20Z
**Iteration:** 1
**Verdict Dictated:** no

### Findings

| ID | Severity | Location | Finding | Required action | Status |
|---|---|---|---|---|---|
| R-01 | Major | aidlc/spaces/default/intents/261206-frontend-redesign/inception/contract-design/contract-summary.md > C5 (flow, dependency) | O C5 só cobre o caminho do `<style>` da trava de rolagem (`get-nonce`, lido por `react-remove-scroll`). O `Select.Viewport` do Radix injeta o próprio `<style>` para esconder a barra de rolagem e recebe o nonce pela propriedade `nonce` do componente, não pelo `get-nonce` (o `ScrollArea` faz o mesmo). Além disso, o cabeçalho do C5 diz "cabeçalho HTTP + contexto React", mas o fluxo descrito só chama `setNonce` e não define nenhum contexto nem hook para ler o nonce. Se o `Select` do `src/components/ui` não repassar o nonce, o navegador bloqueia o `<style>` sob a CSP estrita, e é exatamente o caso que o spec da CSP da U1 deve pegar. | Acrescentar ao C5 como o nonce chega aos componentes que o recebem por propriedade: o `NonceProvider` expõe um hook `useNonce()` e o `Select` (e qualquer componente do Radix que injete `<style>`) o repassa. Listar no contrato quais componentes do Radix injetam `<style>` (Dialog, AlertDialog, Sheet, DropdownMenu pela trava de rolagem; Select pelo viewport). | New |
| R-02 | Minor | aidlc/spaces/default/intents/261206-frontend-redesign/inception/contract-design/contract-summary.md > C5 admin | O contrato afirma que o `apps/admin` roda o mesmo `NonceProvider` sem nonce. O middleware do admin (`apps/admin/src/middleware.ts`) tem `style-src 'self' 'unsafe-inline'` (confirmado), mas não foi confirmado que ele repassa `x-nonce` ao layout. Se o cabeçalho não existir, `headers().get('x-nonce')` devolve `null`. | Dizer no C5 que o `NonceProvider` aceita nonce ausente (`null`) sem chamar `setNonce` e sem erro, e cobrir isso com um teste Jest no admin. | New |
| R-03 | Minor | aidlc/spaces/default/intents/261206-frontend-redesign/inception/contract-design/contract-summary.md > C3 ModalDialog | O contrato diz "demais propriedades iguais às de hoje" e remete ao arquivo atual em vez de listá-las. Quem implementa a U2 e a U3 tem de reler `ModalDialog.tsx` para saber a interface, e o contrato não detecta uma divergência. | Listar as propriedades atuais do `ModalDialog` no contrato, como o `Dialog` já faz. | New |
| R-04 | Minor | aidlc/spaces/default/intents/261206-frontend-redesign/inception/contract-design/contract-summary.md > C1 variables | A lista de variáveis do tema tem só cores e `--radius`. A regra do time (Tema num lugar só) inclui fontes e espaçamentos no arquivo de tema, e as fontes (Inter e JetBrains Mono) entram por `next/font`. Não há nome estável para `--font-sans` e `--font-mono`, e o teste de paridade só vê o que está no arquivo. | Incluir as variáveis de fonte (e de espaçamento, se houver) em C1, ou dizer que ficam fora do contrato e por quê. | New |
| R-05 | Minor | aidlc/spaces/default/intents/261206-frontend-redesign/inception/contract-design/contract-summary.md > C1 rules (paridade) | O teste de paridade compara o tema do web com o do admin byte a byte, mas o lado do admin só entra na U4. Entre a U1 e a U4 o contrato não diz onde o teste mora nem o que ele faz enquanto o `apps/admin` ainda não tem `theme.css`. | Dizer que o teste fica em cada app e ignora a comparação (ou falha de forma explícita) enquanto o outro arquivo não existir, e que a U4 liga a comparação. | New |

### Validation Tool Results

| Tool | Result | Interpretation |
|---|---|---|
| (none listed) | n/a | Conferi à mão: o middleware do web define `style-src 'self' 'nonce-...'` e `x-nonce`; o do admin define `style-src 'self' 'unsafe-inline'`. |

### Summary

Os contratos são coerentes com as Units e não mudam nenhum contrato externo. A principal lacuna é o C5: ele cobre só o nonce da trava de rolagem e não o do `Select`, que recebe o nonce por propriedade e precisa de um hook que o contrato não define. Um desenvolvedor consegue construir a partir do resumo, e o spec da CSP da U1 pega o erro, mas o contrato deve fechar essa lacuna antes.
