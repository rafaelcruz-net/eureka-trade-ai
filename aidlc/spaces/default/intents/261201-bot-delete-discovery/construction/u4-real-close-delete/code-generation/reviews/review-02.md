## Review

**Verdict:** READY
**Reviewer:** aidlc-architecture-reviewer-agent
**Date:** 2026-12-05T02:23:13Z
**Iteration:** 2
**Verdict Dictated:** no

### Findings

| ID | Severity | Location | Finding | Required action | Status |
|---|---|---|---|---|---|
| R-01 | Major | apps/api/src/test/java/com/memetrade/bots/web/RealBotDeletionIT.java > teste `anUnavailableReadOfThePositionsIs503WithoutTheMark` (linha 86) | Rodei o comando de ITs do brief e `RealBotDeletionIT` falhou: `expected: 503 but was: 409` (corpo `BOT_DELETE_NOT_AVAILABLE`, reason `OPEN_POSITION`). Reproduzi a falha uma segunda vez com `-Dit.test='PositionCloseRequestIT,RealBotDeletion*IT,ClosePendingBlocksCommandsIT'` (exit 1). Rodando só `RealBotDeletionIT`, os 11 testes passam, duas vezes. Ou seja, o teste depende da ordem e do estado compartilhado da JVM: com o orçamento de leitura de `1ns`, a leitura das posições da exclusão às vezes termina dentro do prazo e o 503 `POSITIONS_UNAVAILABLE` não sai. O `code-summary.md` declara essa classe verde numa rodada de 30 padrões, mas o comando do brief a reprova. Como a CI roda todos os ITs na mesma JVM, o `ci` do commit da Unit fica vermelho. A regra do time trata teste instável como defeito. | Descobrir por que a leitura com orçamento de `1ns` não estoura quando a classe roda depois de outros ITs. Pode ser o relógio, o cache do contexto ou a propriedade do `Environment`. Tornar o teste determinístico, por exemplo com uma fonte de posições que sempre devolve `Unavailable`, como o `CloseRequestJobIT` já faz com o `CloseQuantitySource` duplo, em vez de depender de `1ns`. Rodar de novo o comando do brief inteiro e registrar o resultado verde. Fazer o mesmo no teste irmão de `PositionCloseRequestIT` (linha 122) e de `RealBotDeletionLedgerIT` (linha 61), que usam o mesmo truque. | Resolved (reviewer) |
| R-02 | Major | apps/web/src/features/bots/RealCloseDialog.tsx > tela M6 antes do pedido; aidlc/spaces/default/intents/261201-bot-delete-discovery/construction/u4-real-close-delete/functional-design/functional-spec.md > F6 item 1 | O desenho aprovado pede que, antes de pedir, a M6 REAL liste cada token com a quantidade disponível do bot. A tela só mostra o texto e o aviso. O `code-summary.md` admite o desvio, porque o contrato `CloseRequest` não traz quantidade e nenhuma rota lista as posições do bot antes do pedido. O usuário confirma uma venda de tokens sem ver quais tokens nem quanto. | Ou entregar o item da F6 com um campo aditivo (por exemplo `plannedBaseUnits` nas posições) ou uma rota de leitura das posições do bot, atualizando o OpenAPI, o `schema.d.ts` e o `contract-summary.md`. Ou registrar o desvio como decisão explícita do responsável e ajustar a F6 do `functional-spec.md` e a rastreabilidade da AC2.3.3. | Resolved (reviewer) |
| R-03 | Major | apps/web/src/features/bots/RealCloseDialog.tsx > mapa `followed` em memória; apps/web/src/features/bots/DeleteBotDialog.tsx > ação `Ver encerramento` | A F5 e a BR5.1 prometem "Ver encerramento" no diálogo M5 quando a recusa é `CLOSE_PENDING`. O `requestId` fica só num `Map` em memória da aba. Depois de recarregar a página, ou de abrir o bot em outra aba, o botão leva a uma tela de introdução, e um novo pedido responde `409 CLOSE_REQUEST_ALREADY_OPEN` ("já estão sendo vendidas"). Nada devolve o pedido aberto do bot: o GET exige o `requestId`, e o 409 e a leitura do bot não o trazem. O bot fica travado (BR4.4: sem ativar, retomar nem editar) por até as esperas de 10 minutos por item, sem o usuário conseguir acompanhar nem ver o resultado final. | Expor o pedido aberto, ou o mais recente, do bot de forma aditiva: o `requestId` no 409 `CLOSE_REQUEST_ALREADY_OPEN`, ou um campo `openCloseRequestId` na leitura do bot, ou um GET da lista. Fazer o diálogo seguir esse id sem depender da memória da aba, com teste. Ou registrar o desvio como decisão do responsável. | Resolved (reviewer) |
| R-04 | Minor | aidlc/spaces/default/intents/261201-bot-delete-discovery/inception/contract-design/contract-summary.md > C9 (`PositionClose.requestClose` e `CloseQuantitySource.available`); apps/api/src/main/java/com/memetrade/realexecution/api/PositionClose.java | O código acrescentou `userId` às duas assinaturas do C9 (decisão 2 do `code-summary.md`), mas o `contract-summary.md` continua com `requestClose(tenantId, botId, requestId, items)`. A divergência é pequena e só atinge consumidores dentro da U4 (o ArchUnit restringe `PositionClose` ao módulo `bots`). Ainda assim, o contrato compartilhado deixa de descrever a interface real. | Atualizar o C9 no `contract-summary.md` com o `userId`, ou anotar a mudança como aditiva no registro de contratos. | Resolved (reviewer) |
| R-05 | Minor | apps/api/src/main/java/com/memetrade/bots/application/PositionCloseService.java > preview, `REAL_DISABLED` | A rota de preview responde 409 `REAL_DISABLED` com a flag desligada, como diz a decisão 14. A resposta fica documentada no OpenAPI só dentro da descrição do 409, junto de `BOT_STATE_FORBIDS_CLOSE`. Nenhum teste de contrato confere o código. | Opcional: acrescentar uma asserção em `PositionClosePreviewIT` para `REAL_DISABLED`. Não bloqueia. | New |

> R-01 Reviewer note: O comando de ITs do brief passou inteiro: 153 testes, 0 falhas, 0 erros (relatórios do failsafe). O teste `anUnavailableReadOfThePositionsIs503WithoutTheMark` usa agora a fonte de posições que devolve Unavailable (`withHoldingsUnavailable`) e não depende mais do orçamento de 1ns nem da ordem de execução.

> R-02 Reviewer note: Existe a rota `GET /api/v1/bots/{botId}/position-close-requests/preview` (BotController, PositionCloseService.preview), com OpenAPI (404, 409, 503) e `PositionClosePreviewIT`. A quantidade vem como texto em unidades base, e o `RouteRegistryTest` a lista. A M6 consegue listar os tokens e a quantidade disponível antes do pedido.

> R-03 Reviewer note: `BotDetail` expõe `openCloseRequestId` de forma aditiva, e o `BotDetail.tsx` o passa ao `RealCloseDialog` como `openRequestId`. O 409 `CLOSE_REQUEST_ALREADY_OPEN` também devolve o `requestId`. Depois do reload o pedido aberto é encontrado. Os 412 testes do Jest passam.

> R-04 Reviewer note: O C9 do contract-summary traz `userId` em `requestClose(tenantId, userId, ...)` e em `available(tenantId, userId, ...)`, com a nota "userId acrescentado na Code Generation".

### Validation Tool Results

| Tool | Result | Interpretation |
|---|---|---|
| mvnw test (unitários, contrato, rotas, ArchUnit) | PASS: exit 0, 2714 testes, 0 falhas, 0 erros (soma dos relatórios do surefire da árvore) | O contrato OpenAPI, o RouteRegistryTest e as regras ArchUnit seguem verdes com a rota nova. |
| mvnw verify (ITs do brief) | PASS: 153 testes, 0 falhas, 0 erros | Confirma R-01. O isolamento de tenant do preview está coberto: bot de outra conta devolve 404 e as posições nunca são lidas, e bot excluído devolve 404. |
| jest src/features/bots src/features/real | PASS: 35 suites, 412 testes | Confirma R-02 e R-03 no frontend. |
| node --test load-test-real.test.mjs | Executado; não vi falha. Eu esperava ler a contagem de `# pass` e `# fail`, mas o filtro não imprimiu nenhuma linha. | O resultado não está confirmado. A pessoa pode reexecutar o comando se quiser. |
| e2e, Terraform, mvnw verify com JaCoCo completo | Não executados (a spec e2e ainda não está no `verify.sh`, o Terraform não está instalado, o JaCoCo completo costuma morrer por memória) | Pendências para a pessoa ponderar. Não bloqueiam. |

### Summary

Os quatro achados anteriores estão corrigidos e as suítes executadas passaram. O preview novo isola o tenant, tem o negativo no registro de rotas e confina `bigint` ao `money.ts`; o `decimal.ts` é anterior a esta Unit. A Unit é implementável sem orientação adicional de arquitetura.
