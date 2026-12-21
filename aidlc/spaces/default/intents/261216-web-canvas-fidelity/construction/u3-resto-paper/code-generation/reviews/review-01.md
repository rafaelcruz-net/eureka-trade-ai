## Review

**Verdict:** READY
**Reviewer:** aidlc-architecture-reviewer-agent
**Date:** 2026-12-17T19:58:09Z
**Iteration:** 1
**Verdict Dictated:** no

### Findings

| ID | Severity | Location | Finding | Required action | Status |
|---|---|---|---|---|---|
| R-01 | Minor | aidlc/spaces/default/intents/261216-web-canvas-fidelity/construction/u3-resto-paper/code-generation/code-summary.md > Resultados locais (`mvnw verify` da API) | O `mvnw verify` completo da API não terminou na máquina local (failsafe interrompido por falta de memória no `LockOrderIT`); o piso de 80% do JaCoCo e a fase de integração inteira não têm resultado final. Os ITs novos (`PaperPeriodComparisonIT`, `PaperExecutionCountIT`) só têm a execução focada narrada no resumo; eu não os executei (exigem Testcontainers, pesados nesta máquina). | Antes do ponto de controle, confirmar que o job `backend` do `ci` do commit `d0d593b` está verde (inclui o `mvnw verify` e o JaCoCo); não aceitar o ponto de controle sem isso. | New |
| R-02 | Minor | aidlc/spaces/default/intents/261216-web-canvas-fidelity/construction/u3-resto-paper/code-generation/code-summary.md > Step 3: os testes antes do código | A prova da ordem teste antes do código (`PeriodTotals`, `PaperExecutionCount`) é só a transcrição das saídas no resumo (erro de compilação, depois falhas com esqueletos). Não há artefato versionado que a comprove, e o teste `PaperPeriodComparisonIT` foi alterado depois da primeira falha (relógio fixado), além de um ajuste feito por comando de shell. O código final confere com a regra (BEFORE_HISTORY, MISSING_SNAPSHOT, UNKNOWN_SNAPSHOT, UNAVAILABLE; nunca zero). | Aceitar a evidência como declarada pelo responsável, ou pedir a ele o registro do commit/saída original; nenhuma mudança de código é necessária. | New |
| R-03 | Minor | apps/api/src/main/java/com/memetrade/pnl/web/PnlController.java > `getPnl` (comparação com `botId`) | A comparação com o período anterior é sempre da conta inteira PAPER, enquanto o relatório da mesma chamada pode vir filtrado por `botId`. A combinação `botId` + `previousFrom/previousTo` devolve um relatório de um bot ao lado de uma comparação da conta, sem recusa nem nota no contrato. A tela atual não usa essa combinação. | Recusar `botId` com a janela anterior (400 com motivo) ou documentar no `openapi-guest.yaml` que a comparação é sempre da conta. | New |
| R-04 | Minor | apps/api/src/main/java/com/memetrade/pnl/web/PnlWindows.java > `readPrevious` | A janela anterior é validada contra o relógio e a retenção, mas não contra a janela atual (sobreposição ou janela anterior depois da atual são aceitas). O efeito é só um rótulo enganoso; nenhum dado de outra conta ou modo é lido. | Opcional: recusar uma janela anterior que termina depois do início da atual, com um motivo novo. | New |

### Validation Tool Results

| Tool | Result | Interpretation |
|---|---|---|
| `mvnw test -Dtest='PeriodTotalsTest,PnlWindowsPreviousWindowTest,NeverSumModesArchitectureTest,GuestOpenApiContractTest' -Djacoco.skip=true` | PASS: 53 testes (6 + 29 + 10 + 8), 0 falhas, BUILD SUCCESS | Confirma o cálculo (`UNKNOWN` com motivo, nunca zero), os motivos de 400 da janela anterior, as listas fechadas PAPER (sem soma de modos) e o contrato OpenAPI. |
| `npx --no-install jest src/features/pnl src/features/account src/features/legal src/features/reacceptance src/components/ui/canvas` (apps/web) | PASS: 34 suítes, 341 testes | O kit do canvas e as telas refeitas passam; o sumário relata 2043 testes e 94,58% de linhas para o app inteiro (não reexecutado). |
| Busca por `style={` e por textos fixos (`title=`, `aria-label=`) nos arquivos de produção alterados | Nenhuma ocorrência fora de arquivos de teste | Sem estilo inline e sem texto fora do catálogo nos componentes do kit. |
| `traceability.json` | 61 linhas, nenhuma com status diferente de OK | Rastreabilidade consistente. |
| `mvnw verify`, `scripts/verify.sh`, `playwright` | Não executados (restrição de memória e regra do projeto) | A prova fica com o `ci` do commit no ponto de controle. |

### Summary

O código entrega o plano: `symbolsOfOrFail` propaga a falha dentro do `GuardedRead` (o `symbolsOf` antigo a engole só no método legado), a comparação e a contagem de ordens PAPER usam leitura protegida com `UNKNOWN` explícito, filtram por tenant e pessoa e não somam modos; o admin só ganhou entradas na lista fechada de paridade; os casos apagados estão listados com a cobertura de risco que permanece. Restam apenas pontos menores, sendo o principal a confirmação do `backend` verde na CI.
