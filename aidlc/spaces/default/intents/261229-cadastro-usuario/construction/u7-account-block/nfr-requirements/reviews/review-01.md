## Review

**Verdict:** READY
**Reviewer:** aidlc-architecture-reviewer-agent
**Date:** 2027-01-01T03:13:42Z
**Iteration:** 1
**Verdict Dictated:** no

### Findings

| ID | Severity | Location | Finding | Required action | Status |
|---|---|---|---|---|---|
| R-01 | Major | aidlc/spaces/default/intents/261229-cadastro-usuario/construction/u7-account-block/nfr-requirements/reliability-requirements.md > NFR5.4 | NFR5.4 diz que saque, venda e saída seguem sem esperar a trava da conta, mas há caminhos que esperam. (1) O ciclo trava a linha da conta com trava compartilhada antes de saber se vai comprar ou vender (`apps/api/src/main/java/com/memetrade/bots/worker/CycleRunner.java:335`, `bots/infra/LockOrder.java:63-66`), e o contrato mantém essa ordem; a venda decidida por um bot, em PAPER ou REAL, espera o bloqueio ou o desbloqueio, que usa `for no key update` (`identity/infra/JdbcAccountHold.java:17`). Com o cadastro desligado, essa espera passa a existir só com esta parte. (2) A renovação da sessão, que está no caminho do saque, lê a conta com `for share of u` (`identity/infra/JdbcSessionRepository.java:114`, `identity/domain/session/SessionService.java:174`). O teste pedido falharia, ou levaria o desenvolvedor a tirar a trava do ciclo e abrir uma brecha para compras. | Reescrever o NFR5.4 com o que se garante: o saque, a venda e o stop pedidos pela pessoa e as saídas automáticas que não passam pelo ciclo não travam a conta; a venda decidida no ciclo e a renovação da sessão podem esperar o fim do bloqueio ou desbloqueio, por no máximo o tempo da trava, e a venda volta no ciclo seguinte se o limite estourar. Definir o teste para cada um dos dois grupos. | New |
| R-02 | Minor | aidlc/spaces/default/intents/261229-cadastro-usuario/construction/u7-account-block/nfr-requirements/reliability-requirements.md > NFR8.6 | "Com ciclos contínuos da mesma conta, o bloqueio entra no limite" não é garantido pela trava escolhida: no PostgreSQL, uma nova trava compartilhada de linha pode passar à frente de quem espera `for no key update`. Os ciclos de bots da mesma conta podem correr em paralelo (`cycle-threads: 4` em `apps/api/src/main/resources/application.yml:267`). Se os ciclos se sobrepuserem sem parar, o administrador recebe `LOCK_TIMEOUT` mais de uma vez. | Dizer a carga do teste (quantos ciclos ao mesmo tempo, com que duração e intervalo) e o que vale se o limite estourar (o administrador repete o envio), ou pedir um mecanismo que dê prioridade ao bloqueio. | New |
| R-03 | Minor | aidlc/spaces/default/intents/261229-cadastro-usuario/construction/u7-account-block/nfr-requirements/reliability-requirements.md > NFR8.4 | "Nada do cadastro é gravado depois do bloqueio" contradiz a BR4.2, em que a correção do cadastro pelo administrador continua com a conta bloqueada. | Limitar a frase ao envio e à mudança feitos pela própria pessoa. | New |
| R-04 | Minor | aidlc/spaces/default/intents/261229-cadastro-usuario/construction/u7-account-block/nfr-requirements/security-requirements.md > NFR3.1 | O NFR3.1 cobre só "as respostas novas". A especificação pede que a página `/conta-bloqueada` seja privada e saia com `no-store`, e nenhum requisito nem teste cobre a página. O NFR3 também pede que nada digitado vá para o navegador, e o motivo escrito no diálogo do admin não é citado. | Incluir a página `/conta-bloqueada` no NFR3.1, com o teste do cabeçalho, e dizer que o motivo fica só no estado da tela do admin, com o teste. | New |
| R-05 | Minor | aidlc/spaces/default/intents/261229-cadastro-usuario/construction/u7-account-block/nfr-requirements/reliability-requirements.md > NFR5.2 | "As do FR4.8 respondem bloqueada, nos três modos do REAL" não diz os limites que o próprio FR4.8 e a BR4.4 mantêm: com o REAL desligado toda venda é recusada, com o kill switch só passa o fechamento de um bot parado, e antes do novo aceite só há saque e leitura da carteira. Sem isso, o teste não tem um resultado esperado claro. | Acrescentar esses três limites ao alvo do NFR5.2. | New |
| R-06 | Minor | aidlc/spaces/default/intents/261229-cadastro-usuario/construction/u7-account-block/nfr-requirements/reliability-requirements.md > Volta e recuperação | A volta da imagem está coberta, mas a subida não: enquanto as tarefas antigas da API e do worker ainda rodam ao lado das novas, um bloqueio feito na API nova não é visto por elas, e o NFR7.9 não diz isso. | Registrar a janela e mandar o runbook só usar o bloqueio depois que a API e o worker novos estiverem em serviço. | New |

### Validation Tool Results

| Tool | Result | Interpretation |
|---|---|---|
| Nenhuma ferramenta definida para a etapa | não executada | A conferência foi feita lendo os artefatos, o contrato e o código da API; nenhum build ou teste foi rodado. |

### Summary

Os requisitos são testáveis, seguem as regras e mantêm o saque e a leitura da carteira com a conta bloqueada. O ponto a pesar antes de aprovar é o NFR5.4, que promete não haver espera pela trava onde o código atual espera.
