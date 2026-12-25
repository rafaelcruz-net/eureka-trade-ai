## Review

**Verdict:** READY
**Reviewer:** aidlc-architecture-reviewer-agent
**Date:** 2026-12-25T02:05:38Z
**Iteration:** 1
**Verdict Dictated:** no

### Findings

| ID | Severity | Location | Finding | Required action | Status |
|---|---|---|---|---|---|
| R-01 | Major | apps/api/src/main/java/com/memetrade/sitevisits/web/VisitGateFilter.java:76, :110-113, :126 e docs/runbooks/site-publication.md:218 (seção 7, "Alarme e implantação do app") | Qualquer pessoa, sem sessão, consegue disparar `site-visits-route-failing` com 5 chamadas em 1 hora, sem haver defeito. Há dois caminhos. (1) Corpo em partes cortado no meio: o `read()` de `hasBody` lança `IOException`, o resultado fica `failure` e sai uma linha `ERROR` com `sqlState=null`. Esse caso já está no "Ponto em aberto" do resumo. (2) `POST` com `Content-Type: multipart/form-data` sem `boundary` e sem corpo: pelo código, o Spring falha ao ler o multipart antes de chegar ao controlador, o tratador geral responde `500` (`ProblemDetailsHandler.handleUnexpected`, linha 141) e o filtro conta `failure`. O caso 2 vem da leitura do código e não foi executado. O runbook ainda manda tratar esse alarme como defeito "até prova em contrário" e voltar a versão, e o alarme deixa vermelha a janela de observação do `deploy.yml`. | Tratar os dois casos como recusa da chamada: capturar a `IOException` da leitura do corpo e responder ou contar `body`; recusar no filtro um `Content-Type` `multipart/*` (ou qualquer tipo declarado) antes de seguir a cadeia. Cobrir os dois com teste, o multipart contra o servidor real em `SiteVisitsRouteIT`. Se algum caminho ficar, mover `site-visits-route-failing` no runbook para os alarmes que um visitante consegue provocar e dizer como distinguir (`sqlState=null` sem erro de banco no log). | New |
| R-02 | Minor | apps/web/e2e/u4-admin-width/admin-width.spec.ts:124-126 (caso A18) | A tabela nova "Resumo do site" não tem a largura de 360 px conferida por nenhum teste automático. O caso A18 espera só `waitlist-table` ou `waitlist-empty`, e o resumo é lido à parte, então a página pode ser medida antes de a tabela existir. Só a captura manual espera o resumo, e o Jest não mede largura. | No caso A18, esperar também `waitlist-summary-table` antes de medir a rolagem lateral (e conferir a região rolável do resumo). | New |
| R-03 | Minor | aidlc/spaces/default/intents/261221-site-comercial/construction/u6-visits-conversion/code-generation/traceability.json:164-171 e :309 (AC8.3.2, NFR7.1, NFR7.6 e as demais NFR7 do cenário) | AC8.3.2, NFR7.1, NFR7.2, NFR7.3 e NFR7.6 saem como `OK`, apontando para `scripts/load/waitlist.mjs`, mas o próprio resumo diz que o cenário não rodou e que os tempos não foram medidos. | Deixar registrado na linha de cada uma que o cenário está escrito e a medida fica para o run do `load-test` antes da publicação. | New |
| R-04 | Minor | aidlc/spaces/default/intents/261221-site-comercial/construction/u6-visits-conversion/code-generation/code-summary.md > "Resultados" e "Escritos e não executados" | Parte das afirmações não foi conferida nesta revisão: o `mvnw verify` completo (3.255 e 2.228 testes, 92,8%), os testes de integração da Unit (pedem Docker), a cobertura dos três apps, o Terraform, o `promtool` e o `scripts/verify.sh` não foram rodados (limite da revisão). Os três casos novos de ponta a ponta nunca rodaram; o da contagem recusada depende de o protocolo do Chromium interceptar a verificação prévia, o que só a CI vai provar. | Antes de aprovar o ponto de controle, conferir o run verde do `ci` do commit (jobs `smoke` e `e2e`). | New |

### Validation Tool Results

| Tool | Result | Interpretation |
|---|---|---|
| `mvnw -q -o test` com as 11 classes de unidade das instruções (`-Djacoco.skip=true`) | PASS: 92 testes, 0 falhas, 0 erros (OriginWindows 4, WaitlistIpLimiter 8, WaitlistGateFilter 9, DeclaredRobot 18, SiteVisitService 4, VisitGateFilter 9, AlarmParity 2, Architecture 4, SummaryCalculator 10, GuestCorsPolicy 16, AuthenticationFilter 8) | Ordem das checagens, teto de 5 gravações, limite por IP, CORS e paridade Prometheus e CloudWatch conferidos em unidade |
| `node --test scripts/load/load-test-waitlist.test.mjs` | PASS: 14 de 14 | O cenário reprova nos critérios das visitas; não mede a API |
| Jest `apps/site` (`src/client.test.tsx`, sem cobertura) | PASS: 10 de 10 | Uma chamada por abertura, falha em silêncio |
| Jest `apps/admin` (`src/features/waitlist`, `src/lib/percent.test.ts`, sem cobertura) | PASS: 3 suítes, 56 testes | Bloco do resumo e porcentagem conferidos |
| `bash scripts/verify.sh` | Não executado (proibido nesta revisão: não roda na máquina local) | Fica para o run do `ci` |

### Summary

O código confere com o contrato e com o desenho no que verifiquei por leitura e nos testes rodados: nada de IP, cabeçalho do navegador, chave ou cookie fica em tabela, log da aplicação, métrica, auditoria ou resposta; as recusas não usam o banco; o resumo nunca troca um total ilegível por zero. O ponto que pede decisão antes da publicação é o alarme de falha da rota, que um visitante consegue disparar e que o runbook manda tratar como defeito.
