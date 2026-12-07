## Review

**Verdict:** READY
**Reviewer:** aidlc-architecture-reviewer-agent
**Date:** 2026-12-07T02:24:50Z
**Iteration:** 1
**Verdict Dictated:** no

### Findings

| ID | Severity | Location | Finding | Required action | Status |
|---|---|---|---|---|---|
| R-01 | Major | aidlc/spaces/default/intents/261206-frontend-redesign/construction/u2-web-paper-screens/functional-design/functional-spec.md > F1 passo 2 e rules.md > BR2.1 | A lista de bots deve ter uma coluna "seleção de tokens", mas a linha de hoje (`BotRow` em `apps/web/src/features/bots/BotList.tsx`) não mostra seleção alguma. O tipo `BotSummary` (`apps/web/src/lib/api/schema.d.ts`) não traz seleção, regras nem mints: só `botId`, `name`, `market`, `state`, `pauseReasons`, `resumesAt`, `templateId`, `deletionKind`, `draftStep`, `limitsVersion`. O desenho diz que não há mudança de API nem de comportamento, então a origem do dado dessa coluna não existe. Quem implementar terá de inventar uma chamada por linha ou um campo novo no contrato. | Decidir e escrever a origem da coluna: (a) tirar a coluna e registrar o ajuste do AC2.1.1, como foi feito com o AC2.1.3; (b) acrescentar o campo ao contrato (fora do escopo "só visual", exige decisão do responsável); ou (c) mostrar só o que `BotSummary` já traz (por exemplo o modelo `templateId`) e dizer isso. | New |
| R-02 | Minor | aidlc/spaces/default/intents/261206-frontend-redesign/construction/u2-web-paper-screens/functional-design/functional-spec.md > F1 passo 3 | O texto diz que o filtro de modo "continua um `<select>` nativo", mas hoje `BotModeFilter` são três rádios nativos (`type="radio"`), e o spec `zz-paper-real-unico` usa `bots-mode-filter-PAPER`.check() e confere o foco em `bots-mode-filter-ALL`. Quem seguir o texto pode trocar rádios por select e quebrar o spec sem mudança. | Corrigir para "três rádios nativos" e citar que o foco volta ao rádio "Todos" ao mostrar todos os bots. | New |
| R-03 | Minor | aidlc/spaces/default/intents/261206-frontend-redesign/construction/u2-web-paper-screens/functional-design/functional-spec.md > F1 passo 2 | A lista de colunas omite elementos que a linha de hoje já renderiza e que os testes Jest leem: `bots-reasons-<id>` (motivos da pausa), `bots-restart-<id>` (horário de retomada), os botões rápidos `bots-pause-<id>`/`bots-resume-<id>` e `bots-pnl-<id>` com `data-sign`/`data-status`. Sem dizer onde cada um fica na tabela, a migração de `li` para `tr` pode perdê-los ou duplicar o estado. | Listar na especificação em que célula ficam motivos, retomada, ações rápidas e P&L, e que todos os `data-testid` e atributos `data-*` de `BotRow` são mantidos. | New |
| R-04 | Minor | aidlc/spaces/default/intents/261206-frontend-redesign/construction/u2-web-paper-screens/functional-design/functional-spec.md > F3 passo 3 | O mapeamento das partes do detalhe não diz que `LastCycleTokens` só aparece fora de DRAFT, que `DayUsagePanel`, `TradesPanel` e `RejectionsPanel` só aparecem no PAPER, e que `StaleDataNotice` hoje fica perto da atividade e não no Resumo. A regra BR2.4 (atalho só quando a parte existe) depende disso, mas o desenho cita só "por exemplo REAL esconde partes". | Acrescentar a tabela de condições de cada parte e de cada atalho (REAL, DRAFT, VALIDATED), e justificar a mudança de posição do aviso de dado antigo. | New |

### Validation Tool Results

| Tool | Result | Interpretation |
|---|---|---|
| Nenhuma ferramenta listada no estágio | n/a | Conferência manual por busca: os specs de ponta a ponta leem `bots-list`, `bots-row-*` e `bots-mode-badge-*` (`toBeVisible`, `toHaveCount`, `toHaveText`), que a tabela mantém; nenhum spec usa abas, então a decisão Q1 é segura; o componente `Table` repassa `data-testid` ao `table`. |

### Summary

O desenho é coerente com as regras do time e com os specs lidos: a barra de atalhos no lugar das abas, o `TableScroll` e os `data-testid` mantidos se sustentam. O problema principal é a coluna "seleção de tokens" da lista, sem fonte de dado no contrato atual (Major); com apenas um Major e três Minor, o veredito é READY, e a coluna deve ser decidida antes da geração de código.
