## Review

**Verdict:** READY
**Reviewer:** aidlc-architecture-reviewer-agent
**Date:** 2026-12-12T01:57:38Z
**Iteration:** 1
**Verdict Dictated:** no

Os oito achados anteriores foram tratados no resumo de contratos. O ADR-007 existe em `decisions.md` e sustenta o `hh:20` do C1. O `SeriesPass` agora mora em `com.memetrade.shared.scheduling`, sem seta de `marketdata` para `pnl`. A segunda consulta fora do tenant tem a autorização do fundador registrada no C8. Resta uma divergência menor de rastreabilidade com o requisito.

### Findings

| ID | Severity | Location | Finding | Required action | Status |
|---|---|---|---|---|---|
| R-01 | Major | aidlc/spaces/default/intents/261211-canvas-charts/inception/contract-design/contract-summary.md > C1, resposta 200 (description) | A descrição diz que a hora fechada começa em `hh:20` UTC e cita "ADR-007". O requisito FR1.2 e FR1.7 fixa `hh:15`, e nenhum ADR-007 existe nos artefatos deste intent. Quem implementar pelo contrato fecharia a hora cinco minutos tarde e divergiria do job e dos testes de FR1.7. | Trocar para `hh:15` UTC (FR1.7) e remover a citação do ADR-007, ou registrar a decisão que muda a regra e atualizar o requisito. | Resolved (reviewer) |
| R-02 | Major | aidlc/spaces/default/intents/261211-canvas-charts/inception/contract-design/contract-summary.md > C5 (SeriesPass, owner e implementers) | A interface `SeriesPass` é definida pela U1, mas o pacote não está fixado ("no pacote api do módulo que implementa a passada"), e a implementação do preço fica em `marketdata.api`. Se o tipo mora em `pnl.api`, o `marketdata` passa a depender do `pnl`, e o `pnl` já depende do `marketdata` para preço. Isso cria dependência cíclica entre módulos e fere as regras de fronteira por ArchUnit. Também não diz onde vive o `ChartSeriesScheduler`. | Fixar o pacote do tipo `SeriesPass` e do `PassOutcome` num lugar neutro (por exemplo um módulo de agendamento ou `platform`) e dizer em que módulo vive o `ChartSeriesScheduler`, sem seta de `marketdata` para `pnl`. | Resolved (reviewer) |
| R-03 | Minor | aidlc/spaces/default/intents/261211-canvas-charts/inception/contract-design/contract-summary.md > C8 (rules) | `accountsWithPaperBots` é uma segunda consulta fora do tenant. A prática do time diz que `BotDirectory.ownedByAnotherTenant` é a "exceção única" e que outra exige decisão registrada do responsável. O contrato a trata como "a exceção de hoje" sem essa decisão. | Pedir ao fundador, neste portão, a decisão registrada que abre a segunda exceção, e citá-la no contrato. | Resolved (reviewer) |
| R-04 | Minor | aidlc/spaces/default/intents/261211-canvas-charts/inception/contract-design/contract-summary.md > C1 e C4 (responses) | `/scanner/trends` documenta `429 RATE_LIMITED`, mas `/pnl/paper/history` e `/tokens/{chain}/{mint}/price-history` não. Rotas de leitura de hoje têm limite por IP, e `price-history` é leitura pesada por token. Não está dito se elas ficam sem limite. | Declarar o limite de cada rota (ou dizer que não há) e acrescentar `429` onde valer. | Resolved (reviewer) |
| R-05 | Minor | aidlc/spaces/default/intents/261211-canvas-charts/inception/contract-design/contract-summary.md > C4 (404) e fim do C4 | `TOKEN_NOT_FOUND` é um código novo, enquanto as rotas de hoje usam `NOT_FOUND`. FR3.4 pede código próprio, então é aceitável, mas o catálogo não diz como o `apps/web` o distingue do `NOT_FOUND` genérico, nem se a rota pode vazar existência de token por conta (o dado de mercado é global, então parece seguro). | Registrar no catálogo de erros o texto do `TOKEN_NOT_FOUND` e confirmar que o 404 não depende da conta. | Resolved (reviewer) |
| R-06 | Minor | aidlc/spaces/default/intents/261211-canvas-charts/inception/contract-design/contract-summary.md > C3 (parameter tokens, 400) | O `400` também rejeita item repetido, regra que Q1 não pediu (Q1 fixa só acima de 100 e token mal formado). A página do scanner sem repetição é plausível, mas o consumidor pode quebrar com `400` num caso inesperado. O formato `chain:mint` e a validação de cada item também não estão definidos. | Descrever o formato do item (padrão do `chain` e do `mint`) e confirmar com o fundador que repetido é `400`, ou ignorar duplicados. | Resolved (reviewer) |
| R-07 | Minor | aidlc/spaces/default/intents/261211-canvas-charts/inception/contract-design/contract-summary.md > C1 (PnlSeriesValue) e C2 (change24h) | `PnlSeriesUnknown` e `PriceChangeUnknown` são tipos novos ao lado de `PnlUnknown` e `UnknownValue` de hoje. A consistência é por `status`, mas o motivo novo é enum fechado, e o contrato diz que o cliente trata motivo desconhecido como `UNKNOWN` genérico. O enum fechado do OpenAPI gera tipo estrito no cliente e pode quebrar um motivo futuro. | Dizer no contrato que o cliente gerado aceita motivo fora da lista (ou tipar `reason` como texto com valores documentados). | Resolved (reviewer) |
| R-08 | Minor | aidlc/spaces/default/intents/261211-canvas-charts/inception/contract-design/contract-summary.md > Contract ownership rules (change24h obrigatório) | `change24h` entra como `required` em `ScannerRow`. Para o cliente é aditivo, mas o contrato de hoje fixa `additionalProperties: false` e testes de contrato podem montar linhas à mão. O texto já prevê o ajuste das fixtures na U2, e o risco é só de coordenação com U1. | Manter e listar as fixtures e os testes de contrato a ajustar no resumo da U2. | Resolved (reviewer) |
| R-09 | Minor | aidlc/spaces/default/intents/261211-canvas-charts/inception/requirements-analysis/requirements.md > FR1.2 e FR1.7 (hh:15) | O C1 usa `hh:20` por causa do ADR-007, mas `requirements.md` ainda diz `hh:15` em FR1.2 e FR1.7. Quem ler só o requisito pode implementar a regra antiga. O ADR-007 prevê atualizar AC1.1.5, mas o requisito citado ainda não reflete a mudança. | Atualizar FR1.7 e FR1.2 para `hh:20` na revisão dos requisitos, ou anotar neles que o ADR-007 prevalece, antes da Geração de Código. | New |

> R-01 Reviewer note: O ADR-007 existe e refina a regra de FR1.7 para `hh:20`. O C1 o cita corretamente. Resta só a divergência textual do requisito, registrada abaixo como achado novo menor.

> R-02 Reviewer note: O C5 fixa `SeriesPass` e `PassOutcome` em `com.memetrade.shared.scheduling` e põe o `ChartSeriesScheduler` no mesmo pacote. Há regra ArchUnit para o pacote não importar módulos de negócio. `pnl` e `marketdata` dependem só de `shared`, sem ciclo.

> R-03 Reviewer note: O C8 registra a segunda exceção (`accountsWithPaperBots`) como autorizada pelo fundador em 2026-12-12, com restrição por ArchUnit.

> R-04 Reviewer note: O C1 e o C4 agora documentam `429 RATE_LIMITED`, e o C3 já o documentava.

> R-05 Reviewer note: O texto de C4 distingue `TOKEN_NOT_FOUND` de `NOT_FOUND` pelo campo `code` e diz que o 404 é dado de mercado, não de conta.

> R-06 Reviewer note: O C3 define o formato `chain:mint` e passa a aceitar itens repetidos, respondidos uma vez só. O limite de 100 conta itens distintos.

> R-07 Reviewer note: As regras de propriedade dizem que o `apps/web` lê `reason` como texto, que só `status` decide o caso, e que um teste Jest confere isso.

> R-08 Reviewer note: As regras de propriedade listam as fixtures e os testes de contrato que a U2 ajusta.
