## Review

**Verdict:** READY
**Reviewer:** aidlc-architecture-reviewer-agent
**Date:** 2026-12-24T23:29:55Z
**Iteration:** 1
**Verdict Dictated:** no

### Findings

| ID | Severity | Location | Finding | Required action | Status |
|---|---|---|---|---|---|
| R-01 | Major | aidlc/spaces/default/intents/261221-site-comercial/construction/u6-visits-conversion/nfr-design/security-design.md > SD-4 (último item) e SD-5 | O teto de 5 gravações não cobre a recusa por modo. SD-4 mantém a auditoria de um `?mode=` inválido "como em toda rota". No código, `ModeGuardFilter.refuse` chama `AuditedForbiddenRequestRecorder`, que abre uma transação e grava um `REQUEST_FORBIDDEN` anônimo. Cada chamada anônima a `POST /api/v1/site/visits?mode=REAL` usa uma conexão do banco fora das 5 vagas e acrescenta uma linha a uma tabela que só cresce. O limite é por IP (60 por minuto), então muitos endereços furam o limite. Isso contradiz NFR4.7, NFR7.8 ("a recusa e o robô não usam nenhuma"), SD-5 ("as outras rotas mantêm 15 conexões") e "Enxurrada na contagem: até 5 conexões" em logical-components.md. | Decidir e registrar no desenho como a recusa por modo fica sem banco nesta rota: por exemplo, `VisitGateFilter` recusa o `mode` do endereço antes da guarda, sem auditar, ou a rota fica fora da auditoria de modo. Como alternativa, assumir o risco por escrito e corrigir as afirmações de SD-5, NFR7.8 e logical-components.md. Incluir um teste de que a recusa não usa conexão. | New |
| R-02 | Minor | aidlc/spaces/default/intents/261221-site-comercial/construction/u6-visits-conversion/nfr-design/security-design.md > SD-6 | O contrato C4 exige `conversion` presente e `null` quando há zero visitas. A API usa `default-property-inclusion: non_null` (application.yml), que omite o campo. O desenho não trata disso, e a tela que comparar com `null` recebe `undefined`. | Dizer no desenho que o campo sai sempre (`@JsonInclude(ALWAYS)`, como em `AuditTrailDtos`), com teste do JSON para zero visitas. | New |
| R-03 | Minor | aidlc/spaces/default/intents/261221-site-comercial/construction/u6-visits-conversion/nfr-design/reliability-design.md > RD-2 (linha "Um dos totais do resumo ilegível") | O desenho promete `503` sem dizer como. `ProblemDetailsHandler` só devolve `503` para algumas `DataAccessException`. Com o banco fora, abrir a transação lança `CannotCreateTransactionException`, que cai em `500`. O contrato C4 também não declara `503` para o resumo. | Dizer que o resumo traduz `DataAccessException` e `TransactionException` em `503` (como `JdbcWaitlistStore`), testar o banco fora do ar e acrescentar o `503` ao C4 e ao `openapi-admin.yaml`. | New |
| R-04 | Minor | aidlc/spaces/default/intents/261221-site-comercial/construction/u6-visits-conversion/nfr-design/security-design.md > SD-5 | "O pior caso fica perto de 4 s" deixa de fora a espera por conexão (`connection-timeout: 2000`), que vem depois da vaga e antes do tempo da transação. O pior caso é perto de 6 s. Continua abaixo dos 10 s do site. | Corrigir a conta para cerca de 6 s. | New |
| R-05 | Minor | aidlc/spaces/default/intents/261221-site-comercial/construction/u6-visits-conversion/nfr-design/reliability-design.md > RD-3 (segundo parágrafo) | "Se o site sai antes da API, a contagem recebe `404`" não vale no navegador. A API anterior não tem a política de CORS da rota, e a política de `/api/v1/**` não aceita a origem do site. A verificação prévia recebe `403` e o `POST` nem sai. O efeito para quem visita é o mesmo, mas o spec de NFR8.4 com `404` não reproduz o caso real. | Corrigir o texto (verificação prévia recusada, erro de CORS no console) e fazer o caso de teste simular essa recusa. | New |
| R-06 | Minor | aidlc/spaces/default/intents/261221-site-comercial/construction/u6-visits-conversion/nfr-design/traceability.json > NFR10.1 e NFR10.2 | As duas linhas marcadas `OK` apontam para conteúdo que não existe. logical-components.md não fala de suítes nem de piso de cobertura, e SD-10 e PD-4 não falam de casos novos nem da contagem do `verify.sh`. O desenho também não diz em que spec fica o caso que confere a soma com cabeçalho de navegador comum, nem como ele lê o total. Os outros casos do site consomem o limite de 60 por minuto, porque robô também conta no limite (BR2.1). | Acrescentar uma seção curta de verificação: suítes e piso de cada app, casos novos de ponta a ponta (soma, contagem bloqueada, recusada e presa, sem cookie), como o total é lido, o limite no ambiente do `verify.sh` e a contagem de casos. Depois, apontar o traceability.json para ela. | New |
| R-07 | Minor | aidlc/spaces/default/intents/261221-site-comercial/construction/u6-visits-conversion/nfr-design/security-design.md > SD-10 (primeiro parágrafo) | "A resposta simulada da suíte ganha o resumo": não há resposta simulada da "Lista de espera" em `apps/web/e2e-captures/`. A captura `A18-lista-de-espera` usa a API real do ambiente. | Corrigir: a captura usa o resumo da API real e espera o bloco do resumo ficar pronto antes da foto. | New |

### Validation Tool Results

| Tool | Result | Interpretation |
|---|---|---|
| Nenhuma (só leitura) | Não se aplica | A conferência de rastreabilidade roda à parte. As afirmações foram conferidas por leitura do código em `apps/api`, `apps/web`, `apps/admin`, `infra/` e `scripts/load/`. |

### Summary

O desenho segue os padrões da U1 e da U5 e pode ser implementado. A ressalva principal é a recusa por modo, que grava auditoria no banco fora do teto de 5 conexões e contradiz o isolamento que o desenho promete. Os demais itens são correções pequenas de texto e de detalhe.
