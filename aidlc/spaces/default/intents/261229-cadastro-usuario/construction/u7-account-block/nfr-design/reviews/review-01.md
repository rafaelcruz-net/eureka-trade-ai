## Review

**Verdict:** READY
**Reviewer:** aidlc-architecture-reviewer-agent
**Date:** 2027-01-01
**Iteration:** 1
**Verdict Dictated:** no

### Findings

| ID | Severity | Location | Finding | Required action | Status |
|---|---|---|---|---|---|
| R-01 | Major | aidlc/spaces/default/intents/261229-cadastro-usuario/construction/u7-account-block/nfr-design/reliability-design.md > RD-3 (NFR8.2) | O desenho não garante que nenhuma compra é assinada depois do bloqueio confirmado (NFR8.2, BR3.3, C9). No código, o driver confere a conta sem trava e depois chama o TxSigner (`OrderDriver.java` 292 a 300). No modo Assinada, a trava compartilhada vale só na transação que toma a sessão, e a chamada ao TxSigner acontece depois dela (`SigningSessionService.java` 165 a 196). Um bloqueio confirmado nesse intervalo responde `204` e a compra ainda é assinada. O envio continua protegido (`OrderDriver.java` 417 a 420), então ela não vai à rede. | Escolher e escrever uma das duas saídas: (a) declarar a janela, em que uma assinatura já em curso pode terminar mas nunca é enviada, e ajustar o texto de NFR8.2 e BR3.3 e o teste de concorrência; ou (b) desenhar como o bloqueio espera a assinatura, sem segurar trava de linha durante a chamada externa. | New |
| R-02 | Major | aidlc/spaces/default/intents/261229-cadastro-usuario/construction/u7-account-block/nfr-design/reliability-design.md > RD-1 passo 3 e RD-5 "Conta travada por mais de 2 s" | Nenhuma peça transforma a espera esgotada em `503 LOCK_TIMEOUT` (C6, NFR8.6). `JdbcAccountHold.holdExclusively` não traduz o erro 55P03. O padrão do admin que seria copiado (`AdminUsersController.withoutTheMessage`, linhas 356 a 369) responde `503 SERVICE_UNAVAILABLE` para qualquer falha de banco. O desbloqueio tem ainda a segunda origem, as travas de dono e bots, que saem como `CannotAcquireLockException`. | Dizer qual peça reconhece a espera esgotada, na trava da conta e nas travas do dono e dos bots, e responde `LOCK_TIMEOUT`, sem levar a mensagem do banco ao log. Dizer também o resultado registrado no log da rota (OD-2). | New |
| R-03 | Minor | aidlc/spaces/default/intents/261229-cadastro-usuario/construction/u7-account-block/nfr-design/security-design.md > SD-1 "O tenant vem da conta achada pelo id" e SD-2 | A busca de tenant que existe (`GuestDirectory.tenantOf`, `JdbcGuestDirectory.java` 20 a 25) não acha conta de administrador nem excluída. Reusada como na U6, o bloqueio de um admin responde `404`, e não `409 ADMIN_ACCOUNT_NOT_BLOCKABLE` (C6, BR1.2). O desbloqueio também precisa do tenant para guardar o motivo e pausar os bots, e o "resultado fechado" de SD-2 não o devolve. | Nomear a busca por id que também acha o administrador, e dizer como `administration` recebe o tenant (por exemplo, no resultado de `unblock`). | New |
| R-04 | Minor | aidlc/spaces/default/intents/261229-cadastro-usuario/construction/u7-account-block/nfr-design/security-design.md > SD-3 "Desligado: uma consulta própria" | SD-3 diz que, com o cadastro desligado, só a conta e o bloqueio são lidos. A trava exclusiva do bloqueio usa `JdbcAccountHold`, que não conhece a chave e chama `factsOf`, a consulta que junta `user_registration` e `registration_refusal` (`JdbcAccountHold.java` 33, `JdbcAccountStandings.java` 31 a 37). O desenho não diz qual consulta a trava exclusiva usa com o cadastro desligado. | Dizer que `holdExclusively` escolhe a consulta pela chave, como a leitura, ou registrar que a trava exclusiva lê as tabelas do cadastro e que isso é aceito. | New |
| R-05 | Minor | aidlc/spaces/default/intents/261229-cadastro-usuario/construction/u7-account-block/nfr-design/reliability-design.md > RD-3 tabela "Travas" | A tabela não bate com o código nem com C9. O ciclo não trava a pausa do sistema nem o dono (`CycleRunner.java` 332 a 343 e `LockOrder`). Ele pede a trava da pessoa depois do bot, e C9 a põe antes da conta. Faltam `DecisionConsumer` (pessoa, depois conta), o envio do `OrderDriver` e a assinatura (conta). Por isso "todos pedem na mesma ordem" não se sustenta; não achei espera em círculo nova com bloquear ou desbloquear. Também falta dizer que, enquanto o desbloqueio segura os bots, um fechamento de posições responde `409` (`lockBotNoWait`) e uma venda que grava ordem ligada ao bot pode esperar. | Corrigir a tabela com a ordem real de cada caminho, trocar a frase geral pelo argumento específico para bloquear e desbloquear, e citar em RD-3 ou NFR5.4 o efeito sobre as saídas que tocam a linha do bot. | New |
| R-06 | Minor | aidlc/spaces/default/intents/261229-cadastro-usuario/construction/u7-account-block/nfr-design/traceability.json > upstream_ids e coverage | Faltam NFR10.1 a NFR10.5 e NFR11.1 a NFR11.5, que estão nos requisitos e na tabela de `logical-components.md`. | Acrescentar os dez IDs com os alvos já listados em `logical-components.md`. | New |

### Validation Tool Results

| Tool | Result | Interpretation |
|---|---|---|
| Nenhuma ferramenta indicada para este estágio | Não executada | A revisão foi por leitura dos artefatos e do código em `apps/`. Nenhum build, teste ou contêiner foi rodado, como pedido. |

### Summary

O desenho pode ser implementado: a terceira classe de acesso, a leitura com o cadastro desligado, as transações e o saque e a leitura da carteira (que continuam sem consultar a situação) conferem com o código. Vale decidir antes do código a promessa de "nenhuma compra assinada" depois do bloqueio e a origem do `503 LOCK_TIMEOUT`.
