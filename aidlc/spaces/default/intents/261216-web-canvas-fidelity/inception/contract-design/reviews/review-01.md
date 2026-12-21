## Review

**Verdict:** READY
**Reviewer:** aidlc-architecture-reviewer-agent
**Date:** 2026-12-17T01:03:59Z
**Iteration:** 1
**Verdict Dictated:** no

### Findings

| ID | Severity | Location | Finding | Required action | Status |
|---|---|---|---|---|---|
| R-01 | Major | aidlc/spaces/default/intents/261216-web-canvas-fidelity/inception/contract-design/contract-summary.md > C2 Comparação com o período anterior no P&L | O `getPnl` atual aceita `botId` (apps/api/openapi/openapi-guest.yaml, `/api/v1/pnl`), mas a tabela `pnl_snapshot` (changelog 0035) tem uma linha por (tenant, user, hora), sem bot. O contrato não diz o que `comparison` devolve quando `botId` vem junto: um total da conta ao lado de um P&L filtrado por bot seria um número enganoso, e o "Total do período" principal e o `comparison` passariam a medir coisas diferentes. | Definir a regra: com `botId`, `comparison` fica ausente (ou `UNKNOWN`), ou os parâmetros `previousFrom`/`previousTo` com `botId` respondem 400. Registrar o caso nos testes de contrato. | New |
| R-02 | Major | aidlc/spaces/default/intents/261216-web-canvas-fidelity/inception/contract-design/contract-summary.md > C2 (regra do total pelos retratos) e Open questions (C2) | A variação é "retrato no fim da janela menos no início", mas os retratos são só de hora cheia. O fim da janela atual é "agora" (nunca hora cheia), e janelas de "Hoje" em fuso de meia hora também não alinham. A pergunta aberta fica marcada como bloqueio da U3 e não define o arredondamento, a janela do retrato mais velho nem o que é `UNKNOWN` por desalinhamento; um desenvolvedor teria de adivinhar. O texto também não diz que os totais de `current` e do bloco principal (ledger) podem divergir por até uma hora. | Fechar na decisão de contrato: arredondar as duas pontas para a hora cheia anterior (ou outra regra explícita), dizer qual instante o retrato representa e documentar na descrição de `PnlPeriodComparison` que `current` não é igual ao total do ledger. Mover a pergunta aberta para regra. | New |
| R-03 | Minor | aidlc/spaces/default/intents/261216-web-canvas-fidelity/inception/contract-design/contract-summary.md > C1 e C2, esquemas `BotLastOrder` e `PnlSnapshotTotal` | O contrato usa o discriminador `kind` sem bloco `mapping`, enquanto os esquemas vizinhos de P&L (`PnlAmount`, `PnlSeriesValue`) discriminam por `status` com `mapping`, e `PnlSeriesUnknown` carrega `reason`. `PnlSnapshotTotal` tem `oneOf` com objetos inline, sem nome. Isso gera tipos TypeScript anônimos e um segundo vocabulário para `unknown`; o `UNKNOWN` novo também perde o motivo (sem dado, retrato ausente, antes do histórico). | Alinhar ao padrão existente (`status` + `mapping`) ou justificar a diferença; dar nomes aos ramos de `PnlSnapshotTotal` e acrescentar `reason` opcional ao ramo `UNKNOWN`, reaproveitando o enum de `PnlSeriesUnknown`. | New |
| R-04 | Minor | aidlc/spaces/default/intents/261216-web-canvas-fidelity/inception/contract-design/contract-summary.md > C1, campo `lastOrder` | `lastOrder` é descrito como opcional, mas o texto diz que a leitura que falha vira `UNKNOWN`; o que o app faz com o campo ausente (cliente antigo ou servidor antigo) não está dito e pode ser confundido com `NONE`. | Dizer no contrato que o servidor sempre envia o campo e que o app trata ausência como `UNKNOWN`, nunca como `NONE`, com um teste Jest. | New |
| R-05 | Minor | aidlc/spaces/default/intents/261216-web-canvas-fidelity/inception/contract-design/contract-summary.md > C3 e Open questions (C1) | As leituras `lastPaperExecutionByBot` e `lastConfirmedRealOrderByBot` não existem no código (busca em apps/api/src/main sem resultado), então a pergunta aberta "nomes conferidos com o código" na verdade é criação de interface nova. O texto não fixa o limite de ids por chamada (tamanho da página da lista) nem diz que as consultas precisam de índice por (tenant, bot) para entrar no cenário de carga. | Marcar C3 como interface nova, fixar o teto de `botIds` igual ao da página de `listBots` e anotar o índice ou plano de consulta a conferir no cenário de carga. Incluir a regra de ArchUnit do módulo `bots` lendo só pelas interfaces públicas. | New |

### Validation Tool Results

| Tool | Result | Interpretation |
|---|---|---|
| Nenhuma ferramenta de validação declarada para o estágio | não aplicável | Conferência manual do `openapi-guest.yaml` (`getPnl`, `PnlReport`, `PnlSeriesValue`), de `pnl_snapshot` (0035) e das dependências entre módulos `bots`, `ledger` e `realexecution` (já existe dependência nos dois sentidos entre `bots` e `realexecution`, sem ciclo novo introduzido por C3). |

### Summary

As três mudanças são aditivas e coerentes com as regras de `unknown`, decimal exato e tenant, e C3 não cria ciclo novo. As duas lacunas relevantes são a interação de `comparison` com `botId` (os retratos são da conta, não do bot) e a regra de alinhamento das janelas a retratos de hora cheia, que o resumo deixa como pergunta aberta; ambas devem ser fechadas antes da U3, mas não impedem a aprovação.
