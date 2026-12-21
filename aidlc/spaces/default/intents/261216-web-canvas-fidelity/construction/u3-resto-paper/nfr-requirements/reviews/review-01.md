## Review

**Verdict:** READY
**Reviewer:** aidlc-architecture-reviewer-agent
**Date:** 2026-12-17T17:28:38Z
**Iteration:** 1
**Verdict Dictated:** no

### Findings

| ID | Severity | Location | Finding | Required action | Status |
|---|---|---|---|---|---|
| R-01 | Major | aidlc/spaces/default/intents/261216-web-canvas-fidelity/construction/u3-resto-paper/nfr-requirements/performance-requirements.md > NFR8.18; tech-stack-decisions.md > linha "Comparação" | NFR8.18 promete no máximo duas consultas "qualquer que seja o tamanho da janela" para os retratos das quatro pontas mais o primeiro retrato. A tech-stack manda usar `range` e `firstSnapshotAt` da `JdbcPnlSnapshotStore`. O `range` de hoje é `hour_start between :from and :to` e devolve até 744 linhas. Ele lê a janela inteira e não só as pontas. Duas janelas dão duas consultas de `range` mais uma de `firstSnapshotAt`, ou seja, três consultas, e o custo cresce com a janela. Falta um método novo de leitura por pontas, e a tech-stack diz "nenhuma tecnologia nova" e não o prevê. | Decidir a forma da leitura. Opção 1: um método novo do store que busque só os retratos das pontas (`hour_start in (...)`) mais o primeiro retrato, e listá-lo na tech-stack. Opção 2: manter o `range` e reescrever NFR8.18 com o número real de consultas e o teto de linhas lidas (até 744 por janela). | New |
| R-02 | Minor | aidlc/spaces/default/intents/261216-web-canvas-fidelity/construction/u3-resto-paper/nfr-requirements/security-requirements.md > NFR8.21 e NFR8.22 | NFR8.21 diz que um `userId` ou `tenantId` na consulta é "ignorado". NFR8.22 diz que a lista fechada de parâmetros aceitos de `GET /api/v1/pnl` ganha `previousFrom` e `previousTo`. Uma lista fechada costuma recusar o parâmetro desconhecido. Não há texto que diga qual dos dois comportamentos vale na rota, e o teste de integração precisa de um só. | Escrever na NFR8.21 se o parâmetro estranho é ignorado ou recusado com 400 `VALIDATION_FAILED`, e conferir com o comportamento atual da rota e com o `U7ContractsTest`. | New |
| R-03 | Minor | aidlc/spaces/default/intents/261216-web-canvas-fidelity/construction/u3-resto-paper/nfr-requirements/performance-requirements.md > NFR8.19 | O índice `fill_owner_filled_idx` existe, mas é `(owner_user_id, filled_at)` (changelog 0008-ledger-pnl.sql) e não leva `tenant_id`. A contagem filtra por tenant, pessoa e janela e conta só PAPER, e o requisito não diz como o filtro de modo é feito. O texto "pelo índice ... nenhuma migração" cobre a pessoa e a janela. O tenant e o modo viram filtro residual sobre as linhas do índice. | Registrar que o tenant e o modo são filtro residual e que o ganho do índice vale para pessoa e janela. Dizer de onde vem o modo PAPER na tabela `fill`. Conferir o plano da consulta no cenário de carga, como a própria NFR8.19 já pede. | New |
| R-04 | Minor | aidlc/spaces/default/intents/261216-web-canvas-fidelity/construction/u3-resto-paper/nfr-requirements/performance-requirements.md > NFR8.15 e NFR8.17 | O cenário `u5` de hoje (`scripts/load/u5-dashboard.mjs`) tem as rotas `/api/v1/pnl/paper/equity` e `/api/v1/pnl/by-mode`. Não tem `GET /api/v1/pnl` com janela anterior nem `GET /api/v1/ledger`. Essas duas rotas são código novo do cenário, e o requisito diz só que a lista "ganha" as chamadas. A opção `u5` do `load-test.yml` roda no limite padrão de 360 min, e o texto do workflow descreve o `u5` como ciclos do worker. O custo do run não está estimado. A publicação também exige o run do `charts` no mesmo SHA, já pendente no `team.md`, e as NFRs não o citam. | Dizer que as duas rotas novas e a semeadura são trabalho novo do cenário. Estimar a duração do run de `u5` com elas. Citar que o portão do `charts` já exigido pelo `team.md` continua valendo. | New |
| R-05 | Minor | aidlc/spaces/default/intents/261216-web-canvas-fidelity/construction/u3-resto-paper/nfr-requirements/traceability.json > NFR7; security-requirements.md > NFR1.2 | O NFR7 vem como N/A porque "o spec `canvas-fidelity-slice` não muda na U3". A NFR1.2 usa esse mesmo spec como prova da CSP e da sombra nova do diálogo. As duas coisas não combinam. Ou o spec cobre o diálogo da U3, e então ele muda, ou outra prova cobre a CSP do diálogo. | Alinhar os dois textos. Dizer qual teste prova que o diálogo do canvas não gera violação de CSP, por exemplo o spec do diálogo ou um caso novo, e ajustar o N/A do NFR7 ou a prova da NFR1.2. | New |

### Validation Tool Results

| Tool | Result | Interpretation |
|---|---|---|
| required-sections / upstream-coverage / traceability | Não executados por mim. Conferência manual: os NFR1 a NFR10 de `requirements.md` aparecem no `traceability.json`, com NFR7 e NFR9 como N/A justificados. | Cobertura aparente completa. O N/A do NFR7 tem a inconsistência do último achado. |
| Conferência no código | `fill_owner_filled_idx` existe. `JdbcPnlSnapshotStore` tem `range` e `firstSnapshotAt`. `U7ContractsTest` existe em `ledger`. O cenário `u5` e a opção `u5` do `load-test.yml` existem. | Os nomes citados resolvem. Os pontos de divergência estão nos achados acima. |

### Summary

As NFRs da U3 cobrem tenant, janela anterior, `unknown`, PAPER sem soma, paridade com o admin e portão de carga, e os nomes citados existem no código. O ponto que pesa é a NFR8.18: o `range` de hoje não entrega "duas consultas qualquer que seja a janela", e o requisito precisa de um método novo de leitura ou de um número honesto. Com um Major e quatro Minor, o veredicto é READY, com a correção da NFR8.18 recomendada antes do projeto técnico.
