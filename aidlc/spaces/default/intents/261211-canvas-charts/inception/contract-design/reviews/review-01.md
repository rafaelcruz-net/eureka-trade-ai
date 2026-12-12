## Review

**Verdict:** READY
**Reviewer:** aidlc-architecture-reviewer-agent
**Date:** 2026-12-12T01:53:48Z
**Iteration:** 1
**Verdict Dictated:** no

O contrato é, no geral, sólido e fiel a FR1 a FR3 e às respostas Q1 e Q2 do fundador. As mudanças são só aditivas na `v1`: três rotas novas e um campo novo (`change24h`) na resposta de `ScannerRow`. Não há parâmetro de conta nas rotas, o dado ausente é sempre a união `KNOWN`/`UNKNOWN` (nunca zero) e nenhum esquema soma PAPER e REAL. Restam dois pontos que o fundador deve pesar antes de aprovar (a hora fechada citada errado e a localização da interface `SeriesPass`) e alguns menores.

### Findings

| ID | Severity | Location | Finding | Required action | Status |
|---|---|---|---|---|---|
| R-01 | Major | aidlc/spaces/default/intents/261211-canvas-charts/inception/contract-design/contract-summary.md > C1, resposta 200 (description) | A descrição diz que a hora fechada começa em `hh:20` UTC e cita "ADR-007". O requisito FR1.2 e FR1.7 fixa `hh:15`, e nenhum ADR-007 existe nos artefatos deste intent. Quem implementar pelo contrato fecharia a hora cinco minutos tarde e divergiria do job e dos testes de FR1.7. | Trocar para `hh:15` UTC (FR1.7) e remover a citação do ADR-007, ou registrar a decisão que muda a regra e atualizar o requisito. | New |
| R-02 | Major | aidlc/spaces/default/intents/261211-canvas-charts/inception/contract-design/contract-summary.md > C5 (SeriesPass, owner e implementers) | A interface `SeriesPass` é definida pela U1, mas o pacote não está fixado ("no pacote api do módulo que implementa a passada"), e a implementação do preço fica em `marketdata.api`. Se o tipo mora em `pnl.api`, o `marketdata` passa a depender do `pnl`, e o `pnl` já depende do `marketdata` para preço. Isso cria dependência cíclica entre módulos e fere as regras de fronteira por ArchUnit. Também não diz onde vive o `ChartSeriesScheduler`. | Fixar o pacote do tipo `SeriesPass` e do `PassOutcome` num lugar neutro (por exemplo um módulo de agendamento ou `platform`) e dizer em que módulo vive o `ChartSeriesScheduler`, sem seta de `marketdata` para `pnl`. | New |
| R-03 | Minor | aidlc/spaces/default/intents/261211-canvas-charts/inception/contract-design/contract-summary.md > C8 (rules) | `accountsWithPaperBots` é uma segunda consulta fora do tenant. A prática do time diz que `BotDirectory.ownedByAnotherTenant` é a "exceção única" e que outra exige decisão registrada do responsável. O contrato a trata como "a exceção de hoje" sem essa decisão. | Pedir ao fundador, neste portão, a decisão registrada que abre a segunda exceção, e citá-la no contrato. | New |
| R-04 | Minor | aidlc/spaces/default/intents/261211-canvas-charts/inception/contract-design/contract-summary.md > C1 e C4 (responses) | `/scanner/trends` documenta `429 RATE_LIMITED`, mas `/pnl/paper/history` e `/tokens/{chain}/{mint}/price-history` não. Rotas de leitura de hoje têm limite por IP, e `price-history` é leitura pesada por token. Não está dito se elas ficam sem limite. | Declarar o limite de cada rota (ou dizer que não há) e acrescentar `429` onde valer. | New |
| R-05 | Minor | aidlc/spaces/default/intents/261211-canvas-charts/inception/contract-design/contract-summary.md > C4 (404) e fim do C4 | `TOKEN_NOT_FOUND` é um código novo, enquanto as rotas de hoje usam `NOT_FOUND`. FR3.4 pede código próprio, então é aceitável, mas o catálogo não diz como o `apps/web` o distingue do `NOT_FOUND` genérico, nem se a rota pode vazar existência de token por conta (o dado de mercado é global, então parece seguro). | Registrar no catálogo de erros o texto do `TOKEN_NOT_FOUND` e confirmar que o 404 não depende da conta. | New |
| R-06 | Minor | aidlc/spaces/default/intents/261211-canvas-charts/inception/contract-design/contract-summary.md > C3 (parameter tokens, 400) | O `400` também rejeita item repetido, regra que Q1 não pediu (Q1 fixa só acima de 100 e token mal formado). A página do scanner sem repetição é plausível, mas o consumidor pode quebrar com `400` num caso inesperado. O formato `chain:mint` e a validação de cada item também não estão definidos. | Descrever o formato do item (padrão do `chain` e do `mint`) e confirmar com o fundador que repetido é `400`, ou ignorar duplicados. | New |
| R-07 | Minor | aidlc/spaces/default/intents/261211-canvas-charts/inception/contract-design/contract-summary.md > C1 (PnlSeriesValue) e C2 (change24h) | `PnlSeriesUnknown` e `PriceChangeUnknown` são tipos novos ao lado de `PnlUnknown` e `UnknownValue` de hoje. A consistência é por `status`, mas o motivo novo é enum fechado, e o contrato diz que o cliente trata motivo desconhecido como `UNKNOWN` genérico. O enum fechado do OpenAPI gera tipo estrito no cliente e pode quebrar um motivo futuro. | Dizer no contrato que o cliente gerado aceita motivo fora da lista (ou tipar `reason` como texto com valores documentados). | New |
| R-08 | Minor | aidlc/spaces/default/intents/261211-canvas-charts/inception/contract-design/contract-summary.md > Contract ownership rules (change24h obrigatório) | `change24h` entra como `required` em `ScannerRow`. Para o cliente é aditivo, mas o contrato de hoje fixa `additionalProperties: false` e testes de contrato podem montar linhas à mão. O texto já prevê o ajuste das fixtures na U2, e o risco é só de coordenação com U1. | Manter e listar as fixtures e os testes de contrato a ajustar no resumo da U2. | New |

### Validation Tool Results

| Tool | Result | Interpretation |
|---|---|---|
| validate-contracts / leitura de `openapi-guest.yaml` (esquemas `MarketValue`, `PnlAmount`, `PnlKnown`, `Problem`, `ScannerRow`) | `PnlKnown` e o padrão decimal `^-?\d+(\.\d+)?$` reaproveitados; união por `status` e `additionalProperties: false` seguem a convenção | Convenções respeitadas; nenhuma rota existente muda |
| Cruzamento com FR1.7, FR2.3 a FR2.6, FR3.4 | Janelas, tamanhos de série (24, 168, 180) e 404 de token desconhecido conferem; só a hora fechada diverge (`hh:20` contra `hh:15`) | Cobre o primeiro achado |

### Summary

Pode seguir: as rotas, os esquemas e as respostas Q1 e Q2 estão corretos e aditivos. O fundador deve corrigir a hora fechada (`hh:15`) e fixar onde mora a interface `SeriesPass` antes da construção, e decidir a segunda exceção fora do tenant de `BotDirectory`.
