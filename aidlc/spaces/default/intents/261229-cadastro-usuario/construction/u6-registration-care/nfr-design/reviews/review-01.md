## Review

**Verdict:** READY
**Reviewer:** aidlc-architecture-reviewer-agent
**Iteration:** 1
**Date:** 2026-12-31T21:33:38Z
**Verdict Dictated:** no

O desenho se sustenta no que foi conferido no código: o papel de administrador é checado antes do limite de corpo (`ADMIN_ROUTE` +15, limite +19), a dependência `privacy` para `administration.api` passa no ArchUnit, travar a conta antes de ler fecha a corrida de versão, e a cópia contra a exclusão fica coberta pela trava dos pedidos. Há dois pontos maiores para resolver no plano de código: a lista de usuários com o cadastro desligado e o tratamento do CPF repetido no índice único.

### Findings

| ID | Severity | Location | Finding | Required action | Status |
|---|---|---|---|---|---|
| R-01 | Major | aidlc/spaces/default/intents/261229-cadastro-usuario/construction/u6-registration-care/nfr-design/security-design.md > SD-3. Lista e busca | O desenho não diz o que a lista faz com o cadastro desligado (BR4.6). Ele manda `StandingRule` decidir pelos fatos da linha, e essa regra dá "pendente" ou "recusada" a toda conta sem cadastro. Hoje quem ignora a chave é `JdbcAccountStandings`, não a regra. Feita como está, a tela mostraria situação errada, traria nome e e-mail e buscaria por eles com a chave desligada. O NFR8.8 aponta para o SD-3, que não trata o caso. | Escrever no SD-3 o ramo desligado: toda conta sai ativa e com `registration: null`; o termo compara só a carteira; o filtro por pendente ou recusada devolve vazio; o teste cruzado roda também com a chave desligada. | New |
| R-02 | Major | aidlc/spaces/default/intents/261229-cadastro-usuario/construction/u6-registration-care/nfr-design/reliability-design.md > RD-1. Mudança pela pessoa (CPF em outra conta) | Na corrida pelo índice único, o PostgreSQL aborta a transação. `IdempotencyService.runAndStore` captura a falha e chama `store.release` na mesma transação. Esse comando também falha e esconde a causa (o `AnonymizationService` já contorna isso). O resultado seria `503`, sem o evento de recusa, em vez de "CPF em outra conta". Além disso, o invólucro de hoje (`hidingThePerson`) guarda só o SQLState e perde o nome do índice. O mesmo vale para o RD-2. | Definir como a violação é tratada sem deixar a transação abortada no caminho da chave: por exemplo, um ponto de salvamento em volta do `UPDATE`, com o nome do índice lido dentro do armazenamento, que devolve um resultado. Incluir o teste das duas gravações simultâneas na mudança e na correção. | New |
| R-03 | Minor | aidlc/spaces/default/intents/261229-cadastro-usuario/construction/u6-registration-care/nfr-design/security-design.md > SD-4. CPF mascarado | Com o cadastro desligado, o código de hoje não entrega o que o SD-4 supõe. `RegistrationKeys.read` devolve as chaves do CPF vazias, `CpfVault` só existe com a chave ligada e exige também a chave do HMAC. `RegistrationService`, de que a correção depende, também só existe ligado. | Dizer no SD-4 que a leitura das chaves passa a aceitar a chave da cifra quando desligado (ausente ou malformada não derruba a subida), onde fica a peça que só mascara, e que os componentes novos sobem sem os componentes condicionais. | New |
| R-04 | Minor | aidlc/spaces/default/intents/261229-cadastro-usuario/construction/u6-registration-care/nfr-design/reliability-design.md > RD-3. Travas e exclusão | O desenho não diz como fica a cópia depois que a exclusão tira o cadastro: campo ausente ("cópia antiga") ou `null` ("Não há cadastro"). O SD-6 dá sentidos diferentes aos dois. | Escolher um dos dois em `eraseRegistrationCopies` e fixar no teste da exclusão. | New |
| R-05 | Minor | aidlc/spaces/default/intents/261229-cadastro-usuario/construction/u6-registration-care/nfr-design/security-design.md > SD-8. Auditoria e registro | Os comandos novos (mudança, lista e busca, motivo) não dizem que escondem o erro do banco como o `JdbcRegistrationStore` faz. Numa violação de restrição, a mensagem do PostgreSQL traz a linha inteira, com nome, e-mail ou o motivo, e pode chegar ao log junto da exceção. | Exigir o mesmo invólucro (só o SQLState sai) em `UserDirectory`, `RegistrationCorrections` e na gravação dos motivos, com um teste de falha do banco em cada um. | New |

### Validation Tool Results

| Tool | Result | Interpretation |
|---|---|---|
| sensor-traceability (nfr-design) | `{"pass":true,"gaps":[],"orphans":[],"missing_from_table":[],"missing_from_upstream_ids":[],"invalid_entries":[],"invalid_targets":[],"findings_count":0}` | Os alvos resolvem. NFR10.x e NFR11.x estão mapeados em `logical-components.md`. O sensor não vê a lacuna de conteúdo do NFR8.8 (primeiro achado). |

Suítes e builds não foram rodados.
