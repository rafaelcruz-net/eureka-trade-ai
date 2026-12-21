## Review

**Verdict:** READY
**Reviewer:** aidlc-architecture-reviewer-agent
**Date:** 2026-12-17T00:49:14Z
**Iteration:** 1
**Verdict Dictated:** no

### Findings

| ID | Severity | Location | Finding | Required action | Status |
|---|---|---|---|---|---|
| R-01 | Major | aidlc/spaces/default/intents/261216-web-canvas-fidelity/inception/domain-design/components.md > component PnlModule behaviour; decisions.md > ADR-003 | O total do período anterior vem dos retratos horários (`PaperPnlHourlySnapshot.totalPnl`), mas o "Total do período" atual que a tela mostra não é dito de onde vem; se vier do ledger pelas rotas de hoje, os dois números têm fontes diferentes e a comparação pode divergir por taxas, realizado e não realizado ou por horas sem retrato. O catálogo também não diz qual rota recebe o parâmetro: o `PnlController` tem `/api/v1/pnl`, `/api/v1/pnl/by-mode` e `/api/v1/pnl/compare`. | Dizer qual rota ganha o parâmetro e de qual fonte sai o total atual. Se forem fontes diferentes, calcular os dois totais a partir dos retratos ou documentar a diferença como desvio aprovado. Registrar o que acontece quando o período anterior começa antes do primeiro retrato da conta (hoje só há 31 dias de retenção e retratos desde o job novo). | New |
| R-02 | Major | aidlc/spaces/default/intents/261216-web-canvas-fidelity/inception/domain-design/components.md > components BotsModule, LedgerModule, RealExecutionModule (lastOrderAt, PaperFill, RealOrder) | "Última ordem" não está definida de forma igual nos dois modos. No PAPER a leitura é sobre `PaperFill.executedAt` (execução) e no REAL sobre `RealOrder.createdAt` (criação da ordem, que pode estar pendente, ambígua ou falha). Além disso, as entidades `PaperFill` e `RealOrder` não correspondem a nomes nas interfaces públicas de hoje (`ledger/api`, `realexecution/api` com `RealOrderView`), e a leitura "por bot" da lista não diz se é em lote ou uma consulta por bot (a lista alimenta o painel e o cenário de carga). | Definir um critério único e por modo para "última ordem" (por exemplo, só ordens executadas, e quais estados REAL contam). Nomear as entidades que existem de fato e especificar a leitura em lote por conjunto de bots do tenant em cada interface pública (uma consulta, não N). Confirmar que o `bots` só importa as interfaces `api` dos dois módulos, e que a regra ArchUnit do `bots` cobre as duas leituras novas. | New |
| R-03 | Minor | aidlc/spaces/default/intents/261216-web-canvas-fidelity/inception/domain-design/components.md > component PnlModule behaviour (cortes no fuso do usuário) | Os retratos são horários em UTC (`hourUtc`); cortes no fuso do usuário com deslocamento de meia hora ou 45 minutos (e mudança de horário de verão) não alinham com a fronteira de hora, e o catálogo trata a hora quebrada como `unknown` sem dizer quando isso acontece. | Registrar a regra de alinhamento (arredondar ou tratar fusos fora da hora cheia como `unknown`) e cobri-la nos testes de resultado conhecido. | New |
| R-04 | Minor | aidlc/spaces/default/intents/261216-web-canvas-fidelity/inception/domain-design/components.md > component WebScanner, WebAccount, WebReal e WebTheme dependents | WebScanner, WebAccount e WebReal leem rotas de backend (scanner, conta, REAL) sem declarar o componente dono, enquanto WebDashboard, WebBots e WebPnl declaram. WebTheme lista só WebUiKit como dependente, mas a moldura e o `globals.css` também leem variáveis do tema. O grafo declarado está acíclico e simétrico, então isso é só uma lacuna de documentação. | Acrescentar uma nota de que essas telas não mudam rota ou contrato, ou declarar os módulos donos; ajustar os dependentes do WebTheme. | New |
| R-05 | Minor | aidlc/spaces/default/intents/261216-web-canvas-fidelity/inception/domain-design/components.md > component WebDashboard behaviour (Última ordem "desconhecido") | Bot sem ordem é representado como `unknown`, mas "sem ordem ainda" não é dado de mercado ausente; a tela pode confundir "nunca operou" com "dado indisponível". | Decidir se o contrato distingue "sem ordem" de "indisponível" (por exemplo, nulo explícito no tipo discriminado) e refletir no texto da tela. | New |

### Validation Tool Results

| Tool | Result | Interpretation |
|---|---|---|
| (nenhuma ferramenta declarada) | n/a | Verificação manual: nomes únicos, referências declaradas, `depends_on` e `dependents` simétricos, grafo acíclico, cada entidade com um só dono e infraestrutura só em `external_dependencies`: passou. Os módulos `bots`, `ledger`, `realexecution` e `pnl` existem em `apps/api/src/main/java/com/memetrade/`. |

### Summary

O catálogo é bem formado e acíclico, e as fronteiras entre módulos e entre os modos PAPER e REAL estão preservadas. Os dois pontos a decidir antes de aprovar são a fonte e a rota do total do período anterior, e a definição única e em lote da "última ordem" por modo.
