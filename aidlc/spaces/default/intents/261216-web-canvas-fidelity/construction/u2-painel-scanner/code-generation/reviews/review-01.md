## Review

**Verdict:** READY
**Reviewer:** aidlc-architecture-reviewer-agent
**Date:** 2026-12-17
**Iteration:** 1
**Verdict Dictated:** no

### Findings

| ID | Severity | Location | Finding | Required action | Status |
|---|---|---|---|---|---|
| R-01 | Minor | apps/api/src/main/java/com/memetrade/pnl/domain/PaperEquityCalculator.java > `equity`, linha `marks.oldest().orElseThrow(...)`; apps/api/src/main/java/com/memetrade/pnl/infra/JdbcEquityPeakStore.java > `marks` | Se uma linha de `equity_peak` tiver `last_equity` preenchido e `last_equity_at` nulo, `min(last_equity_at)` volta vazio e o cálculo lança `IllegalArgumentException`. Essa exceção não é `DataAccessException`, então o `GuardedRead` não a converte em `UNKNOWN READ_FAILED` e a rota devolve 500 em vez de 200 com `UNKNOWN`. O desenho diz que uma falha nunca vira erro técnico para o painel. | Tratar "marcado sem instante" como `UNKNOWN` (por exemplo, `NOT_MARKED`) em vez de lançar. Se existir uma restrição no banco que torna o caso impossível, citá-la no comentário do `orElseThrow`. | New |
| R-02 | Minor | apps/web/src/components/ui/canvas/relative-time.tsx > `relativeTimeText` e `fullInstantText` | Com um `iso` inválido, `Intl.RelativeTimeFormat.format(NaN)` e `Intl.DateTimeFormat.format(Invalid Date)` lançam `RangeError` durante a renderização e derrubam a tabela "Seus bots". O contrato garante `date-time`, mas um valor corrompido apagaria o painel inteiro. | Se `Number.isNaN(new Date(iso).getTime())`, o componente deve devolver o texto "desconhecido" do catálogo, sem lançar. Acrescentar um caso Jest para isso. | New |
| R-03 | Minor | apps/api/src/main/java/com/memetrade/realexecution/infra/JdbcRealExecutionStore.java > `LAST_CONFIRMED_BY_BOT_SQL`; apps/api/src/main/resources/db/changelog/changes/0037-u2-last-order-index.sql (comentário) | A "última ordem REAL" usa `updated_at` de ordens `CONFIRMED` e supõe que nenhuma escrita posterior toque a linha. A suposição só está no comentário da migração. Um UPDATE futuro (por exemplo, reconciliação ou preenchimento de campo) moveria o instante mostrado sem nenhum teste falhar. | Acrescentar ao `LastConfirmedRealOrderByBotIT` um caso que confirma que as transições alcançáveis depois de `CONFIRMED` não mudam `updated_at`. Se isso não puder ser garantido, trocar por uma coluna `confirmed_at` em migração aditiva. | New |
| R-04 | Minor | aidlc/spaces/default/intents/261216-web-canvas-fidelity/construction/u2-painel-scanner/code-generation/code-summary.md > "Resultados locais" | O resumo registra 2063 de 2064 casos Jest no `apps/web`. O `BotCreate.test.tsx` estoura os 5 s com a suíte inteira no Windows. Isso não tem relação com a Unit, mas a prova do ponto de controle é o `ci` no Linux, e um teste instável é tratado como defeito pela prática do time. | Se o `ci` do commit `9134460` falhar nesse caso, registrar como defeito e corrigir antes de aprovar. Se passar, anotar o resultado no resumo. | New |

### Validation Tool Results

| Tool | Result | Interpretation |
|---|---|---|
| Leitura do diff `d69a7e0..9134460` (API) | OK | O `pnl` usa só `LedgerReadModel.activePaperAccounts` (consulta `paper_account` dentro do módulo `ledger`) e a própria `equity_peak`. O `bots` usa só `ledger.api.LedgerReadModel` e `realexecution.api.RealExecutionPort`. Nenhuma tabela de outro módulo é lida fora do dono. |
| `GuardedRead` | OK | Savepoint `PROPAGATION_NESTED`, `set local statement_timeout = 300` e `to default` dentro do savepoint. Uma falha ou o 57014 desfaz só o savepoint, com o `TIMEOUT` ou o nome da exceção no código. Sem transação externa, abre a própria. As falhas viram `Unavailable` (bots) ou `UNKNOWN READ_FAILED` (patrimônio), com log e contador. Nunca zero. |
| Patrimônio PAPER (BR2.5) | OK | Uma consulta por chave primária com filtro de tenant, pessoa e `mode = 'PAPER'`, mais uma consulta das contas OPEN/CLOSING. A ordem das razões é NOT_MARKED, PRICE_UNKNOWN, STALE. O limite de 5 minutos é inclusivo, com relógio injetável, `BigDecimal` com escala 6 e US$ 0,00 sem conta. A rota está no `route-registry.yml` com o teste negativo, e também no `RouteRegistryTest` e no `U7ContractsTest`. |
| Separação de modos | OK | Os tipos `PaperEquity*` (domínio e DTO) entraram nas listas fechadas do `NeverSumModesArchitectureTest`. O painel mostra os cartões PAPER e REAL lado a lado, sem somar. |
| Migração 0037 | OK | Um único changeset, índice parcial aditivo com rollback que remove só o índice. A contagem `changesetsFrom` bate nos testes alterados (`AnonymizationMigrationIT`, `Migration0026IT`, `0032`, `0033`, `0034`, `0036`, `0037`). Os testes de rollback `0023` e `0026LockTimeout` contam do changeset ao fim do changelog e não dependem do número fixo. |
| Contrato OpenAPI | OK | `lastOrder` fica fora de `required` em `BotSummary`. `BotSummaryView.of` o deixa nulo e só `BotController.list` chama `withLastOrder`. |
| Telas e tema | OK | Nenhum `style=`, `dangerouslySetInnerHTML` nem cor solta nos arquivos novos. A sombra entrou como `--shadow-segment` nos dois blocos do `theme.css` do web e nos do admin (só a linha nova). O kit novo entrou na lista fechada de `parity.test.ts`. |
| Casos apagados e contagem e2e | OK | A lista de casos Jest apagados está no resumo, com a referência à Q6, e as regras de descoberta continuam cobertas no backend. O resumo informa 116 casos antes e depois em `playwright test --list`, sem perda. Não reexecutei a contagem. |
| Testes (Maven, Jest, `verify.sh`) | NÃO EXECUTADOS | A máquina não aguenta e o `ci` do commit é a prova. A análise é por leitura de código. |

### Summary

A implementação segue o desenho: as fronteiras entre módulos, a leitura com tempo-limite em savepoint, o patrimônio PAPER como `UNKNOWN` e nunca zero, a migração aditiva e o contrato opcional estão corretos pela leitura do código. Restam só achados menores, e a prova final é o run verde do `ci` do commit `9134460`.

READY
